package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.linkback.application.port.out.ChallengeRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.ZoneChallenge;
import io.r2dbc.spi.Row;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ChallengePersistenceAdapter implements ChallengeRepository {

    private static final String COLUMNS = "id, tenant_id, zone_id, title, description, target, reward_points, starts_at, "
            + "ends_at, cancelled, created_by, created_at";

    private final DatabaseClient db;

    @Override
    public Mono<ZoneChallenge> save(ZoneChallenge c) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO tnt_link.zone_challenges (" + COLUMNS + ") VALUES "
                        + "(:id, :tenant, :zone, :title, :description, :target, :reward, :starts, :ends, :cancelled, :by, :created) "
                        + "ON CONFLICT (id) DO UPDATE SET cancelled = EXCLUDED.cancelled")
                .bind("id", c.getId()).bind("tenant", c.getTenantId()).bind("zone", c.getZoneId())
                .bind("title", c.getTitle()).bind("target", c.getTarget()).bind("reward", c.getRewardPoints())
                .bind("starts", c.getStartsAt()).bind("ends", c.getEndsAt()).bind("cancelled", c.isCancelled())
                .bind("by", c.getCreatedBy()).bind("created", c.getCreatedAt());
        spec = c.getDescription() == null ? spec.bindNull("description", String.class) : spec.bind("description", c.getDescription());
        return spec.then().thenReturn(c);
    }

    @Override
    public Mono<ZoneChallenge> findById(UUID tenantId, UUID id) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.zone_challenges WHERE tenant_id = :tenant AND id = :id")
                .bind("tenant", tenantId).bind("id", id).map((row, meta) -> toDomain(row)).one();
    }

    @Override
    public Flux<ZoneChallenge> findOpen(UUID tenantId, UUID zoneId, Instant now, int limit) {
        String where = "tenant_id = :tenant AND NOT cancelled AND ends_at > :now" + (zoneId == null ? "" : " AND zone_id = :zone");
        DatabaseClient.GenericExecuteSpec spec = db.sql("SELECT " + COLUMNS + " FROM tnt_link.zone_challenges WHERE " + where
                        + " ORDER BY ends_at ASC LIMIT :limit")
                .bind("tenant", tenantId).bind("now", now).bind("limit", limit);
        if (zoneId != null) {
            spec = spec.bind("zone", zoneId);
        }
        return spec.map((row, meta) -> toDomain(row)).all();
    }

    @Override
    public Flux<ZoneChallenge> findActiveInZone(UUID tenantId, UUID zoneId, Instant now) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.zone_challenges WHERE tenant_id = :tenant AND zone_id = :zone "
                        + "AND NOT cancelled AND starts_at <= :now AND ends_at > :now")
                .bind("tenant", tenantId).bind("zone", zoneId).bind("now", now).map((row, meta) -> toDomain(row)).all();
    }

    @Override
    public Mono<Boolean> markCompleted(UUID challengeId, UUID nodeId, int rewardPoints, Instant now) {
        return db.sql("INSERT INTO tnt_link.challenge_completions (challenge_id, node_id, reward_points, completed_at) "
                        + "VALUES (:challenge, :node, :reward, :now) ON CONFLICT DO NOTHING")
                .bind("challenge", challengeId).bind("node", nodeId).bind("reward", rewardPoints).bind("now", now)
                .fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Flux<UUID> completedBy(UUID nodeId, Collection<UUID> challengeIds) {
        if (challengeIds.isEmpty()) {
            return Flux.empty();
        }
        return db.sql("SELECT challenge_id FROM tnt_link.challenge_completions WHERE node_id = :node AND challenge_id IN (:ids)")
                .bind("node", nodeId).bind("ids", List.copyOf(challengeIds))
                .map((row, meta) -> row.get("challenge_id", UUID.class)).all();
    }

    private static ZoneChallenge toDomain(Row row) {
        return ZoneChallenge.builder().id(row.get("id", UUID.class)).tenantId(row.get("tenant_id", UUID.class))
                .zoneId(row.get("zone_id", UUID.class)).title(row.get("title", String.class))
                .description(row.get("description", String.class)).target(row.get("target", Integer.class))
                .rewardPoints(row.get("reward_points", Integer.class)).startsAt(row.get("starts_at", Instant.class))
                .endsAt(row.get("ends_at", Instant.class)).cancelled(Boolean.TRUE.equals(row.get("cancelled", Boolean.class)))
                .createdBy(row.get("created_by", UUID.class)).createdAt(row.get("created_at", Instant.class)).build();
    }
}
