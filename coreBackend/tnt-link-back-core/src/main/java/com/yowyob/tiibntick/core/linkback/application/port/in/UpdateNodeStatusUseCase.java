package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface UpdateNodeStatusUseCase {
    /** Only the node's owner may change its status. */
    Mono<NetworkNode> updateStatus(UUID tenantId, UUID actorId, UUID nodeId, NodeStatus status);
}
