package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.application.port.out.IIdentityRequirementPolicy;
import com.yowyob.tiibntick.core.auth.application.port.out.IIdentityVerificationStats;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityRules;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * The three identity switches of a tenant (D-262 Q4, Q17, Q18), stored in {@code administration.tnt_platform_options}.
 * Read through a short cache (a delivery acceptance asks every time); a change is journaled and forgets the cache.
 */
@Service
public class IdentityRulesService implements IIdentityRequirementPolicy {

    public static final String ACTION = "PLATFORM_IDENTITY_RULES_CHANGED";
    static final Duration TTL = Duration.ofSeconds(20);

    public record Preview(long deliverersWithoutVerifiedIdentity, long relayOperatorsWithoutVerifiedIdentity) { }

    public static class InvalidRulesException extends RuntimeException {
        public InvalidRulesException(String message) { super(message); }
    }

    private record Cached(IdentityRules rules, Instant until) { }

    private final DatabaseClient db;
    private final IAdminActionRecorder journal;
    private final ObjectProvider<IIdentityVerificationStats> stats;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Cached> cache = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public IdentityRulesService(DatabaseClient db, IAdminActionRecorder journal, ObjectProvider<IIdentityVerificationStats> stats) {
        this(db, journal, stats, Clock.systemUTC());
    }

    public IdentityRulesService(DatabaseClient db, IAdminActionRecorder journal,
                                ObjectProvider<IIdentityVerificationStats> stats, Clock clock) {
        this.db = db;
        this.journal = journal;
        this.stats = stats;
        this.clock = clock;
    }

    @Override
    public Mono<IdentityRules> rulesOf(UUID tenantId) {
        Cached hit = cache.get(tenantId);
        if (hit != null && hit.until().isAfter(clock.instant())) {
            return Mono.just(hit.rules());
        }
        return read(tenantId).doOnNext(r -> cache.put(tenantId, new Cached(r, clock.instant().plus(TTL))));
    }

    private Mono<IdentityRules> read(UUID tenantId) {
        return db.sql("""
                SELECT require_identity_for_delivery, identity_for_delivery_effective_at,
                       require_identity_for_withdrawal, require_identity_for_relay_ops
                FROM administration.tnt_platform_options WHERE tenant_id = :t""")
                .bind("t", tenantId)
                .map((r, m) -> {
                    OffsetDateTime at = r.get("identity_for_delivery_effective_at", OffsetDateTime.class);
                    return new IdentityRules(Boolean.TRUE.equals(r.get("require_identity_for_delivery", Boolean.class)),
                            at == null ? null : at.toInstant(),
                            !Boolean.FALSE.equals(r.get("require_identity_for_withdrawal", Boolean.class)),
                            !Boolean.FALSE.equals(r.get("require_identity_for_relay_ops", Boolean.class)));
                }).one()
                .defaultIfEmpty(IdentityRules.defaults());
    }

    /** How many people each rule would stop if switched on now (D-262 Q17). */
    public Mono<Preview> preview(UUID tenantId) {
        IIdentityVerificationStats source = stats.getIfAvailable();
        if (source == null) {
            return Mono.just(new Preview(0, 0));
        }
        return Mono.zip(source.deliverersWithoutVerifiedIdentity(tenantId), source.relayOperatorsWithoutVerifiedIdentity(tenantId))
                .map(t -> new Preview(t.getT1(), t.getT2()));
    }

    public Mono<IdentityRules> current(UUID tenantId) {
        return read(tenantId);
    }

    /** Replaces the three switches. {@code deliveryEffectiveAt} null means at once; otherwise it must be in the future. */
    public Mono<IdentityRules> update(UUID tenantId, boolean delivery, Instant deliveryEffectiveAt, boolean withdrawal,
                                      boolean relayOps, String reason, UUID adminUserId) {
        String why = reason == null ? "" : reason.strip();
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new InvalidRulesException("A reason of 3 to 500 characters is mandatory"));
        }
        if (deliveryEffectiveAt != null && !deliveryEffectiveAt.isAfter(clock.instant())) {
            return Mono.error(new InvalidRulesException("The start date must be in the future (leave it empty to start at once)"));
        }
        Instant effective = delivery ? deliveryEffectiveAt : null;
        return read(tenantId).flatMap(before -> {
            var spec = db.sql("""
                    INSERT INTO administration.tnt_platform_options (tenant_id, require_identity_for_delivery,
                        identity_for_delivery_effective_at, require_identity_for_withdrawal, require_identity_for_relay_ops)
                    VALUES (:t, :d, :at, :w, :r)
                    ON CONFLICT (tenant_id) DO UPDATE SET require_identity_for_delivery = :d,
                        identity_for_delivery_effective_at = :at, require_identity_for_withdrawal = :w,
                        require_identity_for_relay_ops = :r, updated_at = now()""")
                    .bind("t", tenantId).bind("d", delivery).bind("w", withdrawal).bind("r", relayOps);
            spec = effective == null ? spec.bindNull("at", OffsetDateTime.class)
                    : spec.bind("at", OffsetDateTime.ofInstant(effective, ZoneOffset.UTC));
            IdentityRules after = new IdentityRules(delivery, effective, withdrawal, relayOps);
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("before", before);
            details.put("after", after);
            return spec.fetch().rowsUpdated()
                    .then(Mono.fromRunnable(() -> cache.remove(tenantId)))
                    .then(journal.record(new IAdminActionRecorder.AdminAction(adminUserId, ACTION, "PLATFORM_OPTIONS",
                            tenantId.toString(), tenantId, why, details)))
                    .thenReturn(after);
        });
    }
}
