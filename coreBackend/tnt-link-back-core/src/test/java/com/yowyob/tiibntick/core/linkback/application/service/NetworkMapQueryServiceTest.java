package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkAlertsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkNodesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertSeverity;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertType;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Searching the network and reading map layers")
class NetworkMapQueryServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private final NetworkNodeRepository repository = mock(NetworkNodeRepository.class);
    private final QueryNetworkNodesUseCase nodes = mock(QueryNetworkNodesUseCase.class);
    private final QueryNetworkAlertsUseCase alerts = mock(QueryNetworkAlertsUseCase.class);
    private final NetworkMapQueryService service = new NetworkMapQueryService(repository, nodes, alerts);

    private static NetworkNode relay(String name) {
        return NetworkNode.project(TENANT, NodeRefType.RELAY_POINT, UUID.randomUUID(), name, GeoPoint.of(3.8, 11.5), NodeStatus.ONLINE, 5);
    }

    @Test
    @DisplayName("a text shorter than two characters searches nothing and touches nothing")
    void shortTextSearchesNothing() {
        StepVerifier.create(service.search(TENANT, NodeViewer.visitor(), " a ", Set.of(), 10)).verifyComplete();
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("characters that mean something to LIKE are taken literally")
    void likeCharactersAreEscaped() {
        assertThat(NetworkMapQueryService.likePattern("100%_off")).isEqualTo("%100\\%\\_off%");
        assertThat(NetworkMapQueryService.likePattern("a\\b")).isEqualTo("%a\\\\b%");
    }

    @Test
    @DisplayName("the search asks for the kinds given (all by default), caps the result, and drops what the viewer may not see")
    @SuppressWarnings("unchecked")
    void searchRespectsKindsLimitAndRights() {
        NetworkNode shown = relay("Relais Bastos");
        NetworkNode hiddenPerson = NetworkNode.project(TENANT, NodeRefType.DELIVERER, UUID.randomUUID(), "Bastos Express",
                GeoPoint.of(3.8, 11.5), NodeStatus.ONLINE, null);
        when(repository.searchByText(eq(TENANT), any(), any(), anyInt())).thenReturn(Flux.just(hiddenPerson, shown));

        StepVerifier.create(service.search(TENANT, NodeViewer.of(UUID.randomUUID()), "bastos", Set.of(), 500))
                .expectNext(shown).verifyComplete();

        ArgumentCaptor<Collection<String>> kinds = ArgumentCaptor.forClass(Collection.class);
        ArgumentCaptor<Integer> limit = ArgumentCaptor.forClass(Integer.class);
        verify(repository).searchByText(eq(TENANT), eq("%bastos%"), kinds.capture(), limit.capture());
        assertThat(kinds.getValue()).hasSize(NodeRefType.values().length);
        assertThat(limit.getValue()).isEqualTo(NetworkMapQueryService.MAX_SEARCH_RESULTS * 3);

        service.search(TENANT, NodeViewer.visitor(), "bastos", Set.of(NodeRefType.RELAY_POINT), 5).collectList().block();
        verify(repository).searchByText(eq(TENANT), eq("%bastos%"), eq(List.of("RELAY_POINT")), eq(15));
    }

    @Test
    @DisplayName("layers: only the layers asked for are read; beacons are the nodes whose beacon is on")
    void layersAreSelective() {
        NetworkNode plain = relay("Plain");
        NetworkNode lit = relay("Lit");
        lit.activateBeacon("hello", 1.0, Duration.ofMinutes(10));
        NetworkAlert alert = NetworkAlert.report(TENANT, UUID.randomUUID(), AlertType.POTHOLE, "d", GeoPoint.of(3.8, 11.5), AlertSeverity.LOW);
        when(nodes.findWithinBoundingBox(eq(TENANT), anyDouble(), anyDouble(), anyDouble(), anyDouble(), any())).thenReturn(Flux.just(plain, lit));
        when(alerts.findActiveWithinBox(eq(TENANT), anyDouble(), anyDouble(), anyDouble(), anyDouble())).thenReturn(Flux.just(alert));

        StepVerifier.create(service.layers(TENANT, NodeViewer.visitor(), 3, 11, 4, 12, Set.of(), Set.of()))
                .assertNext(l -> {
                    assertThat(l.nodes()).hasSize(2);
                    assertThat(l.alerts()).containsExactly(alert);
                    assertThat(l.beacons()).containsExactly(lit);
                }).verifyComplete();

        StepVerifier.create(service.layers(TENANT, NodeViewer.visitor(), 3, 11, 4, 12, Set.of("alerts"), Set.of()))
                .assertNext(l -> {
                    assertThat(l.nodes()).isEmpty();
                    assertThat(l.beacons()).isEmpty();
                    assertThat(l.alerts()).hasSize(1);
                }).verifyComplete();
        verify(nodes, org.mockito.Mockito.times(1)).findWithinBoundingBox(eq(TENANT), anyDouble(), anyDouble(), anyDouble(), anyDouble(), any());
    }

    @Test
    @DisplayName("the kinds filter keeps only those kinds of nodes")
    void kindsFilter() {
        NetworkNode relay = relay("R");
        NetworkNode agency = NetworkNode.project(TENANT, NodeRefType.AGENCY_HUB, UUID.randomUUID(), "H", GeoPoint.of(3.8, 11.5), NodeStatus.ONLINE, 5);
        when(nodes.findWithinBoundingBox(eq(TENANT), anyDouble(), anyDouble(), anyDouble(), anyDouble(), any())).thenReturn(Flux.just(relay, agency));
        StepVerifier.create(service.layers(TENANT, NodeViewer.visitor(), 3, 11, 4, 12, Set.of("nodes"), Set.of(NodeRefType.AGENCY_HUB)))
                .assertNext(l -> assertThat(l.nodes()).containsExactly(agency)).verifyComplete();
        verify(alerts, never()).findActiveWithinBox(any(), anyDouble(), anyDouble(), anyDouble(), anyDouble());
    }

    @Test
    @DisplayName("layer names are read from a comma list; unknown names are ignored")
    void parseLayers() {
        assertThat(NetworkMapQueryService.parseLayers("Nodes, alerts ,weather")).containsExactlyInAnyOrder("nodes", "alerts");
        assertThat(NetworkMapQueryService.parseLayers(null)).isEmpty();
    }
}
