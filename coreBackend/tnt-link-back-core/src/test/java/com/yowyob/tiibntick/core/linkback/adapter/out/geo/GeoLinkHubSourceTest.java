package com.yowyob.tiibntick.core.linkback.adapter.out.geo;

import com.yowyob.tiibntick.core.geo.application.port.out.IRelayHubRepository;
import com.yowyob.tiibntick.core.geo.application.port.out.IRoadNodeRepository;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.geo.domain.model.HubApprovalStatus;
import com.yowyob.tiibntick.core.geo.domain.model.HubStatus;
import com.yowyob.tiibntick.core.geo.domain.model.NodeType;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import com.yowyob.tiibntick.core.geo.domain.model.RoadNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Relay hubs as Link nodes")
class GeoLinkHubSourceTest {

    private static final UUID TENANT = UUID.randomUUID();

    private static RelayHub hub(UUID branch, HubStatus status, HubApprovalStatus approval, RoadNode node) {
        Instant now = Instant.now();
        return RelayHub.rehydrate(UUID.randomUUID(), TENANT, branch, node.id(), 30, 5, "op", status, approval,
                now, now, null, null, null);
    }

    private static RoadNode node() {
        return RoadNode.create(TENANT, NodeType.RELAY_HUB, GeoPoint.of(3.88, 11.51), "Relais Mvog-Ada", "YAO", 30);
    }

    @Test
    @DisplayName("a hub without agency branch is a relay point, with an agency branch an agency hub")
    void hubKind() {
        RoadNode n = node();
        assertThat(GeoLinkHubSource.view(hub(null, HubStatus.ACTIVE, HubApprovalStatus.APPROVED, n), n).refType())
                .isEqualTo(NodeRefType.RELAY_POINT);
        assertThat(GeoLinkHubSource.view(hub(UUID.randomUUID(), HubStatus.ACTIVE, HubApprovalStatus.APPROVED, n), n).refType())
                .isEqualTo(NodeRefType.AGENCY_HUB);
    }

    @Test
    @DisplayName("open and approved is online, full is busy, closed or not approved is offline")
    void hubStatus() {
        RoadNode n = node();
        assertThat(GeoLinkHubSource.statusOf(hub(null, HubStatus.ACTIVE, HubApprovalStatus.APPROVED, n))).isEqualTo(NodeStatus.ONLINE);
        assertThat(GeoLinkHubSource.statusOf(hub(null, HubStatus.FULL, HubApprovalStatus.APPROVED, n))).isEqualTo(NodeStatus.BUSY);
        assertThat(GeoLinkHubSource.statusOf(hub(null, HubStatus.TEMPORARILY_CLOSED, HubApprovalStatus.APPROVED, n))).isEqualTo(NodeStatus.OFFLINE);
        assertThat(GeoLinkHubSource.statusOf(hub(null, HubStatus.ACTIVE, HubApprovalStatus.PENDING, n))).isEqualTo(NodeStatus.OFFLINE);
        assertThat(GeoLinkHubSource.statusOf(hub(null, HubStatus.ACTIVE, HubApprovalStatus.REVOKED, n))).isEqualTo(NodeStatus.OFFLINE);
    }

    @Test
    @DisplayName("hubs are placed through their road node: name and coordinates come from the catalogue")
    void hubsComeWithTheirPlace() {
        RoadNode n = node();
        IRelayHubRepository hubs = mock(IRelayHubRepository.class);
        IRoadNodeRepository nodes = mock(IRoadNodeRepository.class);
        RelayHub h = hub(null, HubStatus.ACTIVE, HubApprovalStatus.APPROVED, n);
        when(hubs.findAllActive(TENANT)).thenReturn(Flux.just(h));
        when(nodes.findById(any(), any())).thenReturn(Mono.just(n));
        StepVerifier.create(new GeoLinkHubSource(hubs, nodes).findActiveHubs(TENANT))
                .assertNext(view -> {
                    assertThat(view.name()).isEqualTo("Relais Mvog-Ada");
                    assertThat(view.location()).isEqualTo(GeoPoint.of(3.88, 11.51));
                    assertThat(view.capacity()).isEqualTo(30);
                })
                .verifyComplete();
    }
}
