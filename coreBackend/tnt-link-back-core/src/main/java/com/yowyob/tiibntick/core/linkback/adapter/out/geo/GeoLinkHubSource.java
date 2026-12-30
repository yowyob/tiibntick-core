package com.yowyob.tiibntick.core.linkback.adapter.out.geo;

import com.yowyob.tiibntick.core.geo.application.port.out.IRelayHubRepository;
import com.yowyob.tiibntick.core.geo.application.port.out.IRoadNodeRepository;
import com.yowyob.tiibntick.core.geo.domain.model.HubStatus;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import com.yowyob.tiibntick.core.geo.domain.model.RoadNode;
import com.yowyob.tiibntick.core.linkback.application.port.out.LinkHubSource;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Reads relay hubs from tnt-geo-core and places them on the map through their road node. */
@Component
@RequiredArgsConstructor
public class GeoLinkHubSource implements LinkHubSource {

    private final IRelayHubRepository hubRepository;
    private final IRoadNodeRepository roadNodeRepository;

    @Override
    public Flux<HubView> findActiveHubs(UUID tenantId) {
        return hubRepository.findAllActive(tenantId).concatMap(hub -> toView(tenantId, hub));
    }

    @Override
    public Mono<HubView> findHub(UUID tenantId, UUID hubId) {
        return hubRepository.findById(hubId, tenantId).flatMap(hub -> toView(tenantId, hub));
    }

    private Mono<HubView> toView(UUID tenantId, RelayHub hub) {
        return roadNodeRepository.findById(hub.nodeId(), tenantId)
                .map(node -> view(hub, node));
    }

    static HubView view(RelayHub hub, RoadNode node) {
        NodeRefType type = hub.branchId() == null ? NodeRefType.RELAY_POINT : NodeRefType.AGENCY_HUB;
        return new HubView(hub.id(), type, node.name(), node.coordinates(), statusOf(hub), hub.capacitySlots());
    }

    /** An approved hub that is open is online, a full one is busy, everything else is offline. */
    static NodeStatus statusOf(RelayHub hub) {
        if (!hub.approvalStatus().acceptsDeposits()) {
            return NodeStatus.OFFLINE;
        }
        HubStatus status = hub.status();
        return switch (status) {
            case ACTIVE -> NodeStatus.ONLINE;
            case FULL -> NodeStatus.BUSY;
            default -> NodeStatus.OFFLINE;
        };
    }
}
