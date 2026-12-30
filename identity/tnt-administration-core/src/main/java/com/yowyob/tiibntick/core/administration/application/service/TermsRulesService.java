package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.application.port.out.ITermsPolicy;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The version of the terms of use that people must have accepted before a sensitive action (D-377). Stored in
 * {@code administration.tnt_platform_options.terms_current_version} (NULL = nothing required), read through a short
 * cache, every change journaled. A read failure asks nothing: the terms never lock everybody out.
 */
@Service
public class TermsRulesService implements ITermsPolicy {

    public static final String ACTION = "PLATFORM_TERMS_VERSION_CHANGED";
    static final Duration TTL = Duration.ofSeconds(20);

    public static class InvalidTermsException extends RuntimeException {
        public InvalidTermsException(String message) { super(message); }
    }

    /** What the administrator sees: the required version (null = none) and how many people have accepted it. */
    public record TermsView(String currentVersion, long acceptedCurrent, long people) { }

    private record Cached(String version, Instant until) { }

    private final DatabaseClient db;
    private final IAdminActionRecorder journal;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Cached> cache = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public TermsRulesService(DatabaseClient db, IAdminActionRecorder journal) {
        this(db, journal, Clock.systemUTC());
    }

    public TermsRulesService(DatabaseClient db, IAdminActionRecorder journal, Clock clock) {
        this.db = db;
        this.journal = journal;
        this.clock = clock;
    }

    @Override
    public Mono<String> currentVersion(UUID tenantId) {
        Cached hit = cache.get(tenantId);
        if (hit != null && hit.until().isAfter(clock.instant())) {
            return hit.version().isEmpty() ? Mono.empty() : Mono.just(hit.version());
        }
        return read(tenantId).defaultIfEmpty("")
                .doOnNext(v -> cache.put(tenantId, new Cached(v, clock.instant().plus(TTL))))
                .flatMap(v -> v.isEmpty() ? Mono.<String>empty() : Mono.just(v));
    }

    private Mono<String> read(UUID tenantId) {
        return db.sql("SELECT terms_current_version FROM administration.tnt_platform_options WHERE tenant_id = :t")
                .bind("t", tenantId)
                .map((r, m) -> java.util.Optional.ofNullable(r.get("terms_current_version", String.class)).orElse(""))
                .one()
                .filter(v -> !v.isEmpty());
    }

    public Mono<TermsView> view(UUID tenantId) {
        return read(tenantId).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()).flatMap(version ->
                db.sql("""
                        SELECT count(*) AS people,
                               count(*) FILTER (WHERE terms_version IS NOT DISTINCT FROM :v AND :v IS NOT NULL) AS accepted
                        FROM tnt_actor.tnt_user WHERE first_seen_tenant_id = :t""")
                        .bind("t", tenantId).bind("v", version.orElse(""))
                        .map((r, m) -> new TermsView(version.orElse(null), n(r.get("accepted", Number.class)),
                                n(r.get("people", Number.class))))
                        .one());
    }

    private static long n(Number x) {
        return x == null ? 0 : x.longValue();
    }

    /**
     * Publishes the version people must accept ({@code null} or empty = require nothing). 1 to 16 characters without
     * spaces; the reason (3 to 500 characters) is mandatory; a change is journaled.
     */
    public Mono<TermsView> change(UUID tenantId, String version, String reason, UUID adminUserId) {
        String why = reason == null ? "" : reason.strip();
        String v = version == null ? "" : version.strip();
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new InvalidTermsException("A reason of 3 to 500 characters is mandatory"));
        }
        if (!v.isEmpty() && (v.length() > 16 || v.chars().anyMatch(Character::isWhitespace))) {
            return Mono.error(new InvalidTermsException("The version is 1 to 16 characters without spaces"));
        }
        return read(tenantId).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()).flatMap(before -> {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("before", before.orElse(null));
            details.put("after", v.isEmpty() ? null : v);
            var write = db.sql("""
                    INSERT INTO administration.tnt_platform_options (tenant_id, terms_current_version)
                    VALUES (:t, :v)
                    ON CONFLICT (tenant_id) DO UPDATE SET terms_current_version = :v, updated_at = now()""")
                    .bind("t", tenantId);
            return (v.isEmpty() ? write.bindNull("v", String.class) : write.bind("v", v))
                    .fetch().rowsUpdated()
                    .then(Mono.fromRunnable(() -> cache.remove(tenantId)))
                    .then(journal.record(new IAdminActionRecorder.AdminAction(adminUserId, ACTION, "PLATFORM_OPTIONS",
                            tenantId.toString(), tenantId, why, details)))
                    .then(view(tenantId));
        });
    }
}
