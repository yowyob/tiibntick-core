package com.yowyob.tiibntick.core.linkback.application.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkNodesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNodeRoadLinksUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.IRoadRoutePort;
import com.yowyob.tiibntick.core.linkback.domain.exception.NetworkNodeDomainException;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeLink;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import com.yowyob.tiibntick.core.linkback.domain.model.RoadLink;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;

/**
 * Real roads between nodes. Positions come through the viewer's rights (so a road to a person who does not share
 * their position cannot be asked for), the road comes from the routing service and is kept for a few minutes.
 */
@Slf4j
@Service
public class NodeRoadLinkService implements QueryNodeRoadLinksUseCase {

    static final Set<String> MODES = Set.of("PEDESTRIAN", "BICYCLE", "MOTORCYCLE", "CAR");
    static final int MAX_NEIGHBOURS = 5;
    /** Neighbours are looked for in a box this far (km) around the node. */
    static final double NEIGHBOUR_RADIUS_KM = 10.0;
    private static final int ROAD_CONCURRENCY = 3;

    private final QueryNetworkNodesUseCase nodes;
    private final IRoadRoutePort routes;
    private final Cache<String, RoadLink> roads = Caffeine.newBuilder()
            .maximumSize(2_000).expireAfterWrite(Duration.ofMinutes(10)).build();

    public NodeRoadLinkService(QueryNetworkNodesUseCase nodes, IRoadRoutePort routes) {
        this.nodes = nodes;
        this.routes = routes;
    }

    @Override
    public Mono<RoadLink> roadLink(UUID tenantId, NodeViewer viewer, UUID fromNodeId, UUID toNodeId, String mode) {
        String travel = mode == null ? "CAR" : mode.trim().toUpperCase();
        if (!MODES.contains(travel)) {
            return Mono.error(new IllegalArgumentException("Unknown travel mode: " + mode));
        }
        if (fromNodeId.equals(toNodeId)) {
            return Mono.error(new NetworkNodeDomainException("A road needs two different nodes"));
        }
        return Mono.zip(located(tenantId, viewer, fromNodeId), located(tenantId, viewer, toNodeId))
                .flatMap(pair -> road(pair.getT1(), pair.getT2(), travel));
    }

    @Override
    public Flux<NodeLink> neighbours(UUID tenantId, NodeViewer viewer, UUID nodeId, String mode, int limit) {
        int wanted = Math.min(Math.max(limit, 1), MAX_NEIGHBOURS);
        String travel = mode == null ? "CAR" : mode.trim().toUpperCase();
        if (!MODES.contains(travel)) {
            return Flux.error(new IllegalArgumentException("Unknown travel mode: " + mode));
        }
        return located(tenantId, viewer, nodeId).flatMapMany(origin -> {
            GeoPoint at = origin.getLastKnownLocation();
            double latDelta = NEIGHBOUR_RADIUS_KM / 111.0;
            double lngDelta = NEIGHBOUR_RADIUS_KM / (111.0 * Math.max(0.1, Math.cos(Math.toRadians(at.latitude()))));
            return nodes.findWithinBoundingBox(tenantId, at.latitude() - latDelta, at.longitude() - lngDelta,
                            at.latitude() + latDelta, at.longitude() + lngDelta, viewer)
                    .filter(n -> !n.getId().equals(nodeId) && n.getLastKnownLocation() != null)
                    .sort(Comparator.comparingDouble(n -> at.haversineDistanceTo(n.getLastKnownLocation())))
                    .take(wanted)
                    .flatMapSequential(n -> withRoad(origin, n, travel, at), ROAD_CONCURRENCY);
        });
    }

    private Mono<NodeLink> withRoad(NetworkNode origin, NetworkNode other, String travel, GeoPoint at) {
        double straight = at.haversineDistanceTo(other.getLastKnownLocation()) * 1000.0;
        return road(origin, other, travel)
                .map(road -> new NodeLink(other.getId(), other.getRefType(), other.getDisplayName(), straight, road))
                // The road is an extra: when the routing service cannot draw it the neighbour is still listed.
                .onErrorResume(ex -> {
                    log.debug("No road from {} to {}: {}", origin.getId(), other.getId(), ex.getMessage());
                    return Mono.just(new NodeLink(other.getId(), other.getRefType(), other.getDisplayName(), straight, null));
                });
    }

    private Mono<RoadLink> road(NetworkNode from, NetworkNode to, String travel) {
        GeoPoint a = from.getLastKnownLocation();
        GeoPoint b = to.getLastKnownLocation();
        String key = travel + "|" + round(a) + "|" + round(b);
        RoadLink kept = roads.getIfPresent(key);
        Mono<RoadLink> computed = kept != null ? Mono.just(kept) : routes.route(a, b, travel).doOnNext(r -> roads.put(key, r));
        return computed.map(r -> new RoadLink(from.getId(), to.getId(), travel, r.distanceMeters(), r.durationSeconds(), r.path()));
    }

    /** Two points that differ by a metre share a road: positions are rounded to 5 decimals (about a metre). */
    private static String round(GeoPoint p) {
        return String.format(java.util.Locale.ROOT, "%.5f,%.5f", p.latitude(), p.longitude());
    }

    private Mono<NetworkNode> located(UUID tenantId, NodeViewer viewer, UUID nodeId) {
        return nodes.findById(tenantId, nodeId, viewer)
                .switchIfEmpty(Mono.error(new NetworkNodeDomainException("Network node not found: " + nodeId)))
                .flatMap(n -> n.getLastKnownLocation() == null
                        ? Mono.error(new NetworkNodeDomainException("This node has no known position"))
                        : Mono.just(n));
    }
}
