package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DestinationChangeRequestStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DestinationChangeRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** {@link DestinationChangeRequestStore} on {@code gofp_destination_change_requests} (changeset {@code la1r-001}). */
@Component
@RequiredArgsConstructor
public class R2dbcDestinationChangeRequestStore implements DestinationChangeRequestStore {

    private static final String COLUMNS = "id, delivery_need_id, delivery_id, requested_by, courier_user_id, requested_at, "
            + "kind, new_address_id, new_relay_point_id, place_label, phase, extra_km, road_factor, fee_amount, "
            + "fee_currency, breakdown, status, expires_at, decided_at";

    private final DatabaseClient db;

    @Override
    public Mono<Void> insert(DestinationChangeRequest r) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO gofp_destination_change_requests (" + COLUMNS
                        + ") VALUES (:id, :need, :delivery, :by, :courier, :at, :kind, :addr, :relay, :label, :phase, :km, "
                        + ":factor, :fee, :cur, :breakdown, :status, :exp, :decided)")
                .bind("id", r.id()).bind("need", r.deliveryNeedId()).bind("delivery", r.deliveryId())
                .bind("by", r.requestedBy()).bind("courier", r.courierUserId())
                .bind("at", OffsetDateTime.ofInstant(r.requestedAt(), ZoneOffset.UTC)).bind("kind", r.kind())
                .bind("label", r.placeLabel()).bind("phase", r.phase()).bind("fee", r.feeAmount())
                .bind("cur", r.feeCurrency()).bind("status", r.status())
                .bind("exp", OffsetDateTime.ofInstant(r.expiresAt(), ZoneOffset.UTC));
        spec = r.newAddressId() == null ? spec.bindNull("addr", UUID.class) : spec.bind("addr", r.newAddressId());
        spec = r.newRelayPointId() == null ? spec.bindNull("relay", UUID.class) : spec.bind("relay", r.newRelayPointId());
        spec = r.extraKm() == null ? spec.bindNull("km", BigDecimal.class) : spec.bind("km", r.extraKm());
        spec = r.roadFactor() == null ? spec.bindNull("factor", BigDecimal.class) : spec.bind("factor", r.roadFactor());
        spec = r.breakdown() == null ? spec.bindNull("breakdown", String.class) : spec.bind("breakdown", r.breakdown());
        spec = r.decidedAt() == null ? spec.bindNull("decided", OffsetDateTime.class)
                : spec.bind("decided", OffsetDateTime.ofInstant(r.decidedAt(), ZoneOffset.UTC));
        return spec.fetch().rowsUpdated().then();
    }

    @Override
    public Mono<DestinationChangeRequest> findById(UUID id) {
        return db.sql("SELECT " + COLUMNS + " FROM gofp_destination_change_requests WHERE id = :id").bind("id", id)
                .map((r, m) -> row(r)).one();
    }

    @Override
    public Flux<DestinationChangeRequest> findByNeed(UUID deliveryNeedId) {
        return db.sql("SELECT " + COLUMNS + " FROM gofp_destination_change_requests WHERE delivery_need_id = :n "
                        + "ORDER BY requested_at DESC, id").bind("n", deliveryNeedId).map((r, m) -> row(r)).all();
    }

    @Override
    public Flux<DestinationChangeRequest> findPendingForCourier(UUID courierUserId) {
        return db.sql("SELECT " + COLUMNS + " FROM gofp_destination_change_requests WHERE courier_user_id = :c "
                        + "AND status = 'PENDING' ORDER BY requested_at, id").bind("c", courierUserId)
                .map((r, m) -> row(r)).all();
    }

    @Override
    public Flux<DestinationChangeRequest> findLapsed(Instant now, int limit) {
        return db.sql("SELECT " + COLUMNS + " FROM gofp_destination_change_requests WHERE status = 'PENDING' "
                        + "AND expires_at <= :now ORDER BY expires_at LIMIT :l")
                .bind("now", OffsetDateTime.ofInstant(now, ZoneOffset.UTC)).bind("l", limit)
                .map((r, m) -> row(r)).all();
    }

    @Override
    public Flux<DestinationChangeRequest> findRecent(String status, int limit, long offset) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("SELECT " + COLUMNS + " FROM gofp_destination_change_requests "
                + (status == null ? "" : "WHERE status = :s ") + "ORDER BY requested_at DESC, id LIMIT :l OFFSET :o");
        if (status != null) {
            spec = spec.bind("s", status);
        }
        return spec.bind("l", limit).bind("o", offset).map((r, m) -> row(r)).all();
    }

    @Override
    public Mono<Boolean> move(UUID id, String from, String to, Instant at) {
        return db.sql("UPDATE gofp_destination_change_requests SET status = :to, decided_at = :at "
                        + "WHERE id = :id AND status = :from")
                .bind("to", to).bind("at", OffsetDateTime.ofInstant(at, ZoneOffset.UTC)).bind("id", id).bind("from", from)
                .fetch().rowsUpdated().map(n -> n > 0);
    }

    private static DestinationChangeRequest row(io.r2dbc.spi.Readable r) {
        return new DestinationChangeRequest(r.get("id", UUID.class), r.get("delivery_need_id", UUID.class),
                r.get("delivery_id", UUID.class), r.get("requested_by", UUID.class), r.get("courier_user_id", UUID.class),
                instant(r.get("requested_at", OffsetDateTime.class)), r.get("kind", String.class),
                r.get("new_address_id", UUID.class), r.get("new_relay_point_id", UUID.class),
                r.get("place_label", String.class), r.get("phase", String.class), r.get("extra_km", BigDecimal.class),
                r.get("road_factor", BigDecimal.class), r.get("fee_amount", BigDecimal.class),
                r.get("fee_currency", String.class), r.get("breakdown", String.class), r.get("status", String.class),
                instant(r.get("expires_at", OffsetDateTime.class)), instant(r.get("decided_at", OffsetDateTime.class)));
    }

    private static Instant instant(OffsetDateTime t) {
        return t == null ? null : t.toInstant();
    }
}
