package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import reactor.core.publisher.Flux;

import java.util.Set;
import java.util.UUID;

public interface SearchNetworkNodesUseCase {

    /** Nodes whose name, city, zone or description contains the text; only those the viewer may see. */
    Flux<NetworkNode> search(UUID tenantId, NodeViewer viewer, String text, Set<NodeRefType> kinds, int limit);
}
