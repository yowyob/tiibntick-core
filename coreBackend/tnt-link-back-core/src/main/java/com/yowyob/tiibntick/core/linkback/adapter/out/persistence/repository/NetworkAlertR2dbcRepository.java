package com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository;

import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.entity.NetworkAlertEntity;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface NetworkAlertR2dbcRepository extends ReactiveCrudRepository<NetworkAlertEntity, UUID> {

    /**
     * Hard cap on {@code /nearby} results (Audit n6 S25, Chantier G). Since 007-add-spatial-gist-indexes,
     * {@link #findByTenantIdAndStatusWithinBoundingBox} is served by the GIST index on
     * {@code ST_MakePoint(longitude, latitude)::geography} rather than a sequential bbox scan —
     * this LIMIT is now a sane result-size cap, not the scalability mechanism itself.
     */
    int MAX_NEARBY_RESULTS = 100;

    Mono<NetworkAlertEntity> findByIdAndTenantId(UUID id, UUID tenantId);

    /** Alerts of a person held out by a sanction are masked (D-320): the row stays, no read returns it. */
    @Query("SELECT * FROM tnt_link.network_alerts a WHERE a.tenant_id = :tenantId AND a.status = :status "
            + "AND NOT EXISTS (SELECT 1 FROM tnt_link.person_standing_hold h WHERE h.user_id = a.reporter_id)")
    Flux<NetworkAlertEntity> findByTenantIdAndStatus(UUID tenantId, String status);

    @Query("SELECT * FROM tnt_link.network_alerts WHERE reporter_id = :reporterId AND status = :status "
            + "AND (expires_at IS NULL OR expires_at > now())")
    Flux<NetworkAlertEntity> findActiveByReporter(UUID reporterId, String status);

    @Query("SELECT * FROM tnt_link.network_alerts a WHERE a.tenant_id = :tenantId AND a.status = :status "
            + "AND (a.expires_at IS NULL OR a.expires_at > now()) "
            + "AND NOT EXISTS (SELECT 1 FROM tnt_link.person_standing_hold h WHERE h.user_id = a.reporter_id) "
            + "AND ST_Intersects("
            + "ST_MakePoint(longitude, latitude)::geography, "
            + "ST_MakeEnvelope(:minLng, :minLat, :maxLng, :maxLat, 4326)::geography) "
            + "LIMIT " + MAX_NEARBY_RESULTS)
    Flux<NetworkAlertEntity> findByTenantIdAndStatusWithinBoundingBox(
            UUID tenantId, String status, double minLat, double maxLat, double minLng, double maxLng);

    @Query("SELECT * FROM tnt_link.network_alerts WHERE status = :status AND expires_at IS NOT NULL AND expires_at <= :now")
    Flux<NetworkAlertEntity> findDueForExpiry(String status, java.time.Instant now);

    @Modifying
    @Query("INSERT INTO tnt_link.alert_confirmations (alert_id, actor_id, tenant_id, created_at) "
            + "VALUES (:alertId, :actorId, :tenantId, :now) ON CONFLICT DO NOTHING")
    Mono<Integer> insertConfirmation(UUID alertId, UUID actorId, UUID tenantId, java.time.Instant now);
}
