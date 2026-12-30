package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.application.port.out.IMoneyRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.MoneyRules;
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
 * The money rules of the platform (D-361, D-367, D-369, D-373): cash variance threshold and remit deadline, agency
 * share, cash-on-delivery ceiling, cancellation fee, unpaid reminder. Stored in
 * {@code administration.tnt_platform_options}, read through a short cache, every change journaled with a reason. A read
 * failure gives the defaults: a payment is never refused because the settings could not be read.
 */
@Service
public class MoneyRulesService implements IMoneyRulesPolicy {

    public static final String ACTION = "PLATFORM_MONEY_RULES_CHANGED";
    static final Duration TTL = Duration.ofSeconds(20);
    static final BigDecimal MAX_AMOUNT = new BigDecimal("100000000");

    public static class InvalidRulesException extends RuntimeException {
        public InvalidRulesException(String message) { super(message); }
    }

    private record Cached(MoneyRules rules, Instant until) { }

    private final DatabaseClient db;
    private final IAdminActionRecorder journal;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Cached> cache = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public MoneyRulesService(DatabaseClient db, IAdminActionRecorder journal) {
        this(db, journal, Clock.systemUTC());
    }

    public MoneyRulesService(DatabaseClient db, IAdminActionRecorder journal, Clock clock) {
        this.db = db;
        this.journal = journal;
        this.clock = clock;
    }

    @Override
    public Mono<MoneyRules> rulesOf(UUID tenantId) {
        Cached hit = cache.get(tenantId);
        if (hit != null && hit.until().isAfter(clock.instant())) {
            return Mono.just(hit.rules());
        }
        return current(tenantId)
                .doOnNext(r -> cache.put(tenantId, new Cached(r, clock.instant().plus(TTL))))
                .onErrorReturn(MoneyRules.defaults());
    }

    public Mono<MoneyRules> current(UUID tenantId) {
        return db.sql("""
                SELECT money_cash_variance_threshold, money_cash_remit_deadline_h, money_agency_share_percent,
                       money_cod_max_amount, money_cancellation_fee_percent, money_unpaid_reminder_days
                FROM administration.tnt_platform_options WHERE tenant_id = :t""")
                .bind("t", tenantId)
                .map((r, m) -> new MoneyRules(r.get("money_cash_variance_threshold", BigDecimal.class),
                        r.get("money_cash_remit_deadline_h", Integer.class),
                        r.get("money_agency_share_percent", BigDecimal.class),
                        r.get("money_cod_max_amount", BigDecimal.class),
                        r.get("money_cancellation_fee_percent", BigDecimal.class),
                        r.get("money_unpaid_reminder_days", Integer.class)))
                .one()
                .defaultIfEmpty(MoneyRules.defaults());
    }

    /**
     * Replaces the rules: threshold 0 to 100 000 000; remit deadline 1 to 720 hours; agency share and cancellation fee
     * 0 to 100 %; cash-on-delivery ceiling 0 to 100 000 000 (0 forbids it); unpaid reminder 1 to 365 days. A reason of 3
     * to 500 characters is mandatory; every change is journaled.
     */
    public Mono<MoneyRules> update(UUID tenantId, MoneyRules wanted, String reason, UUID adminUserId) {
        String why = reason == null ? "" : reason.strip();
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new InvalidRulesException("A reason of 3 to 500 characters is mandatory"));
        }
        if (wanted == null || wanted.cashVarianceThreshold() == null || wanted.agencySharePercent() == null
                || wanted.codMaxAmount() == null || wanted.cancellationFeePercent() == null) {
            return Mono.error(new InvalidRulesException("Every rule must be given"));
        }
        if (outside(wanted.cashVarianceThreshold(), BigDecimal.ZERO, MAX_AMOUNT)) {
            return Mono.error(new InvalidRulesException("The cash variance threshold is between 0 and 100 000 000"));
        }
        if (wanted.cashRemitDeadlineHours() < 1 || wanted.cashRemitDeadlineHours() > 720) {
            return Mono.error(new InvalidRulesException("The remit deadline is between 1 and 720 hours"));
        }
        BigDecimal hundred = new BigDecimal("100");
        if (outside(wanted.agencySharePercent(), BigDecimal.ZERO, hundred)) {
            return Mono.error(new InvalidRulesException("The agency share is between 0 and 100 %"));
        }
        if (outside(wanted.codMaxAmount(), BigDecimal.ZERO, MAX_AMOUNT)) {
            return Mono.error(new InvalidRulesException("The cash-on-delivery ceiling is between 0 and 100 000 000"));
        }
        if (outside(wanted.cancellationFeePercent(), BigDecimal.ZERO, hundred)) {
            return Mono.error(new InvalidRulesException("The cancellation fee is between 0 and 100 %"));
        }
        if (wanted.unpaidReminderDays() < 1 || wanted.unpaidReminderDays() > 365) {
            return Mono.error(new InvalidRulesException("The unpaid reminder is between 1 and 365 days"));
        }
        MoneyRules after = new MoneyRules(scale(wanted.cashVarianceThreshold()), wanted.cashRemitDeadlineHours(),
                scale(wanted.agencySharePercent()), scale(wanted.codMaxAmount()),
                scale(wanted.cancellationFeePercent()), wanted.unpaidReminderDays());
        return current(tenantId).flatMap(before -> {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("before", before);
            details.put("after", after);
            return db.sql("""
                    INSERT INTO administration.tnt_platform_options (tenant_id, money_cash_variance_threshold,
                        money_cash_remit_deadline_h, money_agency_share_percent, money_cod_max_amount,
                        money_cancellation_fee_percent, money_unpaid_reminder_days)
                    VALUES (:t, :th, :dl, :ag, :cod, :fee, :rem)
                    ON CONFLICT (tenant_id) DO UPDATE SET money_cash_variance_threshold = :th,
                        money_cash_remit_deadline_h = :dl, money_agency_share_percent = :ag,
                        money_cod_max_amount = :cod, money_cancellation_fee_percent = :fee,
                        money_unpaid_reminder_days = :rem, updated_at = now()""")
                    .bind("t", tenantId).bind("th", after.cashVarianceThreshold())
                    .bind("dl", after.cashRemitDeadlineHours()).bind("ag", after.agencySharePercent())
                    .bind("cod", after.codMaxAmount()).bind("fee", after.cancellationFeePercent())
                    .bind("rem", after.unpaidReminderDays())
                    .fetch().rowsUpdated()
                    .then(Mono.fromRunnable(() -> cache.remove(tenantId)))
                    .then(journal.record(new IAdminActionRecorder.AdminAction(adminUserId, ACTION, "PLATFORM_OPTIONS",
                            tenantId.toString(), tenantId, why, details)))
                    .thenReturn(after);
        });
    }

    private static boolean outside(BigDecimal v, BigDecimal min, BigDecimal max) {
        return v.compareTo(min) < 0 || v.compareTo(max) > 0;
    }

    private static BigDecimal scale(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
