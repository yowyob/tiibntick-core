package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RecipientChangeJournalPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientChange;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** {@link RecipientChangeJournalPort} on {@code gofp_recipient_changes} (changeset {@code la1q-001}). */
@Component
@RequiredArgsConstructor
public class R2dbcRecipientChangeJournal implements RecipientChangeJournalPort {

    private static final String COLUMNS = "id, delivery_need_id, delivery_id, changed_by, changed_at, phase, kind, "
            + "before_snapshot, after_snapshot, fee_amount, fee_currency, fee_status, courier_consent, note";

    private final DatabaseClient db;

    @Override
    public Mono<Void> record(RecipientChange c) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO gofp_recipient_changes (" + COLUMNS + ") VALUES "
                        + "(:id, :need, :delivery, :by, :at, :phase, :kind, :before, :after, :fee, :cur, :status, :consent, :note)")
                .bind("id", c.id()).bind("need", c.deliveryNeedId()).bind("by", c.changedBy())
                .bind("at", OffsetDateTime.ofInstant(c.changedAt(), ZoneOffset.UTC)).bind("phase", c.phase())
                .bind("kind", c.kind()).bind("before", c.beforeSnapshot()).bind("after", c.afterSnapshot())
                .bind("fee", c.feeAmount()).bind("cur", c.feeCurrency()).bind("status", c.feeStatus())
                .bind("consent", c.courierConsent());
        spec = c.deliveryId() == null ? spec.bindNull("delivery", UUID.class) : spec.bind("delivery", c.deliveryId());
        spec = c.note() == null ? spec.bindNull("note", String.class) : spec.bind("note", c.note());
        return spec.fetch().rowsUpdated().then();
    }

    @Override
    public Flux<RecipientChange> findByNeed(UUID deliveryNeedId) {
        return db.sql("SELECT " + COLUMNS + " FROM gofp_recipient_changes WHERE delivery_need_id = :n ORDER BY changed_at, id")
                .bind("n", deliveryNeedId).map((r, m) -> row(r)).all();
    }

    @Override
    public Flux<RecipientChange> findDue(int limit, long offset) {
        return db.sql("SELECT " + COLUMNS + " FROM gofp_recipient_changes WHERE fee_status = 'DUE' "
                        + "ORDER BY changed_at, id LIMIT :l OFFSET :o")
                .bind("l", limit).bind("o", offset).map((r, m) -> row(r)).all();
    }

    private static RecipientChange row(io.r2dbc.spi.Readable r) {
        OffsetDateTime at = r.get("changed_at", OffsetDateTime.class);
        return new RecipientChange(r.get("id", UUID.class), r.get("delivery_need_id", UUID.class),
                r.get("delivery_id", UUID.class), r.get("changed_by", UUID.class), at == null ? null : at.toInstant(),
                r.get("phase", String.class), r.get("kind", String.class), r.get("before_snapshot", String.class),
                r.get("after_snapshot", String.class), r.get("fee_amount", BigDecimal.class),
                r.get("fee_currency", String.class), r.get("fee_status", String.class),
                r.get("courier_consent", String.class), r.get("note", String.class));
    }

    @Override
    public Mono<RecipientChange> findById(UUID id) {
        return db.sql("SELECT " + COLUMNS + " FROM gofp_recipient_changes WHERE id = :id").bind("id", id)
                .map((r, m) -> row(r)).one();
    }

    @Override
    public Mono<Boolean> settle(UUID id, String feeStatus) {
        return db.sql("UPDATE gofp_recipient_changes SET fee_status = :s WHERE id = :id AND fee_status = 'DUE'")
                .bind("s", feeStatus).bind("id", id).fetch().rowsUpdated().map(n -> n > 0);
    }
}
