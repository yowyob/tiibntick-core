package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptJournal;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** {@link IHandoverAttemptJournal} on {@code gofp_handover_attempt_journal} (changeset {@code la1s-001}), append-only. */
@Component
@RequiredArgsConstructor
public class R2dbcHandoverAttemptJournal implements IHandoverAttemptJournal {

    private final DatabaseClient db;

    @Override
    public Mono<Void> append(UUID deliveryId, UUID tenantId, HandoverStep step, Outcome outcome, UUID actorUserId) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO gofp_handover_attempt_journal "
                        + "(delivery_id, tenant_id, step, outcome, actor_user_id) VALUES (:d, :t, :s, :o, :a)")
                .bind("d", deliveryId).bind("s", step.name()).bind("o", outcome.name());
        spec = tenantId == null ? spec.bindNull("t", UUID.class) : spec.bind("t", tenantId);
        spec = actorUserId == null ? spec.bindNull("a", UUID.class) : spec.bind("a", actorUserId);
        return spec.fetch().rowsUpdated().then();
    }

    @Override
    public Flux<Entry> find(Query q) {
        StringBuilder sql = new StringBuilder("SELECT id, occurred_at, delivery_id, tenant_id, step, outcome, actor_user_id "
                + "FROM gofp_handover_attempt_journal WHERE 1 = 1");
        if (q.deliveryId() != null) sql.append(" AND delivery_id = :d");
        if (q.step() != null) sql.append(" AND step = :s");
        if (q.outcome() != null) sql.append(" AND outcome = :o");
        if (q.actorUserId() != null) sql.append(" AND actor_user_id = :a");
        if (q.from() != null) sql.append(" AND occurred_at >= :from");
        if (q.to() != null) sql.append(" AND occurred_at < :to");
        sql.append(" ORDER BY occurred_at DESC, id LIMIT :l OFFSET :off");
        DatabaseClient.GenericExecuteSpec spec = db.sql(sql.toString())
                .bind("l", Math.max(1, Math.min(q.limit(), 200))).bind("off", Math.max(0, q.offset()));
        if (q.deliveryId() != null) spec = spec.bind("d", q.deliveryId());
        if (q.step() != null) spec = spec.bind("s", q.step().name());
        if (q.outcome() != null) spec = spec.bind("o", q.outcome().name());
        if (q.actorUserId() != null) spec = spec.bind("a", q.actorUserId());
        if (q.from() != null) spec = spec.bind("from", q.from().atOffset(ZoneOffset.UTC));
        if (q.to() != null) spec = spec.bind("to", q.to().atOffset(ZoneOffset.UTC));
        return spec.map((row, meta) -> new Entry(row.get("id", UUID.class),
                        row.get("occurred_at", OffsetDateTime.class).toInstant(), row.get("delivery_id", UUID.class),
                        row.get("tenant_id", UUID.class), HandoverStep.valueOf(row.get("step", String.class)),
                        Outcome.valueOf(row.get("outcome", String.class)), row.get("actor_user_id", UUID.class)))
                .all();
    }
}
