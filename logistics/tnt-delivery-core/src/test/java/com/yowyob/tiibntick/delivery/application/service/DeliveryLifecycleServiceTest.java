package com.yowyob.tiibntick.delivery.application.service;

import com.yowyob.tiibntick.common.kafka.TntEventActor;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CancelDeliveryCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CompleteDeliveryCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.ConfirmPickupCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.StartTransitCommand;
import com.yowyob.tiibntick.core.delivery.application.port.out.*;
import com.yowyob.tiibntick.core.delivery.application.service.DeliveryLifecycleService;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.*;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.DeliveryPerson;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Parcel;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryUrgency;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.LogisticsClass;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.LogisticsType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@code DeliveryLifecycleService} using Mockito and StepVerifier.
 *
 * @author MANFOUO Braun
 */
@ExtendWith(MockitoExtension.class)
class DeliveryLifecycleServiceTest {

    @Mock
    DeliveryRepository deliveryRepository;
    @Mock
    DeliveryPersonRepository deliveryPersonRepository;
    @Mock
    EtaComputationPort etaComputationPort;
    @Mock
    DeliveryCostComputationPort costComputationPort;
    @Mock
    DeliveryEventPublisher eventPublisher;
    @Mock
    DeliveryProofAnchorPort deliveryProofAnchorPort;
    @Mock
    com.yowyob.tiibntick.core.route.application.port.in.IUpdateEtaUseCase updateEtaUseCase;

    @Mock
    com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryThresholdsPort thresholds;
    @Mock
    com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryAnnouncementRepository announcementRepository;

    DeliveryLifecycleService service;

    private static final UUID TENANT_ID          = UUID.randomUUID();
    private static final UUID DELIVERY_ID         = UUID.randomUUID();
    private static final UUID DELIVERY_PERSON_ID  = UUID.randomUUID();

    private Delivery deliveryCreated;
    private Delivery deliveryPickedUp;
    private Delivery deliveryInTransit;
    private DeliveryPerson deliveryPerson;

    @BeforeEach
    void setUp() {
        var executor = new com.yowyob.tiibntick.core.delivery.application.service.DeliveryTransitionExecutor(
                deliveryRepository, announcementRepository, eventPublisher,
                new com.yowyob.tiibntick.core.delivery.application.service.ReturnDeliveryService(
                        announcementRepository, thresholds));
        service = new DeliveryLifecycleService(deliveryRepository, deliveryPersonRepository, etaComputationPort,
                deliveryProofAnchorPort, updateEtaUseCase, thresholds, executor);
        deliveryCreated = Delivery.create(TENANT_ID, null, UUID.randomUUID(), newParcel(),
                addr("Mokolo"), addr("Bastos"),
                new RecipientInfo("Test User", "+237690000001", null),
                DeliveryUrgency.STANDARD, null, null);
        deliveryCreated.assignDeliveryPerson(DELIVERY_PERSON_ID, null, 5.0,
                Instant.now().plusSeconds(3600));

        deliveryPickedUp = Delivery.create(TENANT_ID, null, UUID.randomUUID(), newParcel(),
                addr("Mokolo"), addr("Bastos"),
                new RecipientInfo("Test User", "+237690000001", null),
                DeliveryUrgency.STANDARD, null, null);
        deliveryPickedUp.assignDeliveryPerson(DELIVERY_PERSON_ID, null, 5.0,
                Instant.now().plusSeconds(3600));
        deliveryPickedUp.confirmPickup();

        deliveryInTransit = Delivery.create(TENANT_ID, null, UUID.randomUUID(), newParcel(),
                addr("Mokolo"), addr("Bastos"),
                new RecipientInfo("Test User", "+237690000001", null),
                DeliveryUrgency.STANDARD, null, null);
        deliveryInTransit.assignDeliveryPerson(DELIVERY_PERSON_ID, null, 5.0,
                Instant.now().plusSeconds(3600));
        deliveryInTransit.confirmPickup();
        deliveryInTransit.startTransit(EtaEstimate.of(Instant.now().plusSeconds(1800), 5.0, 30));

        deliveryPerson = DeliveryPerson.register(TENANT_ID, UUID.randomUUID(),
                LogisticsType.MOTORBIKE, LogisticsClass.STANDARD,
                50.0, 0.0, 0, "Rouge", "REG-001");
        deliveryPerson.approve();
    }

    @Test
    @DisplayName("recordAgreedTerms stores the terms and saves, without publishing any event")
    void shouldRecordAgreedTerms() {
        when(deliveryRepository.findById(TENANT_ID, DELIVERY_ID)).thenReturn(Mono.just(deliveryCreated));
        when(deliveryRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        Instant t = Instant.now();

        var cmd = new com.yowyob.tiibntick.core.delivery.application.port.in.command.RecordAgreedTermsCommand(
                TENANT_ID, DELIVERY_ID, new java.math.BigDecimal("1500"), "XAF",
                t, t.plusSeconds(3600), t.plusSeconds(7200), t.plusSeconds(86400));

        StepVerifier.create(service.recordAgreedTerms(cmd))
                .assertNext(d -> {
                    assertThat(d.getAgreedAmount()).isEqualByComparingTo("1500");
                    assertThat(d.getPickupWindowStart()).isEqualTo(t);
                    assertThat(d.getStatus()).isEqualTo(DeliveryStatus.ASSIGNED);
                })
                .verifyComplete();
        org.mockito.Mockito.verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("confirmPickup should transition ASSIGNED to PICKED_UP (D4)")
    void shouldConfirmPickup() {
        when(deliveryRepository.findById(TENANT_ID, DELIVERY_ID)).thenReturn(Mono.just(deliveryCreated));
        when(deliveryRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any())).thenReturn(Mono.empty());
        when(deliveryPersonRepository.findByActorId(any(), any())).thenReturn(Mono.empty());

        ConfirmPickupCommand cmd = new ConfirmPickupCommand(TENANT_ID, DELIVERY_ID, DELIVERY_PERSON_ID);

        StepVerifier.create(service.confirmPickup(cmd))
                .assertNext(d -> {
                    assertThat(d.getStatus()).isEqualTo(DeliveryStatus.PICKED_UP);
                    assertThat(d.getActualPickupTime()).isNotNull();
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("confirmPickup for non-existent delivery should emit DeliveryNotFoundException")
    void shouldErrorWhenDeliveryNotFound() {
        when(deliveryRepository.findById(TENANT_ID, DELIVERY_ID)).thenReturn(Mono.empty());

        ConfirmPickupCommand cmd = new ConfirmPickupCommand(TENANT_ID, DELIVERY_ID, DELIVERY_PERSON_ID);

        StepVerifier.create(service.confirmPickup(cmd))
                .expectError(DeliveryNotFoundException.class)
                .verify();
    }

    @Test
    @DisplayName("startTransit should compute ETA and transition PICKED_UP to IN_TRANSIT")
    void shouldStartTransit() {
        EtaEstimate eta = EtaEstimate.of(Instant.now().plusSeconds(1800), 5.0, 30);
        when(deliveryRepository.findById(TENANT_ID, DELIVERY_ID)).thenReturn(Mono.just(deliveryPickedUp));
        when(deliveryRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any())).thenReturn(Mono.empty());
        when(etaComputationPort.computeInitial(any(), any(), anyDouble())).thenReturn(Mono.just(eta));
        when(deliveryPersonRepository.findByActorId(any(), any())).thenReturn(Mono.empty());
        when(updateEtaUseCase.computeInitialEta(any(), anyDouble(), anyDouble())).thenReturn(Mono.empty());

        StartTransitCommand cmd = new StartTransitCommand(TENANT_ID, DELIVERY_ID,
                DELIVERY_PERSON_ID, new GeoCoordinates(3.87, 11.516));

        StepVerifier.create(service.startTransit(cmd))
                .assertNext(d -> {
                    assertThat(d.getStatus()).isEqualTo(DeliveryStatus.IN_TRANSIT);
                    assertThat(d.getCurrentEta()).isNotNull();
                })
                .verifyComplete();

        verify(updateEtaUseCase).computeInitialEta(any(), anyDouble(), anyDouble());
    }

    @Test
    @DisplayName("startTransit should still succeed even if seeding the Kalman filter state fails")
    void shouldStartTransitWhenKalmanBootstrapFails() {
        EtaEstimate eta = EtaEstimate.of(Instant.now().plusSeconds(1800), 5.0, 30);
        when(deliveryRepository.findById(TENANT_ID, DELIVERY_ID)).thenReturn(Mono.just(deliveryPickedUp));
        when(deliveryRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any())).thenReturn(Mono.empty());
        when(etaComputationPort.computeInitial(any(), any(), anyDouble())).thenReturn(Mono.just(eta));
        when(deliveryPersonRepository.findByActorId(any(), any())).thenReturn(Mono.empty());
        when(updateEtaUseCase.computeInitialEta(any(), anyDouble(), anyDouble()))
                .thenReturn(Mono.error(new IllegalStateException("route-core unavailable")));

        StartTransitCommand cmd = new StartTransitCommand(TENANT_ID, DELIVERY_ID,
                DELIVERY_PERSON_ID, new GeoCoordinates(3.87, 11.516));

        StepVerifier.create(service.startTransit(cmd))
                .assertNext(d -> assertThat(d.getStatus()).isEqualTo(DeliveryStatus.IN_TRANSIT))
                .verifyComplete();
    }

    @Test
    @DisplayName("cancelDelivery should transition ASSIGNED to CANCELLED (D3)")
    void shouldCancelDelivery() {
        when(deliveryRepository.findById(TENANT_ID, DELIVERY_ID)).thenReturn(Mono.just(deliveryCreated));
        when(deliveryRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any())).thenReturn(Mono.empty());

        CancelDeliveryCommand cmd = new CancelDeliveryCommand(TENANT_ID, DELIVERY_ID,
                UUID.randomUUID(), "Client changed mind");

        StepVerifier.create(service.cancelDelivery(cmd))
                .assertNext(d -> assertThat(d.getStatus()).isEqualTo(DeliveryStatus.CANCELLED))
                .verifyComplete();
    }

    @Test
    @DisplayName("audit F4: the actor of a cancellation is who asked — courier, sender, else support")
    void cancellationActorIsWhoAsked() {
        var courier = com.yowyob.tiibntick.core.delivery.application.service.DeliveryLifecycleService
                .cancellationActor(deliveryInTransit, DELIVERY_PERSON_ID);
        assertThat(courier.type()).isEqualTo(TntEventActor.Type.COURIER);
        var sender = com.yowyob.tiibntick.core.delivery.application.service.DeliveryLifecycleService
                .cancellationActor(deliveryInTransit, deliveryInTransit.getSenderId());
        assertThat(sender.type()).isEqualTo(TntEventActor.Type.SENDER);
        var staff = com.yowyob.tiibntick.core.delivery.application.service.DeliveryLifecycleService
                .cancellationActor(deliveryInTransit, UUID.randomUUID());
        assertThat(staff.type()).isEqualTo(TntEventActor.Type.SUPPORT);
    }

    @Test
    @DisplayName("a platform administrator cancels a delivery whatever its tenant")
    void platformAdminCancelsAnyTenantDelivery() {
        when(deliveryRepository.findByIdNoTenant(DELIVERY_ID)).thenReturn(Mono.just(deliveryCreated));
        when(deliveryRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any())).thenReturn(Mono.empty());

        StepVerifier.create(service.cancelDeliveryAsPlatformAdmin(DELIVERY_ID, UUID.randomUUID(), "Test leftover"))
                .assertNext(d -> assertThat(d.getStatus()).isEqualTo(DeliveryStatus.CANCELLED))
                .verifyComplete();
        verify(deliveryRepository, never()).findById(any(), any());
    }

    @Test
    @DisplayName("the administrator's cancel is written to the immutable journal, with the previous state")
    void platformAdminCancelIsJournaled() {
        var journal = org.mockito.Mockito.mock(com.yowyob.tiibntick.common.audit.IAdminActionRecorder.class);
        when(journal.record(any())).thenReturn(Mono.empty());
        service.setAdminJournal(journal);
        when(deliveryRepository.findByIdNoTenant(DELIVERY_ID)).thenReturn(Mono.just(deliveryCreated));
        when(deliveryRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any())).thenReturn(Mono.empty());
        UUID admin = UUID.randomUUID();

        StepVerifier.create(service.cancelDeliveryAsPlatformAdmin(DELIVERY_ID, admin, "Test leftover"))
                .expectNextCount(1).verifyComplete();

        var captor = org.mockito.ArgumentCaptor.forClass(
                com.yowyob.tiibntick.common.audit.IAdminActionRecorder.AdminAction.class);
        verify(journal).record(captor.capture());
        assertThat(captor.getValue().action()).isEqualTo("DELIVERY_CANCEL");
        assertThat(captor.getValue().actorUserId()).isEqualTo(admin);
        assertThat(captor.getValue().objectId()).isEqualTo(DELIVERY_ID.toString());
        assertThat(captor.getValue().reason()).isEqualTo("Test leftover");
        assertThat(captor.getValue().details()).containsKey("previousStatus");
    }

    @Test
    @DisplayName("an unknown delivery answers not found for the platform administrator")
    void platformAdminCancelUnknownDelivery() {
        when(deliveryRepository.findByIdNoTenant(DELIVERY_ID)).thenReturn(Mono.empty());
        StepVerifier.create(service.cancelDeliveryAsPlatformAdmin(DELIVERY_ID, UUID.randomUUID(), "x"))
                .expectError(DeliveryNotFoundException.class).verify();
    }

    @Test
    @DisplayName("completeDelivery should anchor proof when photoHash and GPS are provided")
    void shouldAnchorProofWhenDataProvided() {
        when(deliveryRepository.findById(TENANT_ID, DELIVERY_ID)).thenReturn(Mono.just(deliveryInTransit));
        when(deliveryRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any())).thenReturn(Mono.empty());
        when(deliveryPersonRepository.findByActorId(any(), any())).thenReturn(Mono.empty());
        when(deliveryPersonRepository.findById(any(), any())).thenReturn(Mono.just(deliveryPerson));
        when(deliveryPersonRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(deliveryProofAnchorPort.anchor(any())).thenReturn(Mono.empty());

        CompleteDeliveryCommand cmd = new CompleteDeliveryCommand(TENANT_ID, DELIVERY_ID, DELIVERY_PERSON_ID,
                "https://media/proof.jpg", "a".repeat(64), "b".repeat(64), 3.848, 11.502);

        StepVerifier.create(service.completeDelivery(cmd))
                .assertNext(d -> assertThat(d.getStatus()).isEqualTo(DeliveryStatus.DELIVERED))
                .verifyComplete();

        verify(deliveryProofAnchorPort).anchor(argThat(payload ->
                payload.tenantId().equals(TENANT_ID)
                        && payload.photoHash().equals("a".repeat(64))
                        && payload.gpsLat() == 3.848
                        && payload.gpsLng() == 11.502));
    }

    @Test
    @DisplayName("completeDelivery should skip anchoring when photoHash is absent")
    void shouldSkipAnchoringWhenPhotoHashMissing() {
        when(deliveryRepository.findById(TENANT_ID, DELIVERY_ID)).thenReturn(Mono.just(deliveryInTransit));
        when(deliveryRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any())).thenReturn(Mono.empty());
        when(deliveryPersonRepository.findByActorId(any(), any())).thenReturn(Mono.empty());
        when(deliveryPersonRepository.findById(any(), any())).thenReturn(Mono.just(deliveryPerson));
        when(deliveryPersonRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        CompleteDeliveryCommand cmd = new CompleteDeliveryCommand(TENANT_ID, DELIVERY_ID, DELIVERY_PERSON_ID,
                "https://media/proof.jpg", null, null, null, null);

        StepVerifier.create(service.completeDelivery(cmd))
                .assertNext(d -> assertThat(d.getStatus()).isEqualTo(DeliveryStatus.DELIVERED))
                .verifyComplete();

        verifyNoInteractions(deliveryProofAnchorPort);
    }

    @Test
    @DisplayName("completeDelivery should still complete the delivery when trust anchoring fails")
    void shouldCompleteEvenWhenAnchoringFails() {
        when(deliveryRepository.findById(TENANT_ID, DELIVERY_ID)).thenReturn(Mono.just(deliveryInTransit));
        when(deliveryRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any())).thenReturn(Mono.empty());
        when(deliveryPersonRepository.findByActorId(any(), any())).thenReturn(Mono.empty());
        when(deliveryPersonRepository.findById(any(), any())).thenReturn(Mono.just(deliveryPerson));
        when(deliveryPersonRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(deliveryProofAnchorPort.anchor(any())).thenReturn(Mono.error(new RuntimeException("trust unreachable")));

        CompleteDeliveryCommand cmd = new CompleteDeliveryCommand(TENANT_ID, DELIVERY_ID, DELIVERY_PERSON_ID,
                "https://media/proof.jpg", "a".repeat(64), null, 3.848, 11.502);

        StepVerifier.create(service.completeDelivery(cmd))
                .assertNext(d -> assertThat(d.getStatus()).isEqualTo(DeliveryStatus.DELIVERED))
                .verifyComplete();
    }

    @Test
    @DisplayName("D-140: a deposit at a hub that is not APPROVED is refused before D7, nothing is loaded nor saved")
    void depositRefusedOutsideAnApprovedHub() {
        UUID hub = UUID.randomUUID();
        var guard = mock(com.yowyob.tiibntick.core.geo.application.port.in.ICheckHubAcceptsDepositsUseCase.class);
        when(guard.requireAcceptsDeposits(hub)).thenReturn(Mono.error(
                new com.yowyob.tiibntick.core.geo.domain.exception.RelayHubStateException("Hub is SUSPENDED")));
        service.setHubDepositGuard(guard);

        StepVerifier.create(service.depositAtRelayHub(
                        new com.yowyob.tiibntick.core.delivery.application.port.in.command.DepositAtRelayHubCommand(
                                TENANT_ID, DELIVERY_ID, DELIVERY_PERSON_ID, hub)))
                .expectError(com.yowyob.tiibntick.core.geo.domain.exception.RelayHubStateException.class)
                .verify();
        verifyNoInteractions(deliveryRepository, eventPublisher);
        assertThat(deliveryInTransit.getStatus()).isEqualTo(DeliveryStatus.IN_TRANSIT);
    }

    // ── Helpers ──────────────────────────────────────────────────────

    private static Parcel newParcel() {
        return Parcel.create(new PackageSpecification(2.0, 25, 20, 15, false, false, "Test"));
    }

    private static DeliveryAddress addr(String landmark) {
        return new DeliveryAddress(null, landmark, landmark, "Yaoundé", "CM",
                new GeoCoordinates(3.87, 11.52));
    }
}
