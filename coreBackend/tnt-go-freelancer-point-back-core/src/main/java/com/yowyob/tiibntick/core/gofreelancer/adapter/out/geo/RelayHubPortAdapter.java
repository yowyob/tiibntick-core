package com.yowyob.tiibntick.core.gofreelancer.adapter.out.geo;

import com.yowyob.tiibntick.core.geo.application.port.in.IFindNearbyHubsUseCase;
import com.yowyob.tiibntick.core.geo.application.port.in.IManageRelayHubUseCase;
import com.yowyob.tiibntick.core.geo.application.port.in.IManageRoadNetworkUseCase;
import com.yowyob.tiibntick.core.geo.application.port.in.IReserveHubSlotUseCase;
import com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.geo.domain.model.NodeType;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayHubPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Bridges GOFP to {@code tnt-geo-core} RelayHub (source of truth for hub identity / occupancy).
 *
 * @author MANFOUO BRAUN
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RelayHubPortAdapter implements IRelayHubPort {

    private final IFindNearbyHubsUseCase findNearbyHubsUseCase;
    private final IManageRoadNetworkUseCase manageRoadNetworkUseCase;
    private final IManageRelayHubUseCase manageRelayHubUseCase;
    private final IReserveHubSlotUseCase reserveHubSlotUseCase;

    @Override
    public Mono<RelayHub> findHub(UUID hubId, UUID tenantId) {
        return findNearbyHubsUseCase.findHub(hubId, tenantId);
    }

    /** D-189 — one conditional statement in geo-core; a refusal (full, closed, not approved) is an IllegalStateException. */
    @Override
    public Mono<RelayHub> reserveSlot(UUID hubId, UUID tenantId) {
        return inOwningTenant(hubId, tenantId, t -> reserveHubSlotUseCase.reserveSlot(hubId, t))
                .onErrorMap(GeoNotFoundException.class, e -> hubNotFound(hubId, e))
                .switchIfEmpty(Mono.error(new IllegalStateException(
                        "RelayHub not found in geo-core: " + hubId)))
                .doOnNext(hub -> log.info("Geo place reserved hub={} → {}/{}", hubId,
                        hub.currentOccupancy(), hub.capacitySlots()));
    }

    /**
     * D-424 — runs {@code op} with the asked tenant and, only when geo-core does not know the hub under it, with the tenant
     * the hub really belongs to. A hub provisioned under another tenant than the one the caller assumes (the platform's)
     * is neither found nor updated by a tenant-bound statement; resizing already reads it without a tenant. A hub unknown
     * everywhere gives the original "not found", so the callers' tolerance of a missing hub is unchanged.
     */
    private Mono<RelayHub> inOwningTenant(UUID hubId, UUID asked,
                                          java.util.function.Function<UUID, Mono<RelayHub>> op) {
        return op.apply(asked).onErrorResume(GeoNotFoundException.class, notFound ->
                findNearbyHubsUseCase.findHub(hubId, null)
                        .map(RelayHub::tenantId)
                        .filter(owner -> !owner.equals(asked))
                        .flatMap(op)
                        .switchIfEmpty(Mono.error(notFound))
                        .onErrorResume(GeoNotFoundException.class, e -> Mono.error(notFound)));
    }

    /**
     * geo-core answers an unknown hub with a {@link GeoNotFoundException}; the callers of this port (the deposit's
     * "hub not provisioned yet" tolerance) recognise the {@code IllegalStateException("… not found …")} of the port.
     */
    private static IllegalStateException hubNotFound(UUID hubId, Throwable cause) {
        return new IllegalStateException("RelayHub not found in geo-core: " + hubId, cause);
    }

    /** D-189 — one conditional statement in geo-core; an empty hub stays at 0. */
    @Override
    public Mono<RelayHub> releaseSlot(UUID hubId, UUID tenantId) {
        return inOwningTenant(hubId, tenantId, t -> reserveHubSlotUseCase.releaseSlot(hubId, t))
                .onErrorMap(GeoNotFoundException.class, e -> hubNotFound(hubId, e))
                .switchIfEmpty(Mono.error(new IllegalStateException(
                        "RelayHub not found in geo-core: " + hubId)))
                .doOnNext(hub -> log.info("Geo place released hub={} → {}/{}", hubId,
                        hub.currentOccupancy(), hub.capacitySlots()));
    }

    @Override
    public Mono<RelayHub> resizeHub(UUID hubId, UUID tenantId, int capacitySlots) {
        return manageRelayHubUseCase.resizeHub(hubId, tenantId, capacitySlots);
    }

    @Override
    public Mono<RelayHub> assignKernelAgency(UUID hubId, UUID tenantId, UUID kernelOrganizationId,
                                             UUID kernelAgencyId) {
        return manageRelayHubUseCase.assignKernelAgency(hubId, tenantId, kernelOrganizationId, kernelAgencyId);
    }

    @Override
    public Mono<RelayHub> provisionHub(UUID tenantId, GeoPoint coordinates, String name, String cityCode,
                                        int capacitySlots, String operatorActorId) {
        return manageRoadNetworkUseCase
                .createNode(tenantId, NodeType.RELAY_HUB, coordinates, name, cityCode, capacitySlots)
                .doOnSuccess(node -> log.info("Provisioned RoadNode {} for relay hub '{}'", node.id(), name))
                .flatMap(node -> manageRelayHubUseCase.createHub(
                        tenantId, null, node.id().value(), capacitySlots, operatorActorId))
                .doOnSuccess(hub -> log.info("Provisioned RelayHub {} (freelance, no branch) for '{}'",
                        hub.id(), name));
    }
}
