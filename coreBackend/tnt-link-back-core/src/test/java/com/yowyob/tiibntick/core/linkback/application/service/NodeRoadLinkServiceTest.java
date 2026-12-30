package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkNodesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.IRoadRoutePort;
import com.yowyob.tiibntick.core.linkback.domain.exception.NetworkNodeDomainException;
import com.yowyob.tiibntick.core.linkback.domain.exception.RoadRouteUnavailableException;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeLink;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import com.yowyob.tiibntick.core.linkback.domain.model.RoadLink;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Roads between nodes and neighbours")
class NodeRoadLinkServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final NodeViewer VIEWER = NodeViewer.of(UUID.randomUUID());

    private QueryNetworkNodesUseCase nodes;
    private final AtomicInteger routed = new AtomicInteger();
    private boolean routingDown;
    private NodeRoadLinkService service;

    private NetworkNode relay(String name, double lat, double lng) {
        return NetworkNode.project(TENANT, NodeRefType.RELAY_POINT, UUID.randomUUID(), name, GeoPoint.of(lat, lng),
                NodeStatus.ONLINE, 10);
    }

    @BeforeEach
    void setUp() {
        nodes = mock(QueryNetworkNodesUseCase.class);
        IRoadRoutePort routes = (from, to, mode) -> {
            routed.incrementAndGet();
            if (routingDown) {
                return Mono.error(new RoadRouteUnavailableException("down"));
            }
            return Mono.just(new RoadLink(null, null, mode, 1500, 240, List.of(from, to)));
        };
        service = new NodeRoadLinkService(nodes, routes);
    }

    @Test
    @DisplayName("the road between two visible nodes is drawn, tagged with the two node ids, and kept: asking twice routes once")
    void roadIsDrawnAndKept() {
        NetworkNode a = relay("A", 3.80, 11.50);
        NetworkNode b = relay("B", 3.85, 11.55);
        when(nodes.findById(TENANT, a.getId(), VIEWER)).thenReturn(Mono.just(a));
        when(nodes.findById(TENANT, b.getId(), VIEWER)).thenReturn(Mono.just(b));

        StepVerifier.create(service.roadLink(TENANT, VIEWER, a.getId(), b.getId(), "car"))
                .assertNext(road -> {
                    assertThat(road.fromNodeId()).isEqualTo(a.getId());
                    assertThat(road.toNodeId()).isEqualTo(b.getId());
                    assertThat(road.mode()).isEqualTo("CAR");
                    assertThat(road.distanceMeters()).isEqualTo(1500);
                }).verifyComplete();
        service.roadLink(TENANT, VIEWER, a.getId(), b.getId(), "CAR").block();
        assertThat(routed.get()).isEqualTo(1);
        service.roadLink(TENANT, VIEWER, a.getId(), b.getId(), "BICYCLE").block();
        assertThat(routed.get()).isEqualTo(2);
    }

    @Test
    @DisplayName("a node the viewer may not see, a node with no position, the same node twice and an unknown mode are all refused")
    void refusals() {
        NetworkNode a = relay("A", 3.80, 11.50);
        NetworkNode hidden = relay("H", 3.9, 11.6);
        NetworkNode noPosition = NetworkNode.register(TENANT, NodeRefType.FREELANCER, UUID.randomUUID(), null, null, null, null);
        when(nodes.findById(TENANT, a.getId(), VIEWER)).thenReturn(Mono.just(a));
        when(nodes.findById(TENANT, hidden.getId(), VIEWER)).thenReturn(Mono.empty());
        when(nodes.findById(TENANT, noPosition.getId(), VIEWER)).thenReturn(Mono.just(noPosition));

        StepVerifier.create(service.roadLink(TENANT, VIEWER, a.getId(), hidden.getId(), "CAR"))
                .expectErrorMatches(e -> e instanceof NetworkNodeDomainException && e.getMessage().contains("not found")).verify();
        StepVerifier.create(service.roadLink(TENANT, VIEWER, a.getId(), noPosition.getId(), "CAR"))
                .expectErrorMatches(e -> e instanceof NetworkNodeDomainException && e.getMessage().contains("no known position")).verify();
        StepVerifier.create(service.roadLink(TENANT, VIEWER, a.getId(), a.getId(), "CAR")).expectError(NetworkNodeDomainException.class).verify();
        StepVerifier.create(service.roadLink(TENANT, VIEWER, a.getId(), hidden.getId(), "TRAIN")).expectError(IllegalArgumentException.class).verify();
        assertThat(routed.get()).isZero();
    }

    @Test
    @DisplayName("neighbours come closest first, limited, each with its road; the node itself is not its own neighbour")
    void neighboursClosestFirst() {
        NetworkNode origin = relay("Origin", 3.80, 11.50);
        NetworkNode near = relay("Near", 3.801, 11.501);
        NetworkNode mid = relay("Mid", 3.82, 11.52);
        NetworkNode far = relay("Far", 3.86, 11.56);
        when(nodes.findById(TENANT, origin.getId(), VIEWER)).thenReturn(Mono.just(origin));
        when(nodes.findWithinBoundingBox(eq(TENANT), anyDouble(), anyDouble(), anyDouble(), anyDouble(), eq(VIEWER)))
                .thenReturn(Flux.just(far, origin, near, mid));

        StepVerifier.create(service.neighbours(TENANT, VIEWER, origin.getId(), "MOTORCYCLE", 2).collectList())
                .assertNext(links -> {
                    assertThat(links).extracting(NodeLink::displayName).containsExactly("Near", "Mid");
                    assertThat(links.get(0).straightLineMeters()).isLessThan(links.get(1).straightLineMeters());
                    assertThat(links.get(0).road().mode()).isEqualTo("MOTORCYCLE");
                }).verifyComplete();
    }

    @Test
    @DisplayName("when the routing service is down the neighbours are still listed, with no road (never an invented one)")
    void neighboursWithoutRoadWhenRoutingIsDown() {
        routingDown = true;
        NetworkNode origin = relay("Origin", 3.80, 11.50);
        NetworkNode near = relay("Near", 3.801, 11.501);
        when(nodes.findById(TENANT, origin.getId(), VIEWER)).thenReturn(Mono.just(origin));
        when(nodes.findWithinBoundingBox(eq(TENANT), anyDouble(), anyDouble(), anyDouble(), anyDouble(), any()))
                .thenReturn(Flux.just(near));
        StepVerifier.create(service.neighbours(TENANT, VIEWER, origin.getId(), "CAR", 3))
                .assertNext(link -> {
                    assertThat(link.road()).isNull();
                    assertThat(link.straightLineMeters()).isGreaterThan(0);
                }).verifyComplete();
    }
}
