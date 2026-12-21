package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound port — identity / occupancy of a relay hub from {@code tnt-geo-core}.
 *
 * <p>{@code GofpRelayPoint.coreRelayPointId} MUST map to {@link RelayHub#id()}.</p>
 *
 * @author MANFOUO BRAUN
 */
public interface IRelayHubPort {

    Mono<RelayHub> findHub(UUID hubId, UUID tenantId);

    /**
     * D-189 — reserves one place of the hub, atomically (one conditional statement in {@code tnt-geo-core}): two
     * deposits on the last place never both succeed. Called <em>before</em> the inventory entry and the delivery
     * transition are written.
     *
     * <p>Fails with an {@link IllegalStateException} when the hub is full, not approved or not active (answered 409),
     * and when the hub is missing (message containing "not found").</p>
     */
    Mono<RelayHub> reserveSlot(UUID hubId, UUID tenantId);

    /**
     * D-189 — frees one place of the hub, atomically (never below 0; a full hub becomes active again). Used to
     * compensate a deposit whose later step failed, and after a retrieval.
     *
     * <p>Fails if the hub is missing; returns the hub unchanged when it was already empty. Callers that consider a
     * missing hub non-fatal must catch that explicitly — this port never hides the failure itself.</p>
     */
    Mono<RelayHub> releaseSlot(UUID hubId, UUID tenantId);

    /** D-185: the capacity of the hub follows the relay's declared parcel capacity (never below its parcels). */
    Mono<RelayHub> resizeHub(UUID hubId, UUID tenantId, int capacitySlots);

    /**
     * Provisions a brand-new relay hub in {@code tnt-geo-core} at the given coordinates,
     * with no agency branch (freelance/independent hub — see {@code RelayHub.branchId}).
     *
     * <p>Also creates the underlying {@code RoadNode} the hub sits on, since hub creation
     * requires an existing road-network node. Callers must persist the returned hub's
     * {@link RelayHub#id()} as {@code GofpRelayPoint.coreRelayPointId}.
     *
     * @param coordinates  the relay point's physical location; required — a hub cannot be
     *                     provisioned without a real GPS position (no fabricated coordinates)
     * @param name         relay point name, used as the road node's display name
     * @param cityCode     city code for the road node
     * @param capacitySlots parcel storage capacity to provision
     */
    Mono<RelayHub> provisionHub(UUID tenantId, GeoPoint coordinates, String name, String cityCode,
                                int capacitySlots, String operatorActorId);

    /**
     * D-225: records on the geo-core hub the Kernel organization (the owner's network) and the Kernel agency (the
     * token's {@code aid}) the relay point corresponds to.
     */
    Mono<RelayHub> assignKernelAgency(UUID hubId, UUID tenantId, UUID kernelOrganizationId, UUID kernelAgencyId);
}
