package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.UUID;

public interface QueryNetworkNodesUseCase {

    Mono<NetworkNode> findById(UUID tenantId, UUID nodeId, NodeViewer viewer);

    /** Every read goes through the viewer's rights: a node the viewer may not see comes back empty. */

    /** The caller's own registered node, if any (looked up by the actor/org id it extends). */
    Mono<NetworkNode> findByRefId(UUID tenantId, UUID refId, NodeViewer viewer);

    /** Batch lookup — single query for {@code /by-ref/batch} (Audit n6 S27). */
    Flux<NetworkNode> findByRefIds(UUID tenantId, Collection<UUID> refIds, NodeViewer viewer);

    /** Nodes located within the given bounding box, mirroring the Link frontend's getNearby(bbox) call. */
    Flux<NetworkNode> findWithinBoundingBox(UUID tenantId, double minLat, double minLng, double maxLat, double maxLng,
                                            NodeViewer viewer);
}
