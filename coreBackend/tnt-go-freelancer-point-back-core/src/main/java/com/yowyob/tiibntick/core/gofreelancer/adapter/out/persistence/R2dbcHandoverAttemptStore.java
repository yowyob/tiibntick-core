package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * {@link IHandoverAttemptStore} on {@code gofp_handover_attempts} (changeset {@code la1bis-001}). A wrong code is counted
 * in ONE statement (insert or update), so two simultaneous wrong codes are both counted and the block cannot be skipped.
 */
@Component
@RequiredArgsConstructor
public class R2dbcHandoverAttemptStore implements IHandoverAttemptStore {

    private final DatabaseClient db;

    @Override
    public Mono<Instant> blockedUntil(UUID deliveryId, HandoverStep step) {
        return db.sql("SELECT blocked_until FROM gofp_handover_attempts "
                        + "WHERE delivery_id = :d AND step = :s AND blocked_until > now()")
                .bind("d", deliveryId).bind("s", step.name())
                .map((row, meta) -> row.get("blocked_until", OffsetDateTime.class).toInstant())
                .one();
    }

    @Override
    public Mono<Failure> recordFailure(UUID deliveryId, HandoverStep step, int maxAttempts, Duration blockFor,
                                       int alertThreshold) {
        // "series": the wrong codes in a row; a block that has run out starts a new one.
        String series = "(CASE WHEN a.blocked_until IS NOT NULL AND a.blocked_until <= now() THEN 0 ELSE a.failures END + 1)";
        return db.sql("""
                        INSERT INTO gofp_handover_attempts AS a (delivery_id, step, failures, cumulative, last_failure_at,
                                                                 blocked_until, alerted_at)
                        VALUES (:d, :s, 1, 1, now(),
                                CASE WHEN 1 >= :max THEN now() + make_interval(secs => :block) END,
                                CASE WHEN 1 >= :alert THEN now() END)
                        ON CONFLICT (delivery_id, step) DO UPDATE SET
                            failures = %1$s,
                            cumulative = a.cumulative + 1,
                            last_failure_at = now(),
                            blocked_until = CASE WHEN %1$s >= :max THEN now() + make_interval(secs => :block)
                                                 WHEN a.blocked_until IS NOT NULL AND a.blocked_until <= now() THEN NULL
                                                 ELSE a.blocked_until END,
                            alerted_at = CASE WHEN a.alerted_at IS NULL AND a.cumulative + 1 >= :alert THEN now()
                                              ELSE a.alerted_at END
                        RETURNING failures, cumulative, blocked_until, (alerted_at = now()) AS alert_raised
                        """.formatted(series))
                .bind("d", deliveryId).bind("s", step.name())
                .bind("max", maxAttempts).bind("block", (double) blockFor.toSeconds()).bind("alert", alertThreshold)
                .map((row, meta) -> {
                    OffsetDateTime until = row.get("blocked_until", OffsetDateTime.class);
                    return new Failure(row.get("failures", Integer.class), row.get("cumulative", Integer.class),
                            until == null ? null : until.toInstant(),
                            Boolean.TRUE.equals(row.get("alert_raised", Boolean.class)));
                })
                .one();
    }

    @Override
    public Mono<Void> recordSuccess(UUID deliveryId, HandoverStep step) {
        return db.sql("UPDATE gofp_handover_attempts SET failures = 0, blocked_until = NULL "
                        + "WHERE delivery_id = :d AND step = :s AND (failures <> 0 OR blocked_until IS NOT NULL)")
                .bind("d", deliveryId).bind("s", step.name())
                .fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Boolean> unblock(UUID deliveryId, HandoverStep step) {
        return db.sql("UPDATE gofp_handover_attempts SET failures = 0, blocked_until = NULL "
                        + "WHERE delivery_id = :d AND step = :s")
                .bind("d", deliveryId).bind("s", step.name())
                .fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Flux<Attempt> alerted(int limit) {
        return db.sql("SELECT delivery_id, step, failures, cumulative, blocked_until, alerted_at, last_failure_at "
                        + "FROM gofp_handover_attempts WHERE alerted_at IS NOT NULL ORDER BY alerted_at DESC LIMIT :l")
                .bind("l", Math.max(1, Math.min(limit, 200)))
                .map((row, meta) -> new Attempt(row.get("delivery_id", UUID.class),
                        HandoverStep.valueOf(row.get("step", String.class)),
                        row.get("failures", Integer.class), row.get("cumulative", Integer.class),
                        instant(row.get("blocked_until", OffsetDateTime.class)),
                        instant(row.get("alerted_at", OffsetDateTime.class)),
                        instant(row.get("last_failure_at", OffsetDateTime.class))))
                .all();
    }

    private static Instant instant(OffsetDateTime t) {
        return t == null ? null : t.toInstant();
    }
}
