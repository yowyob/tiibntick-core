package com.yowyob.tiibntick.core.incident.adapter.persistence.repository;
import com.yowyob.tiibntick.core.incident.adapter.persistence.entity.IncidentEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.time.Instant;
import java.util.UUID;
/**
 * Spring Data R2DBC repository for Incident entities with custom queries.
 *
 * <p>Part of the tnt-incident-core module - TiiBnTick Logistics Layer.
 *
 * @author MANFOUO Braun
 * @version 0.0.1
 * @since TiiBnTick Core 0.0.1
 */

public interface IncidentR2dbcRepository extends ReactiveCrudRepository<IncidentEntity, UUID> {
    Mono<IncidentEntity> findByReferenceCode(String referenceCode);
    Flux<IncidentEntity> findByMissionId(UUID missionId);
    Flux<IncidentEntity> findByAgencyIdAndStatus(UUID agencyId, String status);
    Flux<IncidentEntity> findByTenantIdAndStatus(UUID tenantId, String status);
    @Query("SELECT * FROM tnt_incidents WHERE agency_id = :agencyId AND reported_at BETWEEN :from AND :to")
    Flux<IncidentEntity> findByAgencyIdAndReportedAtBetween(UUID agencyId, Instant from, Instant to);
    @Query("SELECT * FROM tnt_incidents WHERE reported_by_actor_id = :reportedByActorId AND tenant_id = :tenantId AND reported_at BETWEEN :from AND :to")
    Flux<IncidentEntity> findByReportedByActorIdAndTenantIdAndReportedAtBetween(
            UUID reportedByActorId, UUID tenantId, Instant from, Instant to);
    @Query("SELECT * FROM tnt_incidents WHERE reported_by_actor_id = :reportedByActorId AND reported_at BETWEEN :from AND :to")
    Flux<IncidentEntity> findByReportedByActorIdAndReportedAtBetween(
            UUID reportedByActorId, Instant from, Instant to);
    @Query("SELECT * FROM tnt_incidents WHERE tenant_id = :tenantId AND source_platform = :platform AND status NOT IN ('CLOSED','CANCELLED')")
    Flux<IncidentEntity> findActiveByPlatform(UUID tenantId, String platform);
    @Query("SELECT * FROM tnt_incidents WHERE tenant_id = :tenantId AND status = 'ESCALATED'")
    Flux<IncidentEntity> findEscalatedByTenantId(UUID tenantId);
    @Query("SELECT COUNT(*) FROM tnt_incidents WHERE agency_id = :agencyId AND status NOT IN ('CLOSED','CANCELLED','RESOLVED')")
    Mono<Long> countActiveByAgencyId(UUID agencyId);

    /** Lot L3 (QO-14): resolutions proposed before {@code before}, all tenants (automatic confirmation job). */
    @Query("SELECT * FROM tnt_incidents WHERE status = 'PENDING_CONFIRMATION' AND resolution_proposed_at < :before"
            + " ORDER BY resolution_proposed_at LIMIT :limit")
    Flux<IncidentEntity> findConfirmationExpired(Instant before, int limit);

    /** Lot L3 (I15): incidents waiting for a hand-over, all tenants (hand-over timeout job). */
    @Query("SELECT * FROM tnt_incidents WHERE status = 'AWAITING_HANDOVER' ORDER BY updated_at LIMIT :limit")
    Flux<IncidentEntity> findAwaitingHandover(int limit);
}
