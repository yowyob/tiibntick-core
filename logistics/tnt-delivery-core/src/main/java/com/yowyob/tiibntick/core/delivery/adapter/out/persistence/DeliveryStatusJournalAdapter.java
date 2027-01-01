package com.yowyob.tiibntick.core.delivery.adapter.out.persistence;

import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryStatusJournal;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/** {@link DeliveryStatusJournal} over {@code tnt_delivery_status_history} (D-418). */
@Repository
public class DeliveryStatusJournalAdapter implements DeliveryStatusJournal {

    private static final Logger log = LoggerFactory.getLogger(DeliveryStatusJournalAdapter.class);
    static final int MAX_REASON = 500;

    private final DatabaseClient db;

    public DeliveryStatusJournalAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Void> afterSave(Delivery d, String previousStatus) {
        String now = d.getStatus().name();
        if (now.equals(previousStatus)) {
            return Mono.empty();
        }
        var spec = db.sql("""
                INSERT INTO tnt_delivery_status_history (tenant_id, delivery_id, from_status, to_status, occurred_at,
                    delivery_person_id, attempt_count, relay_hub_id, reason, late, estimated_delivery_time,
                    agreed_amount, agreed_currency)
                VALUES (:tenant, :delivery, :from, :to, :at, :person, :attempts, :hub, :reason, :late, :eta, :amount, :currency)""")
                .bind("delivery", d.getId()).bind("to", now).bind("late", d.isLate())
                .bind("at", OffsetDateTime.ofInstant(Instant.now(), ZoneOffset.UTC))
                .bind("attempts", d.getAttemptCount());
        spec = nullable(spec, "tenant", d.getTenantId(), UUID.class);
        spec = nullable(spec, "from", previousStatus, String.class);
        spec = nullable(spec, "person", d.getDeliveryPersonId(), UUID.class);
        spec = nullable(spec, "hub", d.getRelayHubId(), UUID.class);
        spec = nullable(spec, "reason", reason(d), String.class);
        Instant eta = d.getCurrentEta() != null ? d.getCurrentEta().estimatedArrival() : d.getEstimatedDeliveryTime();
        spec = nullable(spec, "eta", eta == null ? null : OffsetDateTime.ofInstant(eta, ZoneOffset.UTC), OffsetDateTime.class);
        spec = nullable(spec, "amount", d.getAgreedAmount(), BigDecimal.class);
        spec = nullable(spec, "currency", d.getAgreedCurrency(), String.class);
        return spec.fetch().rowsUpdated().then()
                .onErrorResume(e -> {
                    log.warn("DELIVERY_JOURNAL_FAILED delivery={} status={}: {}", d.getId(), now, e.toString());
                    return Mono.empty();
                });
    }

    /** What explains the state, when the delivery says so. */
    private static String reason(Delivery d) {
        String r = switch (d.getStatus()) {
            case CANCELLED -> d.getCancellationReason();
            case FAILED -> d.getFailureReason() == null ? null : d.getFailureReason().name();
            case DELIVERY_ATTEMPT_FAILED -> d.getLastAttemptReason() == null ? null : d.getLastAttemptReason().name();
            default -> null;
        };
        return r == null || r.length() <= MAX_REASON ? r : r.substring(0, MAX_REASON);
    }

    @Override
    public Flux<Change> history(UUID deliveryId) {
        return db.sql("""
                SELECT id, delivery_id, from_status, to_status, occurred_at, delivery_person_id, attempt_count,
                       relay_hub_id, reason, late, estimated_delivery_time, agreed_amount, agreed_currency
                FROM tnt_delivery_status_history WHERE delivery_id = :delivery ORDER BY occurred_at, id""")
                .bind("delivery", deliveryId)
                .map((row, meta) -> new Change(row.get("id", UUID.class), row.get("delivery_id", UUID.class),
                        row.get("from_status", String.class), row.get("to_status", String.class),
                        instant(row.get("occurred_at", OffsetDateTime.class)), row.get("delivery_person_id", UUID.class),
                        row.get("attempt_count", Integer.class), row.get("relay_hub_id", UUID.class),
                        row.get("reason", String.class), Boolean.TRUE.equals(row.get("late", Boolean.class)),
                        instant(row.get("estimated_delivery_time", OffsetDateTime.class)),
                        row.get("agreed_amount", BigDecimal.class), row.get("agreed_currency", String.class)))
                .all();
    }

    private static Instant instant(OffsetDateTime t) {
        return t == null ? null : t.toInstant();
    }

    private static <T> org.springframework.r2dbc.core.DatabaseClient.GenericExecuteSpec nullable(
            org.springframework.r2dbc.core.DatabaseClient.GenericExecuteSpec spec, String name, T value, Class<T> type) {
        return value == null ? spec.bindNull(name, type) : spec.bind(name, value);
    }
}
