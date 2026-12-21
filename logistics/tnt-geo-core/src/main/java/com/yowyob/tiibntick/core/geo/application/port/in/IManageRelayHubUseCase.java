package com.yowyob.tiibntick.core.geo.application.port.in;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Inbound port — provisioning and branch-scoped lookup of relay hubs.
 *
 * <p>Complements {@link IFindNearbyHubsUseCase} (spatial search / occupancy updates)
 * with the operations needed to actually create a hub in the first place. Callers from
 * other product backends (e.g. GOFP relay points) pass {@code branchId == null} to
 * provision a freelance/independent hub with no agency branch.
 *
 * @author MANFOUO Braun
 */
public interface IManageRelayHubUseCase {

    /**
     * Creates a new relay hub on an existing road node.
     *
     * @param branchId agency branch owning the hub, or {@code null} for a
     *                 freelance/independent hub
     * @param nodeId   id of a pre-existing {@code RoadNode} (see {@link IManageRoadNetworkUseCase})
     */
    Mono<RelayHub> createHub(UUID tenantId, UUID branchId, String nodeId,
                             int capacitySlots, String operatorActorId);

    Flux<RelayHub> findHubsByBranch(UUID branchId, UUID tenantId);

    /** D-185: sets the number of parcels the hub holds at once (never below the parcels present). */
    Mono<RelayHub> resizeHub(UUID hubId, UUID tenantId, int capacitySlots);

    /**
     * D-224: creates (or, when it already exists, resizes) the geo-core mirror of an agency relay point, under the id
     * the agency product gave it, APPROVED, on a new {@code RELAY_HUB} road node at {@code position}. Idempotent.
     *
     * @param hubId   id of the agency relay point (the Core {@code tnt_hub_relais} id, also {@code coreHubId})
     * @param ownerId Core branch of the agency, or the Core agency when the hub has no branch; never null
     */
    Mono<RelayHub> registerAgencyHub(UUID hubId, UUID tenantId, UUID ownerId, GeoPoint position, String name,
                                     String cityCode, int capacitySlots, String operatorActorId);

    /**
     * D-225: records on the hub the Kernel organization (the owner's network) and the Kernel agency (the token's
     * {@code aid}) a TiiBnTick POINT relay point corresponds to. 404 when the hub is unknown.
     */
    Mono<RelayHub> assignKernelAgency(UUID hubId, UUID tenantId, UUID kernelOrganizationId, UUID kernelAgencyId);
}
