package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayStepCodeStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayStepCode;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** {@link IRelayStepCodeStore} on {@code gofp_relay_step_codes} (changeset {@code la1bis-001}). */
@Component
@RequiredArgsConstructor
public class R2dbcRelayStepCodeStore implements IRelayStepCodeStore {

    private static final String COLUMNS = "id, delivery_id, relay_point_id, kind, code_hash, code_enc, issued_at, consumed_at";

    private final DatabaseClient db;

    @Override
    public Mono<RelayStepCode> findOpen(UUID deliveryId, RelayStepCode.Kind kind) {
        return db.sql("SELECT " + COLUMNS + " FROM gofp_relay_step_codes "
                        + "WHERE delivery_id = :d AND kind = :k AND consumed_at IS NULL")
                .bind("d", deliveryId).bind("k", kind.name())
                .map((row, meta) -> map(row)).one();
    }

    @Override
    public Mono<RelayStepCode> issue(UUID deliveryId, UUID relayPointId, RelayStepCode.Kind kind, String codeHash,
                                     String codeEnc) {
        return db.sql("INSERT INTO gofp_relay_step_codes (delivery_id, relay_point_id, kind, code_hash, code_enc) "
                        + "VALUES (:d, :r, :k, :h, :e) ON CONFLICT (delivery_id, kind) WHERE consumed_at IS NULL DO NOTHING")
                .bind("d", deliveryId).bind("r", relayPointId).bind("k", kind.name()).bind("h", codeHash).bind("e", codeEnc)
                .fetch().rowsUpdated()
                .then(Mono.defer(() -> findOpen(deliveryId, kind)));
    }

    @Override
    public Mono<Void> consume(UUID deliveryId, RelayStepCode.Kind kind) {
        return db.sql("UPDATE gofp_relay_step_codes SET consumed_at = now() "
                        + "WHERE delivery_id = :d AND kind = :k AND consumed_at IS NULL")
                .bind("d", deliveryId).bind("k", kind.name())
                .fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Void> discardOpenForOtherRelay(UUID deliveryId, RelayStepCode.Kind kind, UUID relayPointId) {
        return db.sql("DELETE FROM gofp_relay_step_codes "
                        + "WHERE delivery_id = :d AND kind = :k AND consumed_at IS NULL AND relay_point_id <> :r")
                .bind("d", deliveryId).bind("k", kind.name()).bind("r", relayPointId)
                .fetch().rowsUpdated().then();
    }

    private static RelayStepCode map(io.r2dbc.spi.Readable row) {
        OffsetDateTime consumed = row.get("consumed_at", OffsetDateTime.class);
        return new RelayStepCode(row.get("id", UUID.class), row.get("delivery_id", UUID.class),
                row.get("relay_point_id", UUID.class), RelayStepCode.Kind.valueOf(row.get("kind", String.class)),
                row.get("code_hash", String.class), row.get("code_enc", String.class),
                row.get("issued_at", OffsetDateTime.class).toInstant(), consumed == null ? null : consumed.toInstant());
    }
}
