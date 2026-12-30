package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.NodeLink;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import com.yowyob.tiibntick.core.linkback.domain.model.RoadLink;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** The network as a graph of real roads: how two nodes connect, and who is close to a node. */
public interface QueryNodeRoadLinksUseCase {

    /** The road between two nodes the viewer may see; mode is PEDESTRIAN, BICYCLE, MOTORCYCLE or CAR. */
    Mono<RoadLink> roadLink(UUID tenantId, NodeViewer viewer, UUID fromNodeId, UUID toNodeId, String mode);

    /** The nearest nodes the viewer may see, closest first, each with its road when it could be drawn. */
    Flux<NodeLink> neighbours(UUID tenantId, NodeViewer viewer, UUID nodeId, String mode, int limit);
}
