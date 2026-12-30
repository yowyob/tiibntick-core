package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.application.port.out.IMarketRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.MarketRules;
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
 * Market rules (D-372, D-383): the commission of the platform on a Market order (10 % by default) and the days before a
 * quote request expires (7 by default). Stored in {@code administration.tnt_platform_options}, read through a short
 * cache, every change journaled. A read failure gives the defaults: an order is never refused because the settings
 * could not be read.
 */
@Service
public class MarketRulesService implements IMarketRulesPolicy {

    public static final String ACTION = "PLATFORM_MARKET_RULES_CHANGED";
    static final Duration TTL = Duration.ofSeconds(20);
    /** The platform keeps at most half of an order. */
    static final BigDecimal MAX_RATE = new BigDecimal("0.5000");
    static final int MAX_EXPIRY_DAYS = 90;

    public static class InvalidRulesException extends RuntimeException {
        public InvalidRulesException(String message) { super(message); }
    }

    private record Cached(MarketRules rules, Instant until) { }

    private final DatabaseClient db;
    private final IAdminActionRecorder journal;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Cached> cache = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public MarketRulesService(DatabaseClient db, IAdminActionRecorder journal) {
        this(db, journal, Clock.systemUTC());
    }

    public MarketRulesService(DatabaseClient db, IAdminActionRecorder journal, Clock clock) {
        this.db = db;
        this.journal = journal;
        this.clock = clock;
    }

    @Override
    public Mono<MarketRules> rulesOf(UUID tenantId) {
        Cached hit = cache.get(tenantId);
        if (hit != null && hit.until().isAfter(clock.instant())) {
            return Mono.just(hit.rules());
        }
        return read(tenantId)
                .doOnNext(r -> cache.put(tenantId, new Cached(r, clock.instant().plus(TTL))))
                .onErrorReturn(MarketRules.defaults());
    }

    public Mono<MarketRules> current(UUID tenantId) {
        return read(tenantId);
    }

    private Mono<MarketRules> read(UUID tenantId) {
        return db.sql("""
                SELECT market_commission_rate, market_quote_expiry_days
                FROM administration.tnt_platform_options WHERE tenant_id = :t""")
                .bind("t", tenantId)
                .map((r, m) -> new MarketRules(r.get("market_commission_rate", BigDecimal.class),
                        r.get("market_quote_expiry_days", Integer.class)))
                .one()
                .defaultIfEmpty(MarketRules.defaults());
    }

    /**
     * Replaces the rules. The rate is between 0 and 0.5 (four decimals); the days between 1 and 90; {@code null} keeps
     * the current value; a reason of 3 to 500 characters is mandatory.
     */
    public Mono<MarketRules> update(UUID tenantId, BigDecimal commissionRate, Integer quoteExpiryDays, String reason,
                                    UUID adminUserId) {
        String why = reason == null ? "" : reason.strip();
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new InvalidRulesException("A reason of 3 to 500 characters is mandatory"));
        }
        if (commissionRate != null && (commissionRate.signum() < 0 || commissionRate.compareTo(MAX_RATE) > 0)) {
            return Mono.error(new InvalidRulesException("The commission rate must be between 0 and 0.5 (50 %)"));
        }
        if (quoteExpiryDays != null && (quoteExpiryDays < 1 || quoteExpiryDays > MAX_EXPIRY_DAYS)) {
            return Mono.error(new InvalidRulesException("A quote request expires after 1 to " + MAX_EXPIRY_DAYS + " days"));
        }
        return read(tenantId).flatMap(before -> {
            MarketRules after = new MarketRules(
                    commissionRate == null ? before.commissionRate() : commissionRate.setScale(4, RoundingMode.HALF_UP),
                    quoteExpiryDays == null ? before.quoteExpiryDays() : quoteExpiryDays);
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("before", before);
            details.put("after", after);
            return db.sql("""
                    INSERT INTO administration.tnt_platform_options (tenant_id, market_commission_rate,
                        market_quote_expiry_days)
                    VALUES (:t, :r, :d)
                    ON CONFLICT (tenant_id) DO UPDATE SET market_commission_rate = :r, market_quote_expiry_days = :d,
                        updated_at = now()""")
                    .bind("t", tenantId).bind("r", after.commissionRate()).bind("d", after.quoteExpiryDays())
                    .fetch().rowsUpdated()
                    .then(Mono.fromRunnable(() -> cache.remove(tenantId)))
                    .then(journal.record(new IAdminActionRecorder.AdminAction(adminUserId, ACTION, "PLATFORM_OPTIONS",
                            tenantId.toString(), tenantId, why, details)))
                    .thenReturn(after);
        });
    }
}
