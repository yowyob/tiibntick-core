package com.yowyob.tiibntick.core.actor.adapter.out.persistence;

import com.yowyob.tiibntick.core.actor.application.port.out.IKycSubmissionRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/** R2DBC storage of the KYC files: single statements, no read-then-write. */
@Repository
public class R2dbcKycSubmissionRepository implements IKycSubmissionRepository {

    private final DatabaseClient db;

    public R2dbcKycSubmissionRepository(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Void> record(UUID tenantId, UUID actorId, String actorType, String documentType, String documentRef) {
        return db.sql("INSERT INTO tnt_actor.tnt_actor_kyc_submission "
                        + "(id, tenant_id, actor_id, actor_type, document_type, document_ref, submitted_at) "
                        + "VALUES (:id, :t, :a, :at, :dt, :dr, :now)")
                .bind("id", UUID.randomUUID()).bind("t", tenantId).bind("a", actorId).bind("at", actorType)
                .bind("dt", documentType).bind("dr", documentRef).bind("now", OffsetDateTime.now(ZoneOffset.UTC))
                .fetch().rowsUpdated().then();
    }

    @Override
    public Flux<Submission> findByActor(UUID tenantId, UUID actorId) {
        return db.sql("SELECT * FROM tnt_actor.tnt_actor_kyc_submission WHERE tenant_id = :t AND actor_id = :a "
                        + "ORDER BY submitted_at DESC LIMIT 20")
                .bind("t", tenantId).bind("a", actorId)
                .map((row, md) -> new Submission(row.get("id", UUID.class), row.get("tenant_id", UUID.class),
                        row.get("actor_id", UUID.class), row.get("actor_type", String.class),
                        row.get("document_type", String.class), row.get("document_ref", String.class),
                        instant(row.get("submitted_at", OffsetDateTime.class)), row.get("decision", String.class),
                        row.get("decided_by", UUID.class), instant(row.get("decided_at", OffsetDateTime.class)),
                        row.get("rejection_reason", String.class)))
                .all();
    }

    @Override
    public Mono<Void> markDecided(UUID tenantId, UUID actorId, String decision, UUID decidedBy, String rejectionReason) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("UPDATE tnt_actor.tnt_actor_kyc_submission "
                        + "SET decision = :d, decided_by = :by, decided_at = :now, rejection_reason = :r "
                        + "WHERE tenant_id = :t AND actor_id = :a AND decision IS NULL")
                .bind("d", decision).bind("now", OffsetDateTime.now(ZoneOffset.UTC)).bind("t", tenantId).bind("a", actorId);
        spec = decidedBy == null ? spec.bindNull("by", UUID.class) : spec.bind("by", decidedBy);
        spec = rejectionReason == null ? spec.bindNull("r", String.class) : spec.bind("r", rejectionReason);
        return spec.fetch().rowsUpdated().then();
    }

    private static Instant instant(OffsetDateTime t) {
        return t == null ? null : t.toInstant();
    }
}
