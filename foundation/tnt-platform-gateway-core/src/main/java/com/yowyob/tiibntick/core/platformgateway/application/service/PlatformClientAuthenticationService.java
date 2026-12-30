package com.yowyob.tiibntick.core.platformgateway.application.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IApiKeyRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IClientPermissionRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IPlatformClientRepository;
import com.yowyob.tiibntick.core.platformgateway.config.TntPlatformGatewayProperties;
import com.yowyob.tiibntick.core.platformgateway.domain.exception.TntPlatformGatewayException;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ApiKey;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ApiKeyStatus;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ClientStatus;
import com.yowyob.tiibntick.core.platformgateway.domain.model.PlatformClient;
import com.yowyob.tiibntick.core.platformgateway.domain.model.PlatformClientApplication;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Authenticates an incoming {@code X-Client-Id}/{@code X-Api-Key} pair against the
 * DB-backed platform client registry — resolving the client's granted scopes alongside
 * its identity (see {@code docs/auth/platform-client-management-design.md} §2.3).
 *
 * <p>DB-only: the earlier {@code .env}-driven fallback (for migrating pre-existing
 * platforms off static config) was removed 2026-07-09 at the user's explicit request —
 * this system is greenfield, no platform was consuming it via the old
 * {@code TNT_<PLATFORM>_CLIENT_ID}/{@code TNT_<PLATFORM>_API_KEY} env vars yet, so there
 * was nothing to migrate away from.
 *
 * <p><b>Caching (decided 2026-07-08 — short TTL only, no active invalidation
 * broadcast):</b> caches the resolved {@code (client, valid keys, scopes)} tuple per
 * {@code clientId} (never the raw secret) for a short TTL, so the BCrypt hash
 * comparison still happens on every request but the DB round-trip does not. A client's
 * key set is bounded (a rotation window rarely holds more than 2-3 rows), so fetching
 * all of a client's keys — indexed on {@code platform_client_id} — and filtering by
 * status in memory is not a full-table-scan concern.
 *
 * @author MANFOUO Braun
 */
public class PlatformClientAuthenticationService {

    private final IPlatformClientRepository clientRepository;
    private final IApiKeyRepository apiKeyRepository;
    private final IClientPermissionRepository permissionRepository;
    private final ApiKeyHashingService hashingService;
    private final Cache<String, CachedClient> cache;
    /** Client ids the registry does not know, remembered briefly: a flood of made-up ids must not cost a read each (IDF-006). */
    private final Cache<String, Boolean> unknownClients;

    public PlatformClientAuthenticationService(
            IPlatformClientRepository clientRepository,
            IApiKeyRepository apiKeyRepository,
            IClientPermissionRepository permissionRepository,
            ApiKeyHashingService hashingService,
            TntPlatformGatewayProperties properties) {
        this.clientRepository = clientRepository;
        this.apiKeyRepository = apiKeyRepository;
        this.permissionRepository = permissionRepository;
        this.hashingService = hashingService;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(properties.getClientCacheTtl())
                .maximumSize(2_000)
                .build();
        this.unknownClients = Caffeine.newBuilder()
                .expireAfterWrite(properties.getRateLimit().getUnknownClientTtl())
                .maximumSize(10_000)
                .build();
    }

    /**
     * Resolves the platform-client principal for the given credentials, or errors with
     * {@link TntPlatformGatewayException#unauthorized} — never reveals which half
     * (client-id vs api-key) was wrong.
     */
    public Mono<PlatformClientApplication> authenticate(String clientId, String rawApiKey) {
        if (clientId == null || clientId.isBlank() || rawApiKey == null || rawApiKey.isBlank()) {
            return Mono.error(TntPlatformGatewayException.unauthorized("Missing X-Client-Id / X-Api-Key"));
        }
        return resolveCached(clientId)
                .flatMap(cached -> matchAgainstCached(cached, rawApiKey))
                .switchIfEmpty(Mono.error(TntPlatformGatewayException.unauthorized("Invalid X-Client-Id / X-Api-Key")));
    }

    /** Invalidates the local cache entry for a client — called by the admin service after any mutation (key issue/rotate/revoke, scope change, status change) for same-instance immediacy; cross-instance consistency relies on the TTL (decided 2026-07-08). */
    public void invalidate(String clientId) {
        cache.invalidate(clientId);
        unknownClients.invalidate(clientId);
    }

    private Mono<CachedClient> resolveCached(String clientId) {
        CachedClient hit = cache.getIfPresent(clientId);
        if (hit != null) {
            return Mono.just(hit);
        }
        if (unknownClients.getIfPresent(clientId) != null) {
            return Mono.empty();
        }
        return clientRepository.findByClientId(clientId)
                .switchIfEmpty(Mono.defer(() -> {
                    unknownClients.put(clientId, Boolean.TRUE);
                    return Mono.empty();
                }))
                .flatMap(client -> apiKeyRepository.findAllByPlatformClientId(client.id())
                        .filter(key -> key.status() == ApiKeyStatus.ACTIVE || key.status() == ApiKeyStatus.ROTATING)
                        .collectList()
                        .zipWith(permissionRepository.findByPlatformClientId(client.id())
                                .map(com.yowyob.tiibntick.core.platformgateway.domain.model.ClientPermission::scope)
                                .collect(Collectors.toUnmodifiableSet()))
                        .map(tuple -> new CachedClient(client, tuple.getT1(), tuple.getT2())))
                .doOnNext(cached -> cache.put(clientId, cached));
    }

    private Mono<PlatformClientApplication> matchAgainstCached(CachedClient cached, String rawApiKey) {
        if (cached.client.status() != ClientStatus.ACTIVE) {
            return Mono.empty();
        }
        return Mono.fromCallable(() -> findMatchingKey(cached, rawApiKey))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(matchedKey -> {
                    if (matchedKey == null) {
                        return Mono.empty();
                    }
                    markLastUsedAsync(matchedKey.id(), Instant.now());
                    return Mono.just(new PlatformClientApplication(
                            cached.client.id(), cached.client.clientId(), cached.client.platformCode(),
                            cached.client.environment(), cached.scopes));
                });
    }

    /** BCrypt comparison is CPU-bound — must not run on Netty/R2DBC event-loop threads. */
    private ApiKey findMatchingKey(CachedClient cached, String rawApiKey) {
        Instant now = Instant.now();
        for (ApiKey key : cached.validKeys) {
            boolean notExpired = key.expiresAt() == null || key.expiresAt().isAfter(now);
            if (notExpired && hashingService.matches(rawApiKey, key.keyHash())) {
                return key;
            }
        }
        return null;
    }

    /** Fire-and-forget — must not add latency or failure modes to the auth response path. */
    private void markLastUsedAsync(UUID keyId, Instant lastUsedAt) {
        Mono.defer(() -> apiKeyRepository.markLastUsed(keyId, lastUsedAt))
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(v -> { }, error -> { /* last-used updates must never surface to the caller */ });
    }

    private record CachedClient(PlatformClient client, List<ApiKey> validKeys, Set<String> scopes) {
    }
}
