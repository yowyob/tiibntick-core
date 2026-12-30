package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.PoolingSuggestionRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion;
import io.r2dbc.spi.Row;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PoolingSuggestionPersistenceAdapter implements PoolingSuggestionRepository {

    private static final String COLUMNS = "id, tenant_id, delivery_id, giver_id, taker_id, taker_delivery_id, hub_id, hub_name, "
            + "hub_latitude, hub_longitude, giver_to_hub_km, hub_to_destination_km, giver_saved_km, taker_detour_km, "
            + "net_saved_km, road_checked, status, giver_answer, taker_answer, responsible_id, expires_at, deposited_at, completed_at, "
            + "created_at, updated_at";

    private final DatabaseClient db;

    @Override
    public Mono<PoolingSuggestion> save(PoolingSuggestion s) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO tnt_link.pooling_suggestions (" + COLUMNS + ") VALUES ("
                        + ":id, :tenant, :delivery, :giver, :taker, :takerDelivery, :hub, :hubName, :hubLat, :hubLng, "
                        + ":giverToHub, :hubToDest, :giverSaved, :detour, :net, :roadChecked, :status, :giverAnswer, :takerAnswer, "
                        + ":responsible, :expires, :deposited, :completed, :created, :updated) "
                        + "ON CONFLICT (id) DO UPDATE SET status = EXCLUDED.status, giver_answer = EXCLUDED.giver_answer, "
                        + "taker_answer = EXCLUDED.taker_answer, responsible_id = EXCLUDED.responsible_id, "
                        + "deposited_at = EXCLUDED.deposited_at, completed_at = EXCLUDED.completed_at, "
                        + "updated_at = EXCLUDED.updated_at")
                .bind("id", s.getId()).bind("tenant", s.getTenantId()).bind("delivery", s.getDeliveryId())
                .bind("giver", s.getGiverId()).bind("taker", s.getTakerId()).bind("takerDelivery", s.getTakerDeliveryId())
                .bind("hub", s.getHubId()).bind("hubLat", s.getHubPoint().latitude()).bind("hubLng", s.getHubPoint().longitude())
                .bind("giverToHub", km(s.getGiverToHubKm())).bind("hubToDest", km(s.getHubToDestinationKm()))
                .bind("giverSaved", km(s.getGiverSavedKm())).bind("detour", km(s.getTakerDetourKm()))
                .bind("net", km(s.getNetSavedKm())).bind("roadChecked", s.isRoadChecked()).bind("status", s.getStatus().name())
                .bind("responsible", s.getResponsibleId()).bind("expires", s.getExpiresAt())
                .bind("created", s.getCreatedAt()).bind("updated", s.getUpdatedAt());
        spec = nullable(spec, "hubName", s.getHubName(), String.class);
        spec = nullable(spec, "giverAnswer", answer(s.getGiverAccepted()), String.class);
        spec = nullable(spec, "takerAnswer", answer(s.getTakerAccepted()), String.class);
        spec = nullable(spec, "deposited", s.getDepositedAt(), Instant.class);
        spec = nullable(spec, "completed", s.getCompletedAt(), Instant.class);
        return spec.then().thenReturn(s);
    }

    private static BigDecimal km(double v) {
        return BigDecimal.valueOf(v).setScale(3, java.math.RoundingMode.HALF_UP);
    }

    private static String answer(Boolean accepted) {
        return accepted == null ? null : accepted ? "ACCEPTED" : "DECLINED";
    }

    private static <T> DatabaseClient.GenericExecuteSpec nullable(DatabaseClient.GenericExecuteSpec spec, String name,
                                                                  T value, Class<T> type) {
        return value == null ? spec.bindNull(name, type) : spec.bind(name, value);
    }

    @Override
    public Mono<PoolingSuggestion> findById(UUID tenantId, UUID id) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.pooling_suggestions WHERE tenant_id = :tenant AND id = :id")
                .bind("tenant", tenantId).bind("id", id).map((row, meta) -> toDomain(row)).one();
    }

    @Override
    public Flux<PoolingSuggestion> findInvolving(UUID tenantId, UUID actorId, int limit) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.pooling_suggestions WHERE tenant_id = :tenant "
                        + "AND (giver_id = :actor OR taker_id = :actor) ORDER BY created_at DESC LIMIT :limit")
                .bind("tenant", tenantId).bind("actor", actorId).bind("limit", limit).map((row, meta) -> toDomain(row)).all();
    }

    @Override
    public Flux<PoolingSuggestion> findAtHub(UUID tenantId, UUID hubId, Collection<String> statuses, int limit) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.pooling_suggestions WHERE tenant_id = :tenant AND hub_id = :hub "
                        + "AND status IN (:statuses) ORDER BY created_at DESC LIMIT :limit")
                .bind("tenant", tenantId).bind("hub", hubId).bind("statuses", java.util.List.copyOf(statuses))
                .bind("limit", limit).map((row, meta) -> toDomain(row)).all();
    }

    @Override
    public Flux<UUID> findLiveDeliveryIds(UUID tenantId, Collection<UUID> deliveryIds) {
        if (deliveryIds.isEmpty()) {
            return Flux.empty();
        }
        return db.sql("SELECT delivery_id FROM tnt_link.pooling_suggestions WHERE tenant_id = :tenant "
                        + "AND delivery_id IN (:ids) AND status IN ('SUGGESTED', 'ACCEPTED', 'DEPOSITED')")
                .bind("tenant", tenantId).bind("ids", java.util.List.copyOf(deliveryIds))
                .map((row, meta) -> row.get("delivery_id", UUID.class)).all();
    }

    @Override
    public Flux<PoolingSuggestion> findDueForExpiry(Instant now) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.pooling_suggestions WHERE status = 'SUGGESTED' "
                        + "AND expires_at <= :now ORDER BY expires_at LIMIT 200")
                .bind("now", now).map((row, meta) -> toDomain(row)).all();
    }

    private static Boolean answered(String value) {
        return value == null ? null : "ACCEPTED".equals(value);
    }

    private static PoolingSuggestion toDomain(Row row) {
        return PoolingSuggestion.builder()
                .id(row.get("id", UUID.class)).tenantId(row.get("tenant_id", UUID.class))
                .deliveryId(row.get("delivery_id", UUID.class)).giverId(row.get("giver_id", UUID.class))
                .takerId(row.get("taker_id", UUID.class)).takerDeliveryId(row.get("taker_delivery_id", UUID.class))
                .hubId(row.get("hub_id", UUID.class)).hubName(row.get("hub_name", String.class))
                .hubPoint(GeoPoint.of(row.get("hub_latitude", Double.class), row.get("hub_longitude", Double.class)))
                .giverToHubKm(row.get("giver_to_hub_km", BigDecimal.class).doubleValue())
                .hubToDestinationKm(row.get("hub_to_destination_km", BigDecimal.class).doubleValue())
                .giverSavedKm(row.get("giver_saved_km", BigDecimal.class).doubleValue())
                .takerDetourKm(row.get("taker_detour_km", BigDecimal.class).doubleValue())
                .netSavedKm(row.get("net_saved_km", BigDecimal.class).doubleValue())
                .roadChecked(Boolean.TRUE.equals(row.get("road_checked", Boolean.class)))
                .status(PoolingStatus.valueOf(row.get("status", String.class)))
                .giverAccepted(answered(row.get("giver_answer", String.class)))
                .takerAccepted(answered(row.get("taker_answer", String.class)))
                .responsibleId(row.get("responsible_id", UUID.class)).expiresAt(row.get("expires_at", Instant.class))
                .depositedAt(row.get("deposited_at", Instant.class)).completedAt(row.get("completed_at", Instant.class))
                .createdAt(row.get("created_at", Instant.class)).updatedAt(row.get("updated_at", Instant.class)).build();
    }
}
