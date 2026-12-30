package com.yowyob.tiibntick.core.agency.org.adapter.out.persistence;

import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRelayHubEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface AgencyRelayHubR2dbcRepository extends ReactiveCrudRepository<AgencyRelayHubEntity, UUID> {

    Flux<AgencyRelayHubEntity> findByAgencyIdAndTenantId(UUID agencyId, UUID tenantId);

    Mono<AgencyRelayHubEntity> findByIdAndTenantId(UUID id, UUID tenantId);

    Mono<AgencyRelayHubEntity> findByCoreHubIdAndTenantId(UUID coreHubId, UUID tenantId);

    /** Lot evt-l2: the agency relay behind a core hub, whatever the tenant (relay storage thresholds). */
    Flux<AgencyRelayHubEntity> findByCoreHubId(UUID coreHubId);

    Mono<AgencyRelayHubEntity> findByOperatorUserIdAndTenantId(UUID operatorUserId, UUID tenantId);

    Mono<Boolean> existsByCode(String code);

    /**
     * Atomic occupancy change (audit 2026-12-25, REA-009): the database adds the delta and keeps the result between
     * 0 and the capacity, so two simultaneous deposits both count. Returns the number of rows touched (0 = no such hub).
     */
    @org.springframework.data.r2dbc.repository.Modifying
    @org.springframework.data.r2dbc.repository.Query(
            "UPDATE agency_org.agency_relay_hubs SET current_occupancy = LEAST(capacity_units, GREATEST(0, current_occupancy + :delta)), "
                    + "updated_at = now() WHERE id = :id AND tenant_id = :tenantId")
    Mono<Integer> adjustOccupancy(@org.springframework.data.repository.query.Param("id") UUID id,
                                  @org.springframework.data.repository.query.Param("tenantId") UUID tenantId,
                                  @org.springframework.data.repository.query.Param("delta") int delta);

    /**
     * D-379: takes one place of the hub in a single conditional statement, only when the declared capacity is not
     * reached (two simultaneous deposits on the last place: one wins). Returns 1 when the place was taken, 0 when the
     * hub is full or unknown.
     */
    @org.springframework.data.r2dbc.repository.Modifying
    @org.springframework.data.r2dbc.repository.Query(
            "UPDATE agency_org.agency_relay_hubs SET current_occupancy = COALESCE(current_occupancy, 0) + 1, "
                    + "updated_at = now() WHERE id = :id AND tenant_id = :tenantId "
                    + "AND COALESCE(current_occupancy, 0) < capacity_units")
    Mono<Integer> reserveOccupancy(@org.springframework.data.repository.query.Param("id") UUID id,
                                   @org.springframework.data.repository.query.Param("tenantId") UUID tenantId);

    /** D-379: hubs of the tenant with a free place and a position, nearest first (square of the angle distance). */
    @org.springframework.data.r2dbc.repository.Query(
            "SELECT * FROM agency_org.agency_relay_hubs WHERE tenant_id = :tenantId AND id <> :id "
                    + "AND status IN ('ACTIVE','OPEN') AND latitude IS NOT NULL AND longitude IS NOT NULL "
                    + "AND capacity_units > COALESCE(current_occupancy, 0) "
                    + "ORDER BY (latitude - :lat) * (latitude - :lat) + (longitude - :lng) * (longitude - :lng) "
                    + "LIMIT :limit")
    Flux<AgencyRelayHubEntity> findNearbyWithRoom(
            @org.springframework.data.repository.query.Param("tenantId") UUID tenantId,
            @org.springframework.data.repository.query.Param("id") UUID id,
            @org.springframework.data.repository.query.Param("lat") double lat,
            @org.springframework.data.repository.query.Param("lng") double lng,
            @org.springframework.data.repository.query.Param("limit") int limit);

    /** D-224: a Kernel agency (site) backs at most one branch or relay point. */
    Mono<Boolean> existsByKernelAgencyId(UUID kernelAgencyId);

    /** D-363: the caller's Kernel agency (token {@code aid}) is a site of this company. */
    Mono<Boolean> existsByAgencyIdAndKernelAgencyId(UUID agencyId, UUID kernelAgencyId);
}
