package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryStatusUpdateDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IAnnouncementRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort.CoreDeliveryState;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.HandoverCodeBlockedException;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.InvalidHandoverCodeException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayStepCode;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import com.yowyob.tiibntick.core.trust.application.port.in.RecordCustodyTransferUseCase;
import com.yowyob.tiibntick.core.trust.application.port.in.RecordMissionUseCase;
import com.yowyob.tiibntick.core.trust.application.port.in.RecordPaymentUseCase;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * How the status flow uses the handover codes (D-269): the courier's deposit code before anything is reserved, the exit
 * code to take a parcel out of a relay point, the wrong-code counting on the pickup and delivery codes, and the closing
 * of each counter code once its step is done.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Handover codes in the status flow")
class HandoverStepCodesFlowTest {

    @Mock private DeliveryRepository deliveries;
    @Mock private RelayDepositService relayDepositService;
    @Mock private GofpRelayPointRepository relayPoints;
    @Mock private PushNotificationPort push;
    @Mock private IDeliveryNeedRepository needs;
    @Mock private IAnnouncementRepository announcements;
    @Mock private OtpService otpService;
    @Mock private DeliveryOtpService deliveryOtpService;
    @Mock private ISettlementUseCase settlements;
    @Mock private RecordCustodyTransferUseCase custody;
    @Mock private RecordMissionUseCase missions;
    @Mock private RecordPaymentUseCase payments;
    @Mock private DeliveryQueryUseCase deliveryQuery;
    @Mock private IDeliveryLifecyclePort lifecycle;
    @Mock private TenantContextHolder tenantContextHolder;
    @Mock private RelayStepCodeService relayCodes;
    @Mock private HandoverCodeVerifier verifier;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID deliveryId = UUID.randomUUID();
    private final UUID needId = UUID.randomUUID();
    private final UUID driver = UUID.randomUUID();
    private final UUID sender = UUID.randomUUID();
    private final UUID relayProfile = UUID.randomUUID();
    private final UUID hub = UUID.randomUUID();
    private Delivery delivery;

    @BeforeEach
    void setUp() {
        delivery = new Delivery();
        delivery.setId(deliveryId);
        delivery.setDeliveryNeedId(needId);
        delivery.setPickupOtpHash("pickup-hash");
        delivery.setDeliveryOtpHash("delivery-hash");
        com.yowyob.tiibntick.core.gofreelancer.TestDeliveries.driver(delivery, driver);
        com.yowyob.tiibntick.core.gofreelancer.TestDeliveries.status(delivery, DeliveryStatus.IN_TRANSIT);

        DeliveryNeed need = new DeliveryNeed();
        need.setId(needId);
        need.setUserId(sender);
        need.setTargetRelayPointId(relayProfile);
        GofpRelayPoint rp = new GofpRelayPoint();
        rp.setId(relayProfile);
        rp.setCoreRelayPointId(hub);
        rp.setName("Point");
        rp.setStatus(RelayPointStatus.APPROVED);
        rp.setIsActive(true);

        when(tenantContextHolder.currentTenantId()).thenReturn(Mono.just(tenantId));
        when(deliveries.findById(deliveryId)).thenReturn(Mono.just(delivery));
        when(deliveries.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(deliveryOtpService.initOtpIfAbsent(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(needs.findById(needId)).thenReturn(Mono.just(need));
        when(relayPoints.findById(relayProfile)).thenReturn(Mono.just(rp));
        when(relayPoints.findById(hub)).thenReturn(Mono.empty());
        when(relayPoints.findByCoreRelayPointId(hub)).thenReturn(Mono.just(rp));
        when(relayPoints.findByCoreRelayPointId(relayProfile)).thenReturn(Mono.empty());
        state("IN_TRANSIT");
        when(lifecycle.depositAtRelayHub(eq(tenantId), eq(deliveryId), eq(driver), any(), any())).thenReturn(Mono.just(
                new CoreDeliveryState(deliveryId, "AT_RELAY_HUB", "TNT-1", driver, null, null)));
        when(lifecycle.startOrResumeTransit(tenantId, deliveryId, driver)).thenReturn(Mono.just(
                new CoreDeliveryState(deliveryId, "IN_TRANSIT", "TNT-1", driver, null, null)));
        when(lifecycle.confirmPickup(tenantId, deliveryId, driver)).thenReturn(Mono.just(
                new CoreDeliveryState(deliveryId, "PICKED_UP", "TNT-1", driver, null, null)));
        when(relayDepositService.reserveDeposit(any(), any(), any(), any(), any())).thenAnswer(inv -> Mono.just(
                new RelayDepositService.ReservedDeposit(rp, inv.getArgument(2), new RelayDeposit(), true)));
        when(relayDepositService.confirmDeposit(any())).thenAnswer(inv -> Mono.just(new RelayDeposit()));
        when(relayDepositService.cancelReservedDeposit(any())).thenReturn(Mono.empty());
        when(custody.record(any())).thenReturn(Mono.empty());
        when(missions.recordCompleted(any(), any(), any())).thenReturn(Mono.empty());
        when(missions.recordCreated(any(), any(), any(), anyInt())).thenReturn(Mono.empty());
        when(relayCodes.requireDepositCode(any(), any(), any(), any())).thenReturn(Mono.empty());
        when(relayCodes.requireExitCode(any(), any(), any())).thenReturn(Mono.empty());
        when(relayCodes.consume(any(), any())).thenReturn(Mono.empty());
        when(verifier.verify(any(), any(), any(), any(), any())).thenReturn(Mono.just(true));
    }

    private void state(String status) {
        when(lifecycle.findState(tenantId, deliveryId)).thenReturn(Mono.just(
                new CoreDeliveryState(deliveryId, status, "TNT-1", driver, null, null)));
    }

    private DeliveryStatusApplicationService service() {
        var s = new DeliveryStatusApplicationService(deliveries, relayDepositService, relayPoints, push, needs, announcements,
                otpService, deliveryOtpService, settlements, custody, missions, payments, deliveryQuery, lifecycle,
                tenantContextHolder, new SimpleMeterRegistry());
        s.initMetrics();
        s.setRelayCodes(relayCodes);
        s.setCodeVerifier(verifier);
        return s;
    }

    private static DeliveryStatusUpdateDTO dto(DeliveryStatus status, String code, UUID relay) {
        var d = new DeliveryStatusUpdateDTO();
        d.setStatus(status);
        d.setConfirmationCode(code);
        d.setRelayPointId(relay);
        return d;
    }

    // ── deposit ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("deposit: the code of the counter is asked first, for this relay point's hub, and closed once deposited")
    void depositAsksTheCounterCodeThenClosesIt() {
        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.AT_RELAY_HUB, "482913", relayProfile)))
                .expectNextCount(1).verifyComplete();

        verify(relayCodes).requireDepositCode(tenantId, deliveryId, hub, "482913");
        verify(relayDepositService).reserveDeposit(any(), any(), eq(hub), any(), eq(driver));
        verify(relayCodes).consume(deliveryId, RelayStepCode.Kind.DEPOSIT);
    }

    @Test
    @DisplayName("deposit: a wrong or missing code stops everything — nothing reserved, no core transition, nobody paid")
    void aWrongDepositCodeStopsEverything() {
        when(relayCodes.requireDepositCode(any(), any(), any(), any()))
                .thenReturn(Mono.error(new InvalidHandoverCodeException("Code de dépôt incorrect.")));

        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.AT_RELAY_HUB, "000000", relayProfile)))
                .expectError(InvalidHandoverCodeException.class).verify();

        verify(relayDepositService, never()).reserveDeposit(any(), any(), any(), any(), any());
        verify(lifecycle, never()).depositAtRelayHub(any(), any(), any(), any(), any());
        verify(lifecycle, never()).startOrResumeTransit(any(), any(), any());
        org.mockito.Mockito.verifyNoInteractions(settlements);
        verify(relayCodes, never()).consume(any(), any());
    }

    @Test
    @DisplayName("deposit: a blocked step answers 429 and writes nothing")
    void aBlockedDepositStepAnswers429() {
        when(relayCodes.requireDepositCode(any(), any(), any(), any()))
                .thenReturn(Mono.error(new HandoverCodeBlockedException(600)));

        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.AT_RELAY_HUB, "482913", relayProfile)))
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(HandoverCodeBlockedException.class);
                    assertThat(((HandoverCodeBlockedException) e).getStatusCode().value()).isEqualTo(429);
                }).verify();
        verify(relayDepositService, never()).reserveDeposit(any(), any(), any(), any(), any());
    }

    // ── exit ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("exit: taking the parcel out of a relay point asks the exit code, then closes it")
    void resumingFromARelayAsksTheExitCode() {
        state("AT_RELAY_HUB");

        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.IN_TRANSIT, "715204", null)))
                .expectNextCount(1).verifyComplete();

        verify(relayCodes).requireExitCode(tenantId, deliveryId, "715204");
        verify(relayCodes).consume(deliveryId, RelayStepCode.Kind.EXIT);
    }

    @Test
    @DisplayName("exit: without the right code the transit is not resumed")
    void aWrongExitCodeKeepsTheParcelAtTheRelay() {
        state("AT_RELAY_HUB");
        when(relayCodes.requireExitCode(any(), any(), any()))
                .thenReturn(Mono.error(new InvalidHandoverCodeException("Code de sortie incorrect.")));

        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.IN_TRANSIT, "111111", null)))
                .expectError(InvalidHandoverCodeException.class).verify();

        verify(lifecycle, never()).startOrResumeTransit(any(), any(), any());
        verify(relayCodes, never()).consume(any(), any());
    }

    @Test
    @DisplayName("starting the transit for the first time asks no exit code")
    void aFirstTransitAsksNoExitCode() {
        state("PICKED_UP");

        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.IN_TRANSIT, null, null)))
                .expectNextCount(1).verifyComplete();

        verify(relayCodes, never()).requireExitCode(any(), any(), any());
    }

    // ── pickup and delivery codes: counted and blocked ──────────────────

    @Test
    @DisplayName("pickup: the code goes through the counter-and-block verifier; a wrong one is refused and nothing is confirmed")
    void aWrongPickupCodeIsRefused() {
        state("ASSIGNED");
        when(verifier.verify(any(), any(), eq(HandoverStep.PICKUP), eq("999999"), eq("pickup-hash"))).thenReturn(Mono.just(false));

        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.PICKED_UP, "999999", null)))
                .expectError(InvalidHandoverCodeException.class).verify();

        verify(lifecycle, never()).confirmPickup(any(), any(), any());
    }

    @Test
    @DisplayName("pickup: the right code confirms the pickup")
    void theRightPickupCodeConfirms() {
        state("ASSIGNED");
        when(verifier.verify(tenantId, deliveryId, HandoverStep.PICKUP, "123456", "pickup-hash")).thenReturn(Mono.just(true));

        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.PICKED_UP, "123456", null)))
                .expectNextCount(1).verifyComplete();

        verify(lifecycle).confirmPickup(tenantId, deliveryId, driver);
    }

    @Test
    @DisplayName("pickup: a step blocked for too many wrong codes refuses even the right one, with 429")
    void aBlockedPickupIsRefusedWith429() {
        state("ASSIGNED");
        when(verifier.verify(any(), any(), eq(HandoverStep.PICKUP), any(), any()))
                .thenReturn(Mono.error(new HandoverCodeBlockedException(840)));

        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.PICKED_UP, "123456", null)))
                .expectError(HandoverCodeBlockedException.class).verify();

        verify(lifecycle, never()).confirmPickup(any(), any(), any());
    }

    @Test
    @DisplayName("direct delivery: the recipient's code is checked on its own step; wrong means the delivery is not completed")
    void aWrongDeliveryCodeIsRefused() {
        when(verifier.verify(any(), any(), eq(HandoverStep.DELIVERY), eq("000000"), eq("delivery-hash"))).thenReturn(Mono.just(false));

        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.DELIVERED, "000000", null)))
                .expectError(InvalidHandoverCodeException.class).verify();

        verify(lifecycle, never()).complete(any(), any(), any());
    }

    @Test
    @DisplayName("a missing pickup code is a plain 400, asked before any counting")
    void aMissingPickupCodeIsRefusedBeforeCounting() {
        state("ASSIGNED");

        StepVerifier.create(service().updateStatus(deliveryId, dto(DeliveryStatus.PICKED_UP, " ", null)))
                .expectError(IllegalArgumentException.class).verify();

        verify(verifier, never()).verify(any(), any(), any(), any(), any());
    }
}
