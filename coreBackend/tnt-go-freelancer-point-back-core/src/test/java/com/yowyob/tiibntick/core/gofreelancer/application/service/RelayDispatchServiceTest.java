package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryNeedRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.DeliveryNeedResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.DeliveryNeedUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointShipmentRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointTeamRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointShipment;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointTeamMember;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import com.yowyob.tiibntick.core.roles.domain.model.TntRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-423 — a shipment handed directly to one of the relay point's own drivers, when available. */
@DisplayName("Dispatch a counter shipment to one of the point's own drivers")
class RelayDispatchServiceTest {

    private static final UUID POINT = UUID.randomUUID();
    private static final UUID OWNER = UUID.randomUUID();
    private static final UUID FREE_USER = UUID.randomUUID();
    private static final UUID PAUSED_USER = UUID.randomUUID();
    private static final UUID BUSY_USER = UUID.randomUUID();
    private static final UUID FREE = UUID.randomUUID();
    private static final UUID PAUSED = UUID.randomUUID();
    private static final UUID BUSY = UUID.randomUUID();
    private static final UUID STRANGER = UUID.randomUUID();

    private RelayPointAccessGuard guard;
    private GofpRelayPointTeamRepository team;
    private GofpFreelancerRepository freelancers;
    private GofpUserRepository users;
    private DeliveryRepository deliveries;
    private DeliveryNeedUseCase needs;
    private GofpRelayPointShipmentRepository links;
    private RelayDispatchService service;

    private static GofpRelayPointTeamMember driver(UUID user) {
        return GofpRelayPointTeamMember.builder().relayPointId(POINT).userId(user).roleCode("RELAY_POINT_DRIVER")
                .status(GofpRelayPointTeamMember.ACTIVE).build();
    }

    private static GofpFreelancer courier(UUID id, UUID user, String availability) {
        return GofpFreelancer.builder().id(id).coreFreelancerId(id).coreUserId(user).status(FreelancerStatus.APPROVED)
                .isActive(true).availabilityStatus(availability).rating(4.5).totalDeliveries(12).build();
    }

    @BeforeEach
    void setUp() {
        guard = mock(RelayPointAccessGuard.class);
        team = mock(GofpRelayPointTeamRepository.class);
        freelancers = mock(GofpFreelancerRepository.class);
        users = mock(GofpUserRepository.class);
        deliveries = mock(DeliveryRepository.class);
        needs = mock(DeliveryNeedUseCase.class);
        links = mock(GofpRelayPointShipmentRepository.class);
        service = new RelayDispatchService(guard, team, freelancers, users, deliveries, needs, links);

        when(guard.ownerUserId(any())).thenReturn(Mono.just(OWNER));
        when(team.findActiveByRelayPointId(any())).thenReturn(Flux.just(driver(FREE_USER), driver(PAUSED_USER), driver(BUSY_USER),
                GofpRelayPointTeamMember.builder().relayPointId(POINT).userId(UUID.randomUUID()).roleCode("RELAY_OPERATOR")
                        .status(GofpRelayPointTeamMember.ACTIVE).build()));
        when(freelancers.findByCoreUserId(FREE_USER)).thenReturn(Mono.just(courier(FREE, FREE_USER, "AVAILABLE")));
        when(freelancers.findByCoreUserId(PAUSED_USER)).thenReturn(Mono.just(courier(PAUSED, PAUSED_USER, "PAUSED")));
        when(freelancers.findByCoreUserId(BUSY_USER)).thenReturn(Mono.just(courier(BUSY, BUSY_USER, "AVAILABLE")));
        when(users.findByCoreUserId(any())).thenReturn(Mono.just(GofpUser.builder().firstName("Awa").lastName("Ndiaye").build()));
        when(deliveries.countUnfinishedByFreelancerIds(anyCollection())).thenAnswer(i ->
                Mono.just(((java.util.Collection<UUID>) i.getArgument(0)).contains(BUSY) ? 1L : 0L));
        when(links.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        DeliveryNeedResponseDTO created = new DeliveryNeedResponseDTO();
        created.setId(UUID.randomUUID());
        created.setAnnouncementId(UUID.randomUUID());
        when(needs.createDeliveryNeed(any(), any())).thenReturn(Mono.just(created));
        when(needs.dispatchFreelancer(any(), any(), any())).thenAnswer(i -> Mono.just(created));
    }

    private void callerIs(TntRole role) {
        var authority = new RelayPointAccessGuard.Authority(false, role == TntRole.RELAY_POINT_OWNER,
                Set.copyOf(role.defaultPermissions()));
        when(guard.currentWith(any(), any())).thenAnswer(i -> {
            Predicate<RelayPointAccessGuard.Authority> needed = i.getArgument(1);
            return needed.test(authority) ? Mono.just(GofpRelayPoint.builder().id(POINT).build())
                    : Mono.error(new AccessDeniedException("Your role does not allow this on this relay point"));
        });
    }

    @Test
    @DisplayName("the point's drivers are listed with their availability: free, paused, busy; other roles are not drivers")
    void listsDriversWithAvailability() {
        callerIs(TntRole.RELAY_POINT_OWNER);
        StepVerifier.create(service.drivers(null).collectList()).assertNext(l -> {
            assertThat(l).extracting(RelayDispatchService.DispatchDriver::id).containsExactly(FREE, PAUSED, BUSY);
            assertThat(l).extracting(RelayDispatchService.DispatchDriver::availability)
                    .containsExactly("AVAILABLE", "PAUSED", "BUSY");
            assertThat(l.get(0).firstName()).isEqualTo("Awa");
        }).verifyComplete();
    }

    @Test
    @DisplayName("an available driver: the shipment is created for the owner, linked to the point, the driver elected at once")
    void dispatchesAnAvailableDriver() {
        callerIs(TntRole.RELAY_POINT_OWNER);
        StepVerifier.create(service.createAndDispatch(null, new DeliveryNeedRequestDTO(), FREE)).expectNextCount(1).verifyComplete();
        verify(needs).createDeliveryNeed(any(), org.mockito.ArgumentMatchers.eq(OWNER));
        ArgumentCaptor<GofpRelayPointShipment> link = ArgumentCaptor.forClass(GofpRelayPointShipment.class);
        verify(links).save(link.capture());
        assertThat(link.getValue().getRelayPointId()).isEqualTo(POINT);
        assertThat(link.getValue().getNeedId()).isNotNull();
        verify(needs).dispatchFreelancer(any(), org.mockito.ArgumentMatchers.eq(FREE), org.mockito.ArgumentMatchers.eq(OWNER));
    }

    @Test
    @DisplayName("a paused driver, a busy one, or somebody who is not a driver of this point: refused, and nothing is created")
    void refusedBeforeAnythingIsCreated() {
        callerIs(TntRole.RELAY_POINT_OWNER);
        for (UUID[] c : new UUID[][] {{PAUSED}, {BUSY}, {STRANGER}}) {
            StepVerifier.create(service.createAndDispatch(null, new DeliveryNeedRequestDTO(), c[0]))
                    .expectErrorSatisfies(e -> assertThat(e).isInstanceOf(ResponseStatusException.class)).verify();
        }
        verify(needs, never()).createDeliveryNeed(any(), any());
        verify(links, never()).save(any());
    }

    @Test
    @DisplayName("a driver of the point cannot dispatch: creating and choosing are both required, 403")
    void aDriverCannotDispatch() {
        callerIs(TntRole.RELAY_POINT_DRIVER);
        StepVerifier.create(service.createAndDispatch(null, new DeliveryNeedRequestDTO(), FREE))
                .expectError(AccessDeniedException.class).verify();
        verify(needs, never()).createDeliveryNeed(any(), any());
    }

    @Test
    @DisplayName("an operator who may create but not choose cannot dispatch either")
    void anOperatorCannotDispatch() {
        callerIs(TntRole.RELAY_OPERATOR);
        StepVerifier.create(service.drivers(null)).expectError(AccessDeniedException.class).verify();
    }
}
