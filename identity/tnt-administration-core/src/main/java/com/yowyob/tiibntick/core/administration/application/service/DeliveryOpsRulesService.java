package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.application.port.out.IDeliveryOpsRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
 * Delivery operating rules (wave 4: D-368, D-371, D-374): proof of delivery required to close, couriers notified per
 * offer, indemnity ceiling and declared value above which a verified identity is asked. Stored in
 * {@code administration.tnt_platform_options}, read through a short cache, every change journaled with a reason. A read
 * failure gives the defaults: a delivery is never blocked because the settings could not be read.
 */
@Service
public class DeliveryOpsRulesService implements IDeliveryOpsRulesPolicy {

    public static final String ACTION = "PLATFORM_DELIVERY_OPS_RULES_CHANGED";
    static final Duration TTL = Duration.ofSeconds(20);
    static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");

    public static class InvalidRulesException extends RuntimeException {
        public InvalidRulesException(String message) { super(message); }
    }

    private record Cached(DeliveryOpsRules rules, Instant until) { }

    private final DatabaseClient db;
    private final IAdminActionRecorder journal;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Cached> cache = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public DeliveryOpsRulesService(DatabaseClient db, IAdminActionRecorder journal) {
        this(db, journal, Clock.systemUTC());
    }

    public DeliveryOpsRulesService(DatabaseClient db, IAdminActionRecorder journal, Clock clock) {
        this.db = db;
        this.journal = journal;
        this.clock = clock;
    }

    @Override
    public Mono<DeliveryOpsRules> deliveryOpsRulesOf(UUID tenantId) {
        if (tenantId == null) {
            return Mono.just(DeliveryOpsRules.defaults());
        }
        Cached hit = cache.get(tenantId);
        if (hit != null && hit.until().isAfter(clock.instant())) {
            return Mono.just(hit.rules());
        }
        return current(tenantId)
                .doOnNext(r -> cache.put(tenantId, new Cached(r, clock.instant().plus(TTL))))
                .onErrorReturn(DeliveryOpsRules.defaults());
    }

    /** The stored rules, never cached; an error is propagated (the administrator must not see invented values). */
    public Mono<DeliveryOpsRules> current(UUID tenantId) {
        return db.sql("""
                SELECT proof_required, matching_max_notified, compensation_cap, declared_value_identity_threshold,
                       delivery_ops_currency
                FROM administration.tnt_platform_options WHERE tenant_id = :t""")
                .bind("t", tenantId)
                .map((r, m) -> new DeliveryOpsRules(Boolean.TRUE.equals(r.get("proof_required", Boolean.class)),
                        r.get("matching_max_notified", Integer.class),
                        r.get("compensation_cap", BigDecimal.class),
                        r.get("declared_value_identity_threshold", BigDecimal.class),
                        r.get("delivery_ops_currency", String.class)))
                .one()
                .defaultIfEmpty(DeliveryOpsRules.defaults());
    }

    /**
     * Replaces the rules: couriers notified 1 to {@value DeliveryOpsRules#MAX_MATCHING_MAX_NOTIFIED}, amounts between 0
     * and 1 000 000 000, currency a code of 3 to 8 letters, a reason of 3 to 500 characters mandatory; every change
     * journaled with the before and the after.
     */
    public Mono<DeliveryOpsRules> update(UUID tenantId, DeliveryOpsRules wanted, String reason, UUID adminUserId) {
        String why = reason == null ? "" : reason.strip();
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new InvalidRulesException("A reason of 3 to 500 characters is mandatory"));
        }
        if (wanted == null || wanted.compensationCap() == null || wanted.identityThreshold() == null) {
            return Mono.error(new InvalidRulesException("Every rule must be given"));
        }
        if (wanted.matchingMaxNotified() < 1 || wanted.matchingMaxNotified() > DeliveryOpsRules.MAX_MATCHING_MAX_NOTIFIED) {
            return Mono.error(new InvalidRulesException("The number of couriers notified per offer is between 1 and "
                    + DeliveryOpsRules.MAX_MATCHING_MAX_NOTIFIED));
        }
        if (wanted.compensationCap().signum() < 0 || wanted.compensationCap().compareTo(MAX_AMOUNT) > 0
                || wanted.identityThreshold().signum() < 0 || wanted.identityThreshold().compareTo(MAX_AMOUNT) > 0) {
            return Mono.error(new InvalidRulesException("An amount must be between 0 and 1 000 000 000"));
        }
        String code = wanted.currency() == null ? "" : wanted.currency().strip().toUpperCase();
        if (!code.matches("[A-Z]{3,8}")) {
            return Mono.error(new InvalidRulesException("The currency must be a code of 3 to 8 letters"));
        }
        DeliveryOpsRules after = new DeliveryOpsRules(wanted.proofRequired(), wanted.matchingMaxNotified(),
                wanted.compensationCap().setScale(2, RoundingMode.HALF_UP),
                wanted.identityThreshold().setScale(2, RoundingMode.HALF_UP), code);
        return current(tenantId).flatMap(before -> {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("before", before);
            details.put("after", after);
            return db.sql("""
                    INSERT INTO administration.tnt_platform_options (tenant_id, proof_required, matching_max_notified,
                        compensation_cap, declared_value_identity_threshold, delivery_ops_currency)
                    VALUES (:t, :p, :m, :c, :i, :cur)
                    ON CONFLICT (tenant_id) DO UPDATE SET proof_required = :p, matching_max_notified = :m,
                        compensation_cap = :c, declared_value_identity_threshold = :i, delivery_ops_currency = :cur,
                        updated_at = now()""")
                    .bind("t", tenantId).bind("p", after.proofRequired()).bind("m", after.matchingMaxNotified())
                    .bind("c", after.compensationCap()).bind("i", after.identityThreshold()).bind("cur", after.currency())
                    .fetch().rowsUpdated()
                    .then(Mono.fromRunnable(() -> cache.remove(tenantId)))
                    .then(journal.record(new IAdminActionRecorder.AdminAction(adminUserId, ACTION, "PLATFORM_OPTIONS",
                            tenantId.toString(), tenantId, why, details)))
                    .thenReturn(after);
        });
    }
}
