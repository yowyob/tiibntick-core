package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.application.port.out.IParcelRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.DestinationChangeRules;
import com.yowyob.tiibntick.core.auth.domain.model.ParcelRules;
import java.math.BigDecimal;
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
 * Parcel rules (D-315): the fee added to the delivery price when the sender changes the recipient after the pickup.
 * Stored in {@code administration.tnt_platform_options}, read through a short cache, every change journaled. A read
 * failure gives the defaults: a recipient change is never refused because the settings could not be read.
 */
@Service
public class ParcelRulesService implements IParcelRulesPolicy {

    public static final String ACTION = "PLATFORM_PARCEL_RULES_CHANGED";
    public static final String DESTINATION_ACTION = "PLATFORM_DESTINATION_CHANGE_RULES_CHANGED";
    static final Duration TTL = Duration.ofSeconds(20);
    static final BigDecimal MAX_FEE = new BigDecimal("1000000");

    public static class InvalidRulesException extends RuntimeException {
        public InvalidRulesException(String message) { super(message); }
    }

    private record Cached(ParcelRules rules, Instant until) { }

    private final DatabaseClient db;
    private final IAdminActionRecorder journal;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Cached> cache = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public ParcelRulesService(DatabaseClient db, IAdminActionRecorder journal) {
        this(db, journal, Clock.systemUTC());
    }

    public ParcelRulesService(DatabaseClient db, IAdminActionRecorder journal, Clock clock) {
        this.db = db;
        this.journal = journal;
        this.clock = clock;
    }

    @Override
    public Mono<ParcelRules> rulesOf(UUID tenantId) {
        Cached hit = cache.get(tenantId);
        if (hit != null && hit.until().isAfter(clock.instant())) {
            return Mono.just(hit.rules());
        }
        return read(tenantId)
                .doOnNext(r -> cache.put(tenantId, new Cached(r, clock.instant().plus(TTL))))
                .onErrorReturn(ParcelRules.defaults());
    }

    public Mono<ParcelRules> current(UUID tenantId) {
        return read(tenantId);
    }

    private Mono<ParcelRules> read(UUID tenantId) {
        return db.sql("""
                SELECT recipient_change_fee, recipient_change_currency, early_reminder_first_day,
                       early_reminder_second_day
                FROM administration.tnt_platform_options WHERE tenant_id = :t""")
                .bind("t", tenantId)
                .map((r, m) -> new ParcelRules(r.get("recipient_change_fee", BigDecimal.class),
                        r.get("recipient_change_currency", String.class),
                        r.get("early_reminder_first_day", Integer.class),
                        r.get("early_reminder_second_day", Integer.class)))
                .one()
                .defaultIfEmpty(ParcelRules.defaults());
    }

    /** Replaces the fee and keeps the reminders as they are. */
    public Mono<ParcelRules> update(UUID tenantId, BigDecimal fee, String currency, String reason, UUID adminUserId) {
        return update(tenantId, fee, currency, null, null, reason, adminUserId);
    }

    /**
     * Replaces the rules. The fee is between 0 and 1 000 000; the currency is a code of 3 to 8 letters; the reminders
     * (days after the deposit at the destination relay, {@code null} = unchanged) are between 0 (none) and 59, the first
     * before the second when both are set.
     */
    public Mono<ParcelRules> update(UUID tenantId, BigDecimal fee, String currency, Integer firstReminderDay,
                                    Integer secondReminderDay, String reason, UUID adminUserId) {
        String why = reason == null ? "" : reason.strip();
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new InvalidRulesException("A reason of 3 to 500 characters is mandatory"));
        }
        if (fee == null || fee.signum() < 0 || fee.compareTo(MAX_FEE) > 0) {
            return Mono.error(new InvalidRulesException("The fee must be between 0 and 1 000 000"));
        }
        String code = currency == null ? "" : currency.strip().toUpperCase();
        if (!code.matches("[A-Z]{3,8}")) {
            return Mono.error(new InvalidRulesException("The currency must be a code of 3 to 8 letters"));
        }
        return read(tenantId).flatMap(before -> {
            int first = firstReminderDay == null ? before.firstEarlyReminderDay() : firstReminderDay;
            int second = secondReminderDay == null ? before.secondEarlyReminderDay() : secondReminderDay;
            if (first < 0 || first > ParcelRules.MAX_REMINDER_DAY || second < 0 || second > ParcelRules.MAX_REMINDER_DAY) {
                return Mono.error(new InvalidRulesException("A reminder is between 0 (none) and "
                        + ParcelRules.MAX_REMINDER_DAY + " days after the deposit"));
            }
            if (first > 0 && second > 0 && first >= second) {
                return Mono.error(new InvalidRulesException("The first reminder must come before the second"));
            }
            ParcelRules after = new ParcelRules(fee.setScale(2, java.math.RoundingMode.HALF_UP), code, first, second);
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("before", before);
            details.put("after", after);
            return db.sql("""
                    INSERT INTO administration.tnt_platform_options (tenant_id, recipient_change_fee,
                        recipient_change_currency, early_reminder_first_day, early_reminder_second_day)
                    VALUES (:t, :f, :c, :d1, :d2)
                    ON CONFLICT (tenant_id) DO UPDATE SET recipient_change_fee = :f, recipient_change_currency = :c,
                        early_reminder_first_day = :d1, early_reminder_second_day = :d2, updated_at = now()""")
                    .bind("t", tenantId).bind("f", after.recipientChangeFee()).bind("c", after.currency())
                    .bind("d1", first).bind("d2", second)
                    .fetch().rowsUpdated()
                    .then(Mono.fromRunnable(() -> cache.remove(tenantId)))
                    .then(journal.record(new IAdminActionRecorder.AdminAction(adminUserId, ACTION, "PLATFORM_OPTIONS",
                            tenantId.toString(), tenantId, why, details)))
                    .thenReturn(after);
        });
    }

    // ── fee of a change of place after the pickup (D-342) ─────────────────────────────────────

    private record CachedDestination(DestinationChangeRules rules, Instant until) { }

    private final ConcurrentHashMap<UUID, CachedDestination> destinationCache = new ConcurrentHashMap<>();

    @Override
    public Mono<DestinationChangeRules> destinationChangeRulesOf(UUID tenantId) {
        CachedDestination hit = destinationCache.get(tenantId);
        if (hit != null && hit.until().isAfter(clock.instant())) {
            return Mono.just(hit.rules());
        }
        return currentDestination(tenantId)
                .doOnNext(r -> destinationCache.put(tenantId, new CachedDestination(r, clock.instant().plus(TTL))))
                .onErrorReturn(DestinationChangeRules.defaults());
    }

    public Mono<DestinationChangeRules> currentDestination(UUID tenantId) {
        return db.sql("""
                SELECT dest_change_reference_speed_kmh, dest_change_max_road_factor, dest_change_minimum_fee,
                       dest_change_consent_minutes
                FROM administration.tnt_platform_options WHERE tenant_id = :t""")
                .bind("t", tenantId)
                .map((r, m) -> new DestinationChangeRules(r.get("dest_change_reference_speed_kmh", Integer.class),
                        r.get("dest_change_max_road_factor", BigDecimal.class),
                        r.get("dest_change_minimum_fee", BigDecimal.class),
                        r.get("dest_change_consent_minutes", Integer.class)))
                .one()
                .defaultIfEmpty(DestinationChangeRules.defaults());
    }

    /**
     * Replaces the rules: reference speed 5 to 120 km/h, ceiling of the road coefficient 1 to 5, minimum fee 0 to
     * 1 000 000, time to answer 5 to 1 440 minutes; a reason of 3 to 500 characters is mandatory; every change journaled.
     */
    public Mono<DestinationChangeRules> updateDestination(UUID tenantId, DestinationChangeRules wanted, String reason,
                                                          UUID adminUserId) {
        String why = reason == null ? "" : reason.strip();
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new InvalidRulesException("A reason of 3 to 500 characters is mandatory"));
        }
        if (wanted == null || wanted.maxRoadFactor() == null || wanted.minimumFee() == null) {
            return Mono.error(new InvalidRulesException("Every rule must be given"));
        }
        if (wanted.referenceSpeedKmh() < 5 || wanted.referenceSpeedKmh() > 120) {
            return Mono.error(new InvalidRulesException("The reference speed is between 5 and 120 km/h"));
        }
        if (wanted.maxRoadFactor().compareTo(BigDecimal.ONE) < 0 || wanted.maxRoadFactor().compareTo(new BigDecimal("5")) > 0) {
            return Mono.error(new InvalidRulesException("The ceiling of the road coefficient is between 1 and 5"));
        }
        if (wanted.minimumFee().signum() < 0 || wanted.minimumFee().compareTo(MAX_FEE) > 0) {
            return Mono.error(new InvalidRulesException("The minimum fee must be between 0 and 1 000 000"));
        }
        if (wanted.consentMinutes() < 5 || wanted.consentMinutes() > 1440) {
            return Mono.error(new InvalidRulesException("The time to answer is between 5 and 1 440 minutes"));
        }
        DestinationChangeRules after = new DestinationChangeRules(wanted.referenceSpeedKmh(),
                wanted.maxRoadFactor().setScale(2, java.math.RoundingMode.HALF_UP),
                wanted.minimumFee().setScale(2, java.math.RoundingMode.HALF_UP), wanted.consentMinutes());
        return currentDestination(tenantId).flatMap(before -> {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("before", before);
            details.put("after", after);
            return db.sql("""
                    INSERT INTO administration.tnt_platform_options (tenant_id, dest_change_reference_speed_kmh,
                        dest_change_max_road_factor, dest_change_minimum_fee, dest_change_consent_minutes)
                    VALUES (:t, :s, :f, :m, :c)
                    ON CONFLICT (tenant_id) DO UPDATE SET dest_change_reference_speed_kmh = :s,
                        dest_change_max_road_factor = :f, dest_change_minimum_fee = :m, dest_change_consent_minutes = :c,
                        updated_at = now()""")
                    .bind("t", tenantId).bind("s", after.referenceSpeedKmh()).bind("f", after.maxRoadFactor())
                    .bind("m", after.minimumFee()).bind("c", after.consentMinutes())
                    .fetch().rowsUpdated()
                    .then(Mono.fromRunnable(() -> destinationCache.remove(tenantId)))
                    .then(journal.record(new IAdminActionRecorder.AdminAction(adminUserId, DESTINATION_ACTION,
                            "PLATFORM_OPTIONS", tenantId.toString(), tenantId, why, details)))
                    .thenReturn(after);
        });
    }
}
