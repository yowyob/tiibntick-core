package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AnnouncementUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.DeliveryNeedUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointShipmentRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointShipment;
import com.yowyob.tiibntick.core.roles.domain.model.TntRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * D-230: a shipment taken at the counter belongs to the owner's account; the team creates it, the owner and the
 * managers choose and pay. The caller's authority is the one of his role on the point ({@link TntRole}), the single
 * source of the permissions.
 */
@DisplayName("Counter shipments — created by the team, paid by the owner and the managers, billed to the owner")
class RelayShipmentServiceTest {

    private static final UUID OWNER = UUID.randomUUID();
    private static final UUID ANN = UUID.randomUUID();
    private static final UUID RESP = UUID.randomUUID();

    private RelayPointAccessGuard guard;
    private AnnouncementUseCase announcements;
    private DeliveryNeedUseCase needs;
    private SelectionPaymentService selection;
    private GofpRelayPointShipmentRepository links;
    private RelayShipmentService service;
    private static final UUID POINT = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        guard = mock(RelayPointAccessGuard.class);
        announcements = mock(AnnouncementUseCase.class);
        needs = mock(DeliveryNeedUseCase.class);
        selection = mock(SelectionPaymentService.class);
        links = mock(GofpRelayPointShipmentRepository.class);
        service = new RelayShipmentService(guard, announcements, needs, selection, links);
        when(links.existsAt(any(), any())).thenReturn(Mono.just(false));
        when(links.existsAt(POINT, ANN)).thenReturn(Mono.just(true));
        when(links.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(guard.ownerUserId(any())).thenReturn(Mono.just(OWNER));
    }

    /** The caller holds exactly the permissions of this role on the point. */
    private void callerIs(TntRole role) {
        var authority = new RelayPointAccessGuard.Authority(false, role == TntRole.RELAY_POINT_OWNER,
                Set.copyOf(role.defaultPermissions()));
        when(guard.currentWith(any(), any())).thenAnswer(i -> {
            Predicate<RelayPointAccessGuard.Authority> needed = i.getArgument(1);
            return needed.test(authority)
                    ? Mono.just(GofpRelayPoint.builder().id(POINT).build())
                    : Mono.error(new AccessDeniedException("Your role does not allow this on this relay point"));
        });
    }

    private static AnnouncementResponseDTO announcementOf(UUID client) {
        AnnouncementResponseDTO dto = new AnnouncementResponseDTO();
        dto.setId(ANN);
        dto.setClientId(client);
        return dto;
    }

    @Test
    @DisplayName("an operator creates the shipment for the OWNER: the client is the owner, never what the body says")
    void operatorCreatesForTheOwner() {
        callerIs(TntRole.RELAY_OPERATOR);
        when(announcements.createAnnouncementForRelayPoint(any())).thenReturn(Mono.just(announcementOf(OWNER)));
        AnnouncementRequestDTO body = new AnnouncementRequestDTO();
        body.setClientId(UUID.randomUUID());

        service.createAnnouncement(null, body).block();

        assertThat(body.getClientId()).isEqualTo(OWNER);
        verify(announcements).createAnnouncementForRelayPoint(body);
        verify(announcements, never()).createAnnouncement(any());
    }

    @Test
    @DisplayName("a driver, who holds no shipment permission, can neither create nor list")
    void driverIsRefused() {
        callerIs(TntRole.RELAY_POINT_DRIVER);
        assertThatThrownBy(() -> service.createAnnouncement(null, new AnnouncementRequestDTO()).block())
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.createDeliveryNeed(null, null).block()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.list(null).collectList().block()).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(announcements, needs, selection);
    }

    @Test
    @DisplayName("an operator cannot read the applications nor choose and pay a courier")
    void operatorCannotSelect() {
        callerIs(TntRole.RELAY_OPERATOR);
        assertThatThrownBy(() -> service.responses(null, ANN).collectList().block()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.challenge(null, ANN, RESP, null).block()).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(selection);
        verify(announcements, never()).getSubscriptionsForAnnouncement(any());
    }

    @Test
    @DisplayName("a manager starts the payment AS the owner (the code goes to the owner), on a shipment of the point only")
    void managerPaysAsTheOwner() {
        callerIs(TntRole.RELAY_POINT_MANAGER);
        when(announcements.getAnnouncement(ANN)).thenReturn(Mono.just(announcementOf(OWNER)));
        when(selection.challenge(eq(ANN), eq(RESP), eq(OWNER), anyString())).thenReturn(Mono.empty());

        service.challenge(null, ANN, RESP, "WALLET").block();

        verify(selection).challenge(ANN, RESP, OWNER, "WALLET");
    }

    @Test
    @DisplayName("a shipment published by somebody else cannot be paid through this point")
    void foreignShipmentIsRefused() {
        callerIs(TntRole.RELAY_POINT_MANAGER);
        when(announcements.getAnnouncement(ANN)).thenReturn(Mono.just(announcementOf(UUID.randomUUID())));
        assertThatThrownBy(() -> service.challenge(null, ANN, RESP, "WALLET").block())
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.responses(null, ANN).collectList().block())
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(selection);
    }

    @Test
    @DisplayName("an unknown shipment is a 404 (not found), after the permission passed")
    void unknownShipment() {
        callerIs(TntRole.RELAY_POINT_OWNER);
        when(announcements.getAnnouncement(ANN)).thenReturn(Mono.empty());
        assertThatThrownBy(() -> service.challenge(null, ANN, RESP, null).block())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("the list holds the shipments taken at THIS point, not the owner's other announcements (D-415)")
    void listIsThePointsOnly() {
        callerIs(TntRole.RELAY_OPERATOR);
        UUID goAnnouncement = UUID.randomUUID();
        AnnouncementResponseDTO go = announcementOf(OWNER);
        go.setId(goAnnouncement);
        when(links.findByRelayPointId(POINT)).thenReturn(Flux.just(GofpRelayPointShipment.builder()
                .relayPointId(POINT).announcementId(ANN).build()));
        when(announcements.getAnnouncementsByClientId(OWNER)).thenReturn(Flux.just(announcementOf(OWNER), go));

        assertThat(service.list(null).collectList().block()).extracting(AnnouncementResponseDTO::getId).containsExactly(ANN);
    }

    @Test
    @DisplayName("a point that took no shipment lists nothing, even when its owner published announcements elsewhere")
    void emptyPointListsNothing() {
        callerIs(TntRole.RELAY_POINT_OWNER);
        when(links.findByRelayPointId(POINT)).thenReturn(Flux.empty());
        when(announcements.getAnnouncementsByClientId(OWNER)).thenReturn(Flux.just(announcementOf(OWNER)));

        assertThat(service.list(null).collectList().block()).isEmpty();
    }

    @Test
    @DisplayName("an announcement of the owner's Go account, not taken at this point, can be neither read nor paid here")
    void ownersGoAnnouncementIsRefused() {
        callerIs(TntRole.RELAY_POINT_OWNER);
        UUID goAnnouncement = UUID.randomUUID();
        AnnouncementResponseDTO go = announcementOf(OWNER);
        go.setId(goAnnouncement);
        when(announcements.getAnnouncement(goAnnouncement)).thenReturn(Mono.just(go));

        assertThatThrownBy(() -> service.responses(null, goAnnouncement).collectList().block())
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.challenge(null, goAnnouncement, RESP, "WALLET").block())
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.confirm(null, goAnnouncement, RESP,
                new com.yowyob.tiibntick.core.gofreelancer.application.port.in.dto.DeliveryPaymentDtos.SelectionConfirmRequest(
                        UUID.randomUUID(), "t", "c", null, null)).block()).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(selection);
        verify(announcements, never()).getSubscriptionsForAnnouncement(any());
    }

    @Test
    @DisplayName("a shipment created at the counter is linked to the point (quote mode)")
    void createdShipmentIsLinked() {
        callerIs(TntRole.RELAY_OPERATOR);
        when(announcements.createAnnouncementForRelayPoint(any())).thenReturn(Mono.just(announcementOf(OWNER)));

        service.createAnnouncement(null, new AnnouncementRequestDTO()).block();

        verify(links).save(org.mockito.ArgumentMatchers.argThat(l -> POINT.equals(l.getRelayPointId()) && ANN.equals(l.getAnnouncementId())));
    }
}
