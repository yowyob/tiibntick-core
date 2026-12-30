package com.yowyob.tiibntick.core.auth.adapter.in.web;

import com.yowyob.tiibntick.core.auth.application.port.out.IAccountGateMode;
import com.yowyob.tiibntick.core.auth.application.port.out.ITntAccountDirectory;
import com.yowyob.tiibntick.core.auth.config.TntUserGateProperties;
import com.yowyob.tiibntick.core.auth.domain.model.AccountSnapshot;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import reactor.core.publisher.Mono;

/**
 * Records every authenticated person in the registry on their first request, and applies their standing
 * (D-257, D-262). It reads the Kernel token directly (principal name = {@code sub}, authorities {@code TENANT_}/{@code ACTOR_} = claims {@code tid}/{@code actor}) so that it costs one
 * in-memory lookup per request and one registry call per person and cache period.
 *
 * <p>Behaviour by {@link TntUserGateProperties.Mode}: {@code OFF} does nothing; {@code OBSERVE} records people and
 * logs what {@code ENFORCE} would refuse; {@code ENFORCE} answers 403 {@code ACCOUNT_BANNED},
 * {@code ACCOUNT_SUSPENDED} or (for a write by a restricted person) {@code ACCOUNT_RESTRICTED}. If the registry cannot
 * be read the request goes through (Q3: availability first) and the incident is logged and counted. The mode is the
 * property {@code tnt.user.gate.mode} until an administrator chooses one at run time (D-313): it is then read from
 * {@link IAccountGateMode}, an in-memory value, never from the database per request.
 *
 * <p>The support message route is never blocked, even for a banned person (Q7).
 */
@Order(AccountGateWebFilter.ORDER)
public class AccountGateWebFilter implements WebFilter {

    /** After the security chain (which authenticates, including the end-user replacement of D-231), next to the tenant guard. */
    public static final int ORDER = -40;
    public static final String AUDIT_LOGGER = "tnt.audit.account-gate";
    public static final String SUPPORT_PATH = "/api/v1/users/me/support-message";

    private static final Logger log = LoggerFactory.getLogger(AccountGateWebFilter.class);
    private static final Logger audit = LoggerFactory.getLogger(AUDIT_LOGGER);
    private static final Set<HttpMethod> READS = Set.of(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.OPTIONS);

    private record Cached(AccountSnapshot snapshot, Instant expiresAt) { }

    private final ITntAccountDirectory directory;
    private final TntUserGateProperties properties;
    private final IAccountGateMode modeSource;
    private final Clock clock;
    /** Bounded, expiring (Caffeine evicts the least useful entries one by one: a full cache is never emptied at once). */
    private final Cache<UUID, Cached> cache;
    private final AtomicLong wouldBlock = new AtomicLong();
    private final AtomicLong blocked = new AtomicLong();
    private final AtomicLong registryFailures = new AtomicLong();

    public AccountGateWebFilter(ITntAccountDirectory directory, TntUserGateProperties properties) {
        this(directory, properties, null, Clock.systemUTC());
    }

    /** {@code modeSource} (nullable) gives the mode an administrator chose at run time; without it the property is used. */
    public AccountGateWebFilter(ITntAccountDirectory directory, TntUserGateProperties properties,
                                IAccountGateMode modeSource) {
        this(directory, properties, modeSource, Clock.systemUTC());
    }

    AccountGateWebFilter(ITntAccountDirectory directory, TntUserGateProperties properties, Clock clock) {
        this(directory, properties, null, clock);
    }

    AccountGateWebFilter(ITntAccountDirectory directory, TntUserGateProperties properties,
                         IAccountGateMode modeSource, Clock clock) {
        this.directory = directory;
        this.properties = properties;
        this.modeSource = modeSource;
        this.clock = clock;
        this.cache = Caffeine.newBuilder()
                .maximumSize(Math.max(1, properties.getCacheMaxEntries()))
                .expireAfterWrite(properties.getCacheTtl())
                .build();
    }

    /** The mode in force right now: the administrator's choice when there is one, the deployment property otherwise. */
    public TntUserGateProperties.Mode mode() {
        if (modeSource != null) {
            TntUserGateProperties.Mode chosen = modeSource.current();
            if (chosen != null) {
                return chosen;
            }
        }
        return properties.getMode();
    }

    public long wouldBlockCount() { return wouldBlock.get(); }
    public long blockedCount() { return blocked.get(); }
    public long registryFailureCount() { return registryFailures.get(); }

    /** Drops a person from the in-memory cache so that a new standing takes effect at once on this instance. */
    public void invalidate(UUID userId) {
        cache.invalidate(userId);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        TntUserGateProperties.Mode mode = mode();
        if (mode == TntUserGateProperties.Mode.OFF) {
            return chain.filter(exchange);
        }
        // A Mono<Void> is always empty: never chain switchIfEmpty after it (the chain would run twice).
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> Optional.ofNullable(ctx.getAuthentication()))
                .defaultIfEmpty(Optional.empty())
                .flatMap(auth -> auth.filter(Authentication::isAuthenticated)
                        .map(a -> gate(exchange, chain, a))
                        .orElseGet(() -> chain.filter(exchange)));
    }

    private Mono<Void> gate(ServerWebExchange exchange, WebFilterChain chain, Authentication auth) {
        UUID userId = uuid(auth.getName()); // the principal name of a Kernel token is its sub
        if (userId == null) {
            return chain.filter(exchange);
        }
        return snapshotOf(userId, auth, exchange)
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(snapshot -> snapshot.isPresent() ? decide(exchange, chain, snapshot.get()) : chain.filter(exchange));
    }

    private Mono<AccountSnapshot> snapshotOf(UUID userId, Authentication auth, ServerWebExchange exchange) {
        Instant now = clock.instant();
        Cached hit = cache.getIfPresent(userId);
        if (hit != null && hit.expiresAt().isAfter(now)) {
            return Mono.just(hit.snapshot());
        }
        // tntJwtAuthenticationConverter turns the claims tid / actor into the authorities TENANT_<uuid> / ACTOR_<uuid>.
        UUID tenantId = uuid(authority(auth, "TENANT_"));
        UUID kernelActorId = uuid(authority(auth, "ACTOR_"));
        if (tenantId == null) {
            return Mono.empty(); // a token without a tenant cannot be placed in the registry
        }
        String platform = exchange.getRequest().getHeaders().getFirst("X-Platform");
        return directory.touch(userId, tenantId, kernelActorId, platform)
                .doOnNext(s -> remember(userId, s, now))
                .onErrorResume(e -> {
                    registryFailures.incrementAndGet();
                    log.warn("Person registry unreadable for {} — request let through: {}", userId, e.toString());
                    return Mono.empty();
                });
    }

    private void remember(UUID userId, AccountSnapshot snapshot, Instant now) {
        cache.put(userId, new Cached(snapshot, now.plus(properties.getCacheTtl())));
    }

    private Mono<Void> decide(ServerWebExchange exchange, WebFilterChain chain, AccountSnapshot snapshot) {
        String path = exchange.getRequest().getPath().pathWithinApplication().value();
        if (path.equals(SUPPORT_PATH)) {
            return chain.filter(exchange);
        }
        AccountStatus status = snapshot.status();
        boolean write = !READS.contains(exchange.getRequest().getMethod());
        String refusal = switch (status) {
            case BANNED -> "ACCOUNT_BANNED";
            case SUSPENDED -> "ACCOUNT_SUSPENDED";
            case RESTRICTED -> write ? "ACCOUNT_RESTRICTED" : null;
            case ACTIVE -> null;
        };
        if (refusal == null) {
            return chain.filter(exchange);
        }
        if (mode() == TntUserGateProperties.Mode.OBSERVE) {
            wouldBlock.incrementAndGet();
            audit.info("OBSERVE would refuse {} for {} {} {}", refusal, snapshot.userId(),
                    exchange.getRequest().getMethod(), path);
            return chain.filter(exchange);
        }
        blocked.incrementAndGet();
        audit.info("REFUSED {} for {} {} {}", refusal, snapshot.userId(), exchange.getRequest().getMethod(), path);
        return refuse(exchange, refusal, snapshot);
    }

    private static Mono<Void> refuse(ServerWebExchange exchange, String code, AccountSnapshot snapshot) {
        var response = exchange.getResponse();
        response.setStatusCode(HttpStatus.FORBIDDEN);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String reason = snapshot.statusReason() == null ? "" : snapshot.statusReason()
                .replace("\\", "\\\\").replace("\"", "\\\"").replaceAll("[\\r\\n]+", " ");
        String until = snapshot.statusUntil() == null ? "null" : "\"" + snapshot.statusUntil() + "\"";
        byte[] body = ("{\"status\":403,\"error\":\"Forbidden\",\"code\":\"" + code + "\",\"reason\":\"" + reason
                + "\",\"until\":" + until + ",\"support\":\"" + SUPPORT_PATH + "\"}").getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    private static String authority(Authentication auth, String prefix) {
        for (GrantedAuthority a : auth.getAuthorities()) {
            String name = a.getAuthority();
            if (name != null && name.startsWith(prefix)) {
                return name.substring(prefix.length());
            }
        }
        return null;
    }

    private static UUID uuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException notAUuid) {
            return null;
        }
    }
}
