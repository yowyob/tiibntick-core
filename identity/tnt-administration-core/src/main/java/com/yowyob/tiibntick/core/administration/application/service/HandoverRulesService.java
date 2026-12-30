package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.application.port.out.IHandoverCodePolicy;
import com.yowyob.tiibntick.core.auth.domain.model.HandoverCodeRules;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Limits on wrong handover codes (D-269), stored in {@code administration.tnt_platform_options}. Read through a short
 * cache (every code typed asks); a change is journaled and forgets the cache. A read failure gives the defaults: a code
 * check is never refused because the settings could not be read.
 */
@Service
public class HandoverRulesService implements IHandoverCodePolicy {

    public static final String ACTION = "PLATFORM_HANDOVER_RULES_CHANGED";
    static final Duration TTL = Duration.ofSeconds(20);

    public static class InvalidRulesException extends RuntimeException {
        public InvalidRulesException(String message) { super(message); }
    }

    private record Cached(HandoverCodeRules rules, Instant until) { }

    private final DatabaseClient db;
    private final IAdminActionRecorder journal;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Cached> cache = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public HandoverRulesService(DatabaseClient db, IAdminActionRecorder journal) {
        this(db, journal, Clock.systemUTC());
    }

    public HandoverRulesService(DatabaseClient db, IAdminActionRecorder journal, Clock clock) {
        this.db = db;
        this.journal = journal;
        this.clock = clock;
    }

    @Override
    public Mono<HandoverCodeRules> rulesOf(UUID tenantId) {
        Cached hit = cache.get(tenantId);
        if (hit != null && hit.until().isAfter(clock.instant())) {
            return Mono.just(hit.rules());
        }
        return read(tenantId)
                .doOnNext(r -> cache.put(tenantId, new Cached(r, clock.instant().plus(TTL))))
                .onErrorReturn(HandoverCodeRules.defaults());
    }

    public Mono<HandoverCodeRules> current(UUID tenantId) {
        return read(tenantId);
    }

    private Mono<HandoverCodeRules> read(UUID tenantId) {
        return db.sql("""
                SELECT handover_max_attempts, handover_block_minutes, handover_alert_threshold
                FROM administration.tnt_platform_options WHERE tenant_id = :t""")
                .bind("t", tenantId)
                .map((r, m) -> new HandoverCodeRules(
                        r.get("handover_max_attempts", Integer.class),
                        r.get("handover_block_minutes", Integer.class),
                        r.get("handover_alert_threshold", Integer.class)))
                .one()
                .defaultIfEmpty(HandoverCodeRules.defaults());
    }

    /** Replaces the three limits. Attempts 3 to 10, block 5 minutes to 24 hours, alert 5 to 100 and not below the attempts. */
    public Mono<HandoverCodeRules> update(UUID tenantId, int maxAttempts, int blockMinutes, int alertThreshold,
                                          String reason, UUID adminUserId) {
        String why = reason == null ? "" : reason.strip();
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new InvalidRulesException("A reason of 3 to 500 characters is mandatory"));
        }
        if (maxAttempts < 3 || maxAttempts > 10) {
            return Mono.error(new InvalidRulesException("The number of attempts must be between 3 and 10"));
        }
        if (blockMinutes < 5 || blockMinutes > 1440) {
            return Mono.error(new InvalidRulesException("The block duration must be between 5 minutes and 24 hours"));
        }
        if (alertThreshold < 5 || alertThreshold > 100 || alertThreshold < maxAttempts) {
            return Mono.error(new InvalidRulesException(
                    "The alert threshold must be between 5 and 100 and not below the number of attempts"));
        }
        HandoverCodeRules after = new HandoverCodeRules(maxAttempts, blockMinutes, alertThreshold);
        return read(tenantId).flatMap(before -> {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("before", before);
            details.put("after", after);
            return db.sql("""
                    INSERT INTO administration.tnt_platform_options (tenant_id, handover_max_attempts,
                        handover_block_minutes, handover_alert_threshold)
                    VALUES (:t, :a, :b, :c)
                    ON CONFLICT (tenant_id) DO UPDATE SET handover_max_attempts = :a, handover_block_minutes = :b,
                        handover_alert_threshold = :c, updated_at = now()""")
                    .bind("t", tenantId).bind("a", maxAttempts).bind("b", blockMinutes).bind("c", alertThreshold)
                    .fetch().rowsUpdated()
                    .then(Mono.fromRunnable(() -> cache.remove(tenantId)))
                    .then(journal.record(new IAdminActionRecorder.AdminAction(adminUserId, ACTION, "PLATFORM_OPTIONS",
                            tenantId.toString(), tenantId, why, details)))
                    .thenReturn(after);
        });
    }
}
