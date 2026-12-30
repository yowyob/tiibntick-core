package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Where the physical relay hubs come from (the geo catalogue); Link never owns them. */
public interface LinkHubSource {

    /** A hub as the network needs it: where, what, how open. */
    record HubView(UUID hubId, NodeRefType refType, String name, GeoPoint location, NodeStatus status,
                   Integer capacity) { }

    Flux<HubView> findActiveHubs(UUID tenantId);

    Mono<HubView> findHub(UUID tenantId, UUID hubId);
}
