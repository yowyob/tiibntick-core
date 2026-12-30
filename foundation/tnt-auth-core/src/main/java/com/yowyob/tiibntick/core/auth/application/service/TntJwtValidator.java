package com.yowyob.tiibntick.core.auth.application.service;

import com.yowyob.tiibntick.core.auth.domain.exception.TntAuthException;
import com.yowyob.tiibntick.core.auth.domain.model.TntTokenClaims;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.security.PublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Validates JWT tokens locally using the Kernel's public key.
 *
 * <p>No dependency on any Kernel bean — the public key is fetched at startup via KernelPublicKeyProvider and
 * reloaded (rate-limited) when it is missing or when a signature is refused after a Kernel key rotation.
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TntJwtValidator {

    private final KernelPublicKeyProvider publicKeyProvider;

    /**
     * Issuer and audience of the Kernel token (decision SEC-012, audit SEC-012). Driven by configuration and DELIVERED
     * OFF: the signature and the expiry are always checked, the issuer ({@code iss}) and the audience ({@code aud}) only
     * when {@code tnt.auth.jwt.enforce-issuer-audience=true}, after the Kernel's claims have been confirmed in each
     * environment (the Kernel issues {@code iss: "kernel-core"}, not a URL). An empty expected value is not checked.
     */
    @org.springframework.beans.factory.annotation.Value("${tnt.auth.jwt.enforce-issuer-audience:false}")
    private boolean enforceIssuerAudience;

    @org.springframework.beans.factory.annotation.Value("${tnt.auth.jwt.expected-issuer:kernel-core}")
    private String expectedIssuer = "kernel-core";

    @org.springframework.beans.factory.annotation.Value("${tnt.auth.jwt.expected-audience:}")
    private String expectedAudience = "";

    @PostConstruct
    public void init() {
        if (!publicKeyProvider.hasKey()) {
            log.warn("TntJwtValidator: Kernel RSA public key is not available — it is reloaded on the next request "
                    + "(at most every 30 s) until the Kernel answers.");
        } else {
            log.info("TntJwtValidator initialized with Kernel RSA public key");
        }
    }

    public Mono<TntTokenClaims> validateAndExtract(String bearerToken) {
        final String token;
        try {
            token = stripBearerPrefix(bearerToken);
        } catch (TntAuthException e) {
            return Mono.error(e);
        }
        // no key yet (Kernel down at startup): try to load it now instead of refusing everybody until a restart
        Mono<PublicKey> key = Mono.justOrEmpty(publicKeyProvider.getPublicKey())
                .switchIfEmpty(Mono.defer(publicKeyProvider::refreshIfAllowed))
                .switchIfEmpty(Mono.error(TntAuthException.tokenInvalid(
                        "JWT validation unavailable: Kernel public key not loaded (Kernel unreachable).")));
        return key.flatMap(current -> Mono.fromCallable(() -> parse(token, current))
                        // signature refused: the Kernel may have rotated its key — reload once (rate-limited), retry once
                        .onErrorResume(io.jsonwebtoken.security.SignatureException.class, e ->
                                publicKeyProvider.refreshIfAllowed()
                                        .filter(fresh -> !java.util.Arrays.equals(fresh.getEncoded(), current.getEncoded()))
                                        .flatMap(fresh -> Mono.fromCallable(() -> parse(token, fresh)))
                                        .switchIfEmpty(Mono.error(e))))
                .onErrorMap(e -> {
                    if (e instanceof TntAuthException) return e;
                    log.warn("JWT validation failed: {}", e.getMessage());
                    return TntAuthException.tokenInvalid("Token validation failed: " + e.getMessage());
                });
    }

    private TntTokenClaims parse(String token, PublicKey verificationKey) {
        Claims claims = Jwts.parser()
                .verifyWith(verificationKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Date expiration = claims.getExpiration();
        if (expiration != null && expiration.toInstant().isBefore(Instant.now())) {
            throw TntAuthException.tokenExpired();
        }

        Date notBefore = claims.getNotBefore();
        if (notBefore != null && notBefore.toInstant().isAfter(Instant.now())) {
            throw TntAuthException.tokenInvalid("Token not yet valid.");
        }

        if (enforceIssuerAudience) {
            requireIssuerAndAudience(claims);
        }

        return new TntTokenClaims(
                extractUuid(claims, "sub"),
                // the claim names of the Kernel token, the ones the real converter reads (tid, actor, oid, aid);
                // the former long names stay accepted (audit IDF-016: the two vocabularies diverged)
                extractUuid(claims, "tid", "tenant_id"),
                extractUuid(claims, "actor", "actor_id"),
                extractUuid(claims, "oid", "organization_id"),
                extractUuid(claims, "aid", "agency_id"),
                extractPermissions(claims),
                toInstant(claims.getIssuedAt()),
                toInstant(expiration),
                claims.getId()
        );
    }

    private void requireIssuerAndAudience(Claims claims) {
        if (expectedIssuer != null && !expectedIssuer.isBlank() && !expectedIssuer.equals(claims.getIssuer())) {
            throw TntAuthException.tokenInvalid("Token issuer not accepted.");
        }
        if (expectedAudience != null && !expectedAudience.isBlank()) {
            java.util.Set<String> audience = claims.getAudience();
            if (audience == null || !audience.contains(expectedAudience)) {
                throw TntAuthException.tokenInvalid("Token audience not accepted.");
            }
        }
    }

    public boolean isValid(String bearerToken) {
        PublicKey key = publicKeyProvider.getPublicKey();
        if (key == null) return false;
        try {
            Jwts.parser().verifyWith(key).build().parseSignedClaims(stripBearerPrefix(bearerToken));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String stripBearerPrefix(String bearerToken) {
        if (bearerToken == null || bearerToken.isBlank()) {
            throw TntAuthException.tokenInvalid("Token is null or empty.");
        }
        String trimmed = bearerToken.trim();
        return trimmed.startsWith("Bearer ") ? trimmed.substring(7) : trimmed;
    }

    private static UUID extractUuid(Claims claims, String key, String legacyKey) {
        UUID value = extractUuid(claims, key);
        return value != null ? value : extractUuid(claims, legacyKey);
    }

    private static UUID extractUuid(Claims claims, String key) {
        Object value = claims.get(key);
        if (value == null) return null;
        try {
            return UUID.fromString(value.toString());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid UUID format for claim '{}': {}", key, value);
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static Set<String> extractPermissions(Claims claims) {
        Object perms = claims.get("permissions");
        if (perms == null) return Set.of();
        if (perms instanceof List) {
            return ((List<?>) perms).stream()
                    .map(Object::toString)
                    // decision D-162: a Kernel claim never makes a platform administrator
                    .filter(p -> !com.yowyob.tiibntick.core.roles.domain.model.PlatformAdminAuthorities
                            .isForgeableAdminClaim(p))
                    .collect(Collectors.toUnmodifiableSet());
        }
        if (perms instanceof String) {
            return java.util.Arrays.stream(perms.toString().split(","))
                    .filter(p -> !com.yowyob.tiibntick.core.roles.domain.model.PlatformAdminAuthorities
                            .isForgeableAdminClaim(p))
                    .collect(Collectors.toUnmodifiableSet());
        }
        return Set.of();
    }

    private static Instant toInstant(Date date) {
        return date != null ? date.toInstant() : null;
    }
}