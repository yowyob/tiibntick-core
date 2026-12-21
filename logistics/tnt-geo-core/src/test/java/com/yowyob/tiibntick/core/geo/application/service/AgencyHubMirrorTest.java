package com.yowyob.tiibntick.core.geo.application.service;

import com.yowyob.tiibntick.core.geo.application.port.out.IRelayHubRepository;
import com.yowyob.tiibntick.core.geo.application.port.out.IRoadNodeRepository;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.geo.domain.model.HubApprovalStatus;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import com.yowyob.tiibntick.core.geo.domain.model.RoadNode;
import com.yowyob.tiibntick.core.geo.domain.model.RoadNodeId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-224 — the geo-core mirror of an agency relay point: same id, approved, owned by a branch, idempotent. */
@DisplayName("D-224 — agency relay point mirror in geo-core")
class AgencyHubMirrorTest {

    private final IRelayHubRepository hubs = mock(IRelayHubRepository.class);
    private final IRoadNodeRepository nodes = mock(IRoadNodeRepository.class);
    private final RelayHubService service = new RelayHubService(hubs, nodes);
    private final UUID tenant = UUID.randomUUID();
    private final UUID hubId = UUID.randomUUID();
    private final UUID branch = UUID.randomUUID();
    private final GeoPoint douala = GeoPoint.of(4.0511, 9.7022);

    @Test
    @DisplayName("an unknown hub is created under the given id, APPROVED, on a new RELAY_HUB node, owned by the branch")
    void createsTheMirror() {
        when(hubs.findById(hubId, tenant)).thenReturn(Mono.empty());
        when(nodes.save(any(RoadNode.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(hubs.save(any(RelayHub.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.registerAgencyHub(hubId, tenant, branch, douala, "Hub Tongolo", "DLA", 40, "op"))
                .assertNext(hub -> {
                    assertThat(hub.id()).isEqualTo(hubId);
                    assertThat(hub.branchId()).isEqualTo(branch);
                    assertThat(hub.approvalStatus()).isEqualTo(HubApprovalStatus.APPROVED);
                    assertThat(hub.acceptsDeposits()).isTrue();
                    assertThat(hub.isAvailable()).isTrue();
                    assertThat(hub.capacitySlots()).isEqualTo(40);
                })
                .verifyComplete();
        verify(nodes).save(any(RoadNode.class));
    }

    @Test
    @DisplayName("an existing mirror with the same capacity is returned as is: nothing created, nothing saved")
    void idempotent() {
        RelayHub existing = RelayHub.createAgencyHub(hubId, tenant, branch, RoadNodeId.generate(), 40, null);
        when(hubs.findById(hubId, tenant)).thenReturn(Mono.just(existing));

        StepVerifier.create(service.registerAgencyHub(hubId, tenant, branch, douala, "Hub", "DLA", 40, null))
                .expectNext(existing).verifyComplete();
        verify(nodes, never()).save(any());
        verify(hubs, never()).save(any());
    }

    @Test
    @DisplayName("an existing mirror whose capacity changed is resized, not recreated")
    void resizesWhenCapacityChanged() {
        RelayHub existing = RelayHub.createAgencyHub(hubId, tenant, branch, RoadNodeId.generate(), 40, null);
        when(hubs.findById(hubId, tenant)).thenReturn(Mono.just(existing));
        when(hubs.save(any(RelayHub.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.registerAgencyHub(hubId, tenant, branch, douala, "Hub", "DLA", 60, null))
                .assertNext(hub -> assertThat(hub.capacitySlots()).isEqualTo(60)).verifyComplete();
        verify(nodes, never()).save(any());
    }

    @Test
    @DisplayName("an agency hub with no owner is refused: a null branchId would make it a POINT relay point")
    void ownerRequired() {
        assertThatThrownBy(() -> RelayHub.createAgencyHub(hubId, tenant, null, RoadNodeId.generate(), 10, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("D-225: a POINT hub records the Kernel organization and agency of its owner's network")
    void assignsKernelAgency() {
        UUID org = UUID.randomUUID();
        UUID agency = UUID.randomUUID();
        RelayHub independent = RelayHub.create(tenant, null, RoadNodeId.generate(), 10, null);
        when(hubs.findById(hubId, tenant)).thenReturn(Mono.just(independent));
        when(hubs.save(any(RelayHub.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.assignKernelAgency(hubId, tenant, org, agency))
                .assertNext(hub -> {
                    assertThat(hub.kernelOrganizationId()).isEqualTo(org);
                    assertThat(hub.kernelAgencyId()).isEqualTo(agency);
                    assertThat(hub.branchId()).isNull();
                })
                .verifyComplete();
    }
}
