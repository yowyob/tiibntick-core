package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.linkback.application.port.out.ReputationRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.DeliveryReputationEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ReputationPersistenceAdapter implements ReputationRepository {

    private final DatabaseClient db;

    @Override
    public Mono<Boolean> recordOnce(DeliveryReputationEvent e) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO tnt_link.delivery_reputation_events "
                        + "(delivery_id, tenant_id, node_id, zone_id, verified, distance_m, points, occurred_at) "
                        + "VALUES (:delivery, :tenant, :node, :zone, :verified, :distance, :points, :at) "
                        + "ON CONFLICT (delivery_id) DO NOTHING")
                .bind("delivery", e.deliveryId()).bind("tenant", e.tenantId()).bind("node", e.nodeId())
                .bind("verified", e.verified()).bind("points", e.points()).bind("at", e.occurredAt());
        spec = e.zoneId() == null ? spec.bindNull("zone", UUID.class) : spec.bind("zone", e.zoneId());
        spec = e.distanceMeters() == null ? spec.bindNull("distance", Double.class) : spec.bind("distance", e.distanceMeters());
        return spec.fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Mono<Void> forget(UUID deliveryId) {
        return db.sql("DELETE FROM tnt_link.delivery_reputation_events WHERE delivery_id = :delivery")
                .bind("delivery", deliveryId).fetch().rowsUpdated().then();
    }

    @Override
    public Flux<ZoneRank> zoneRanking(UUID tenantId, UUID zoneId, Instant from, Instant to, int limit) {
        return db.sql("SELECT node_id, COUNT(*) AS n FROM tnt_link.delivery_reputation_events "
                        + "WHERE tenant_id = :tenant AND zone_id = :zone AND verified AND occurred_at >= :from AND occurred_at < :to "
                        + "GROUP BY node_id ORDER BY n DESC, MIN(occurred_at) ASC LIMIT :limit")
                .bind("tenant", tenantId).bind("zone", zoneId).bind("from", from).bind("to", to).bind("limit", limit)
                .map((row, meta) -> new ZoneRank(row.get("node_id", UUID.class), row.get("n", Long.class))).all();
    }

    @Override
    public Mono<Long> countVerified(UUID tenantId, UUID zoneId, UUID nodeId, Instant from, Instant to) {
        return db.sql("SELECT COUNT(*) AS n FROM tnt_link.delivery_reputation_events WHERE tenant_id = :tenant "
                        + "AND zone_id = :zone AND node_id = :node AND verified AND occurred_at >= :from AND occurred_at < :to")
                .bind("tenant", tenantId).bind("zone", zoneId).bind("node", nodeId).bind("from", from).bind("to", to)
                .map((row, meta) -> row.get("n", Long.class)).one().defaultIfEmpty(0L);
    }
}
