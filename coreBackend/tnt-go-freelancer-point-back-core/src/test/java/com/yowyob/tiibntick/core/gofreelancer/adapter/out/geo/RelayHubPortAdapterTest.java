package com.yowyob.tiibntick.core.gofreelancer.adapter.out.geo;

import com.yowyob.tiibntick.core.geo.application.port.in.IFindNearbyHubsUseCase;
import com.yowyob.tiibntick.core.geo.application.port.in.IManageRelayHubUseCase;
import com.yowyob.tiibntick.core.geo.application.port.in.IManageRoadNetworkUseCase;
import com.yowyob.tiibntick.core.geo.application.port.in.IReserveHubSlotUseCase;
import com.yowyob.tiibntick.core.geo.domain.exception.RelayHubStateException;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.geo.domain.model.HubStatus;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import com.yowyob.tiibntick.core.geo.domain.model.RoadNode;
import com.yowyob.tiibntick.core.geo.domain.model.RoadNodeId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers the increment/decrement occupancy asymmetry flagged in review: previously
 * {@code decrementOccupancy} silently no-opped on a missing hub while {@code incrementOccupancy}
 * raised. Both must now behave symmetrically — the GOFP business layer decides whether a
 * missing hub is fatal, not this port.
 *
 * <p>Also covers {@link RelayHubPortAdapter#provisionHub} — creates the underlying road node
 * then a branch-less (freelance) hub.
 *
 * @author MANFOUO BRAUN
 */
@ExtendWith(MockitoExtension.class)
class RelayHubPortAdapterTest {

    @Mock private IFindNearbyHubsUseCase findNearbyHubsUseCase;
    @Mock private IManageRoadNetworkUseCase manageRoadNetworkUseCase;
    @Mock private IManageRelayHubUseCase manageRelayHubUseCase;
    @Mock private IReserveHubSlotUseCase reserveHubSlotUseCase;

    private RelayHubPortAdapter adapter;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID hubId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        adapter = new RelayHubPortAdapter(findNearbyHubsUseCase, manageRoadNetworkUseCase, manageRelayHubUseCase,
                reserveHubSlotUseCase);
    }

    private RelayHub hub(int occupancy, int capacity) {
        return RelayHub.rehydrate(hubId, tenantId, UUID.randomUUID(), RoadNodeId.generate(),
                capacity, occupancy, "actor-1", HubStatus.ACTIVE, Instant.now(), Instant.now());
    }

    private com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException unknown() {
        return new com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException("RelayHub", hubId.toString());
    }

    @Test
    void d424_reserveAndRelease_findAHubProvisionedUnderAnotherTenant() {
        UUID owner = UUID.randomUUID();
        RelayHub inOwner = RelayHub.rehydrate(hubId, owner, UUID.randomUUID(), RoadNodeId.generate(),
                300, 1, "actor-1", HubStatus.ACTIVE, Instant.now(), Instant.now());
        when(reserveHubSlotUseCase.reserveSlot(hubId, tenantId)).thenReturn(Mono.error(unknown()));
        when(reserveHubSlotUseCase.releaseSlot(hubId, tenantId)).thenReturn(Mono.error(unknown()));
        when(findNearbyHubsUseCase.findHub(hubId, null)).thenReturn(Mono.just(inOwner));
        when(reserveHubSlotUseCase.reserveSlot(hubId, owner)).thenReturn(Mono.just(inOwner));
        when(reserveHubSlotUseCase.releaseSlot(hubId, owner)).thenReturn(Mono.just(inOwner));

        StepVerifier.create(adapter.reserveSlot(hubId, tenantId)).expectNext(inOwner).verifyComplete();
        StepVerifier.create(adapter.releaseSlot(hubId, tenantId)).expectNext(inOwner).verifyComplete();
    }

    @Test
    void d424_aHubUnknownInEveryTenantStillAnswersNotFound() {
        when(reserveHubSlotUseCase.reserveSlot(hubId, tenantId)).thenReturn(Mono.error(unknown()));
        when(findNearbyHubsUseCase.findHub(hubId, null)).thenReturn(Mono.error(unknown()));

        StepVerifier.create(adapter.reserveSlot(hubId, tenantId))
                .expectErrorMatches(e -> e instanceof IllegalStateException && e.getMessage().contains("not found"))
                .verify();
    }

    @Test
    void reserveSlot_hubMissing_errors() {
        when(reserveHubSlotUseCase.reserveSlot(hubId, tenantId)).thenReturn(Mono.empty());

        StepVerifier.create(adapter.reserveSlot(hubId, tenantId))
                .expectErrorMatches(e -> e instanceof IllegalStateException && e.getMessage().contains("not found"))
                .verify();
    }

    @Test
    void releaseSlot_hubMissing_errorsSymmetricallyWithReserve() {
        when(reserveHubSlotUseCase.releaseSlot(hubId, tenantId)).thenReturn(Mono.empty());

        StepVerifier.create(adapter.releaseSlot(hubId, tenantId))
                .expectError(IllegalStateException.class)
                .verify();
    }

    @Test
    void reserveSlot_delegatesToTheAtomicGeoUseCase_neverReadsThenWrites() {
        when(reserveHubSlotUseCase.reserveSlot(hubId, tenantId)).thenReturn(Mono.just(hub(1, 2)));

        StepVerifier.create(adapter.reserveSlot(hubId, tenantId)).expectNextCount(1).verifyComplete();

        verify(findNearbyHubsUseCase, org.mockito.Mockito.never()).updateHubOccupancy(any(), any(), any(Integer.class));
        verify(findNearbyHubsUseCase, org.mockito.Mockito.never()).findHub(any(), any());
    }

    @Test
    void reserveSlot_fullHub_refusalPropagatesAsIllegalState() {
        when(reserveHubSlotUseCase.reserveSlot(hubId, tenantId))
                .thenReturn(Mono.error(new RelayHubStateException("RelayHub has no available slots")));

        StepVerifier.create(adapter.reserveSlot(hubId, tenantId))
                .expectError(IllegalStateException.class)
                .verify();
    }

    @Test
    void provisionHub_createsRoadNodeThenBranchlessHub() {
        GeoPoint point = GeoPoint.of(3.848, 11.502);
        RoadNode node = RoadNode.create(tenantId, com.yowyob.tiibntick.core.geo.domain.model.NodeType.RELAY_HUB,
                point, "Relay Point A", "YAO", 10);
        RelayHub createdHub = RelayHub.create(tenantId, null, node.id(), 10, "actor-1");

        when(manageRoadNetworkUseCase.createNode(eq(tenantId),
                eq(com.yowyob.tiibntick.core.geo.domain.model.NodeType.RELAY_HUB),
                eq(point), eq("Relay Point A"), eq("YAO"), eq(10)))
                .thenReturn(Mono.just(node));
        when(manageRelayHubUseCase.createHub(eq(tenantId), isNull(), eq(node.id().value()), eq(10), eq("actor-1")))
                .thenReturn(Mono.just(createdHub));

        StepVerifier.create(adapter.provisionHub(tenantId, point, "Relay Point A", "YAO", 10, "actor-1"))
                .expectNextMatches(h -> h.branchId() == null)
                .verifyComplete();
    }
    @Test
    void unknownHubSeenByTheRealGeoService_isTheTolerableIllegalState_notAGeoNotFound() {
        // The real geo service answers an unknown hub with GeoNotFoundException (never an empty Mono): the port must
        // turn it into the IllegalStateException("… not found …") the deposit's migration tolerance looks for.
        com.yowyob.tiibntick.core.geo.application.port.out.IRelayHubRepository hubs =
                org.mockito.Mockito.mock(com.yowyob.tiibntick.core.geo.application.port.out.IRelayHubRepository.class);
        when(hubs.reserveSlot(any(), any())).thenReturn(Mono.empty());
        when(hubs.releaseSlot(any(), any())).thenReturn(Mono.empty());
        when(hubs.findById(any(), any())).thenReturn(Mono.empty());
        var geo = new com.yowyob.tiibntick.core.geo.application.service.RelayHubService(hubs,
                org.mockito.Mockito.mock(com.yowyob.tiibntick.core.geo.application.port.out.IRoadNodeRepository.class));
        // the same geo service answers the by-id read without tenant used when the asked tenant does not know the hub (D-424)
        RelayHubPortAdapter real = new RelayHubPortAdapter(geo, manageRoadNetworkUseCase, manageRelayHubUseCase, geo);

        StepVerifier.create(real.reserveSlot(hubId, tenantId))
                .expectErrorMatches(e -> e instanceof IllegalStateException && e.getMessage().contains("not found"))
                .verify();
        StepVerifier.create(real.releaseSlot(hubId, tenantId))
                .expectErrorMatches(e -> e instanceof IllegalStateException && e.getMessage().contains("not found"))
                .verify();
    }
}
