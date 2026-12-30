package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.linkback.application.port.in.QueryMapLayersUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkAlertsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkNodesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.SearchNetworkNodesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.MapLayers;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeVisibility;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Searching the network and reading the map layer by layer, always through the viewer's rights. */
@Service
@RequiredArgsConstructor
public class NetworkMapQueryService implements SearchNetworkNodesUseCase, QueryMapLayersUseCase {

    static final int MAX_SEARCH_RESULTS = 50;
    static final int MIN_SEARCH_CHARS = 2;
    static final Set<String> KNOWN_LAYERS = Set.of("nodes", "alerts", "beacons");

    private final NetworkNodeRepository repository;
    private final QueryNetworkNodesUseCase nodes;
    private final QueryNetworkAlertsUseCase alerts;

    @Override
    public Flux<NetworkNode> search(UUID tenantId, NodeViewer viewer, String text, Set<NodeRefType> kinds, int limit) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.length() < MIN_SEARCH_CHARS) {
            return Flux.empty();
        }
        int wanted = Math.min(Math.max(limit, 1), MAX_SEARCH_RESULTS);
        Set<NodeRefType> wantedKinds = kinds == null || kinds.isEmpty() ? Set.of(NodeRefType.values()) : kinds;
        // Ask for more than needed: what the viewer may not see is dropped afterwards.
        return repository.searchByText(tenantId, likePattern(trimmed),
                        wantedKinds.stream().map(Enum::name).collect(Collectors.toList()), wanted * 3)
                .flatMap(node -> Mono.justOrEmpty(NodeVisibility.forViewer(node, viewer)), 4)
                .take(wanted);
    }

    /** A text becomes a "contains" pattern, with the characters that mean something to LIKE taken literally. */
    static String likePattern(String text) {
        return "%" + text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    @Override
    public Mono<MapLayers> layers(UUID tenantId, NodeViewer viewer, double minLat, double minLng, double maxLat,
                                  double maxLng, Set<String> layers, Set<NodeRefType> kinds) {
        Set<String> wanted = layers == null || layers.isEmpty() ? KNOWN_LAYERS : layers;
        boolean wantNodes = wanted.contains("nodes");
        boolean wantBeacons = wanted.contains("beacons");
        Mono<List<NetworkNode>> inBox = wantNodes || wantBeacons
                ? nodes.findWithinBoundingBox(tenantId, minLat, minLng, maxLat, maxLng, viewer).collectList()
                : Mono.just(List.of());
        Mono<List<NetworkAlert>> alertList = wanted.contains("alerts")
                ? alerts.findActiveWithinBox(tenantId, minLat, minLng, maxLat, maxLng).collectList()
                : Mono.just(List.of());
        return Mono.zip(inBox, alertList).map(pair -> {
            List<NetworkNode> all = pair.getT1();
            boolean anyKind = kinds == null || kinds.isEmpty();
            List<NetworkNode> shown = wantNodes
                    ? all.stream().filter(n -> anyKind || kinds.contains(n.getRefType())).toList() : List.of();
            List<NetworkNode> beacons = wantBeacons
                    ? all.stream().filter(NetworkNode::isBeaconCurrentlyActive).toList() : List.of();
            return new MapLayers(shown, pair.getT2(), beacons);
        });
    }

    /** The layer names a caller may ask for, parsed from a comma list; unknown names are ignored. */
    public static Set<String> parseLayers(String csv) {
        if (csv == null || csv.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(csv.split(",")).map(String::trim).map(String::toLowerCase)
                .filter(KNOWN_LAYERS::contains).collect(Collectors.toSet());
    }
}
