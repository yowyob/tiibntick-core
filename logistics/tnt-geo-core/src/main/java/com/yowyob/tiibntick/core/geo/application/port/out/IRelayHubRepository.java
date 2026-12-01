package com.yowyob.tiibntick.core.geo.application.port.out;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound port — persistence operations for RelayHub.
 *
 * Author: MANFOUO Braun
 */
public interface IRelayHubRepository {

    Mono<RelayHub> save(RelayHub hub);

    Mono<RelayHub> findById(UUID id, UUID tenantId);

    Flux<RelayHub> findByBranch(UUID branchId, UUID tenantId);

    Flux<RelayHub> findAllActive(UUID tenantId);

    /**
     * Spatial query: active hubs within radiusKm ordered by proximity to center.
     * Uses PostGIS ST_DWithin + ST_Distance for ordering.
     */
    Flux<RelayHub> findAvailableWithinRadius(UUID tenantId, GeoPoint center, double radiusKm);

    Mono<RelayHub> updateOccupancy(UUID id, UUID tenantId, int newOccupancy);

    /**
     * D-189 — takes one free place of the hub in a single conditional statement: only an
     * {@link com.yowyob.tiibntick.core.geo.domain.model.HubApprovalStatus#APPROVED approved},
     * {@link com.yowyob.tiibntick.core.geo.domain.model.HubStatus#ACTIVE active} hub with a free place is
     * incremented (same conditions as {@code RelayHub.isAvailable()} and {@code addParcel()}), and it turns
     * {@code FULL} when the place taken was the last one. Two concurrent calls on the last place: one wins.
     *
     * @return the hub after the reservation, or empty when nothing was updated (unknown, full or refusing deposits)
     */
    Mono<RelayHub> reserveSlot(UUID id, UUID tenantId);

    /**
     * D-189 — frees one place in a single conditional statement (never below 0); a {@code FULL} hub becomes
     * {@code ACTIVE} again once a place is free (same rule as {@code RelayHub.removeParcel()}).
     *
     * @return the hub after the release, or empty when nothing was updated (unknown or already empty)
     */
    Mono<RelayHub> releaseSlot(UUID id, UUID tenantId);
}
