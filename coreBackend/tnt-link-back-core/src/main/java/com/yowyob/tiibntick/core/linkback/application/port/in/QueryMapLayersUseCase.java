package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.MapLayers;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.UUID;

public interface QueryMapLayersUseCase {

    /**
     * The layers asked for ({@code nodes}, {@code alerts}, {@code beacons}) inside the box, in one round trip.
     * An empty set of kinds means every kind of node.
     */
    Mono<MapLayers> layers(UUID tenantId, NodeViewer viewer, double minLat, double minLng, double maxLat,
                           double maxLng, Set<String> layers, Set<NodeRefType> kinds);
}
