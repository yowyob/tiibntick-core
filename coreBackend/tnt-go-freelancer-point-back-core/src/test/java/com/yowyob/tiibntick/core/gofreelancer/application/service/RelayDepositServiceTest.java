package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryLifecycleUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CompleteDeliveryCommand;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayHubPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayDepositRepository;
import com.yowyob.tiibntick.core.inventory.application.port.in.DepositHubPackageCommand;
import com.yowyob.tiibntick.core.inventory.application.port.in.FindHubPackagesUseCase;
import com.yowyob.tiibntick.core.inventory.domain.model.HubPackageEntry;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayPointSubscriptionRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.logistics.RelayDepositStatus;
import com.yowyob.tiibntick.core.inventory.application.port.in.DepositHubPackageUseCase;
import com.yowyob.tiibntick.core.inventory.application.port.in.PickupHubPackageUseCase;
import com.yowyob.tiibntick.core.trust.application.port.in.RecordCustodyTransferUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.RelayRetrievalException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link RelayDepositService}. The deposit is the inventory hub package entry
 * (no Go-Freelancer table any more). {@link RelayDepositService#markAsRetrieved} — the
 * ordering/compensation fix for the "false failure" bug found in review: a deposit is only
 * RETRIEVED once the irreversible/system-of-record steps (inventory pickup, delivery-core
 * completion) have actually succeeded; everything after that (storage-fee payment, blockchain
 * custody anchoring, evaluation notifications) is best-effort and must never turn an
 * already-successful retrieval into an API error.
 *
 * @author MANFOUO BRAUN
 */
@ExtendWith(MockitoExtension.class)
class RelayDepositServiceTest {

    @Mock private RelayDepositRepository relayDepositRepository;
    @Mock private DeliveryRepository deliveryRepository;
    @Mock private OtpService otpService;
    @Mock private RecordCustodyTransferUseCase custodyTransferUseCase;
    @Mock private NotificationService notificationService;
    @Mock private GofpRelayPointRepository gofpRelayPointRepository;
    @Mock private GofpUserRepository gofpUserRepository;
    @Mock private ISettlementUseCase settlements;
    @Mock private IDeliveryNeedRepository deliveryNeedRepository;
    @Mock private RelayPointSubscriptionRepository relayPointSubscriptionRepository;
    @Mock private DepositHubPackageUseCase depositHubPackageUseCase;
    @Mock private PickupHubPackageUseCase pickupHubPackageUseCase;
    @Mock private FindHubPackagesUseCase findHubPackagesUseCase;
    @Mock private IRelayHubPort relayHubPort;
    @Mock private DeliveryLifecycleUseCase deliveryLifecycleUseCase;
    @Mock private com.yowyob.tiibntick.core.inventory.application.port.in.CancelHubDepositUseCase cancelHubDepositUseCase;
    @Mock private com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort lifecycle;

    private RelayDepositService service;

    private final UUID depositId = UUID.randomUUID();
    private final UUID packetId = UUID.randomUUID();
    private final UUID clientId = UUID.randomUUID();
    private final UUID hubId = UUID.randomUUID();
    private final UUID deliveryId = UUID.randomUUID();
    private final UUID freelancerId = UUID.randomUUID();
    private static final String OTP = "123456";

    @BeforeEach
    void setUp() {
        service = new RelayDepositService(
                relayDepositRepository, deliveryRepository, otpService, custodyTransferUseCase,
                notificationService, gofpRelayPointRepository, gofpUserRepository, settlements,
                deliveryNeedRepository, relayPointSubscriptionRepository, depositHubPackageUseCase,
                pickupHubPackageUseCase, findHubPackagesUseCase, relayHubPort, deliveryLifecycleUseCase,
                cancelHubDepositUseCase, lifecycle);

        // Reactor's switchIfEmpty/then/when require their argument Mono to be non-null even
        // when it's never subscribed — these lenient defaults cover every such fallback
        // lookup so each test only needs to override what it actually cares about.
        lenient().when(deliveryRepository.findByAnnouncementId(any())).thenReturn(Mono.empty());
        lenient().when(gofpRelayPointRepository.findByCoreRelayPointId(any())).thenReturn(Mono.empty());
        lenient().when(gofpRelayPointRepository.findById(any())).thenReturn(Mono.empty());
        lenient().when(gofpUserRepository.findByCoreUserId(any())).thenReturn(Mono.empty());
        lenient().when(gofpUserRepository.findById(any())).thenReturn(Mono.empty());
        lenient().when(deliveryNeedRepository.findById(any())).thenReturn(Mono.empty());
        lenient().when(relayPointSubscriptionRepository.findByRelayPointId(any())).thenReturn(Mono.empty());
        lenient().when(findHubPackagesUseCase.findEntry(depositId))
                .thenAnswer(inv -> Mono.justOrEmpty(stored.get()));
        lenient().when(custodyTransferUseCase.record(any())).thenReturn(Mono.just("0xTX"));
        lenient().when(pickupHubPackageUseCase.pickupPackage(anyString(), any())).thenAnswer(inv -> Mono.fromRunnable(
                () -> stored.set(stored.get().markPickedUp(inv.getArgument(1)))));
        lenient().when(deliveryLifecycleUseCase.completeDelivery(any(CompleteDeliveryCommand.class)))
                .thenReturn(Mono.just(mock(com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery.class)));
        lenient().when(relayHubPort.releaseSlot(any(), any()))
                .thenReturn(Mono.just(mock(com.yowyob.tiibntick.core.geo.domain.model.RelayHub.class)));
        lenient().when(lifecycle.tenantOf(deliveryId)).thenReturn(Mono.just(shipperTenant));
    }

    /** Lot C-56 — the delivery lives in the shipper's tenant, not in the system tenant. */
    private final UUID shipperTenant = UUID.randomUUID();

    private static void assertCoded(Throwable e, int status, String code) {
        assertThat(e).isInstanceOf(RelayRetrievalException.class);
        assertThat(((RelayRetrievalException) e).getStatusCode().value()).isEqualTo(status);
        assertThat(((RelayRetrievalException) e).getCode()).isEqualTo(code);
    }

    /** The inventory entry the deposit is (picked up by the stubbed pickup). */
    private final AtomicReference<HubPackageEntry> stored = new AtomicReference<>();

    private HubPackageEntry entry() {
        return HubPackageEntry.rehydrate(depositId, UUID.randomUUID(), hubId, packetId, "TRK-" + packetId, null,
                Instant.now(), null, null, null, null, false, clientId, new BigDecimal("500.00"), null, "XAF");
    }

    private Delivery gofpDelivery() {
        Delivery d = new Delivery();
        d.setId(deliveryId);
        com.yowyob.tiibntick.core.gofreelancer.TestDeliveries.driver(d, freelancerId);
        d.setDeliveryOtpHash("hash");
        return d;
    }

    private void givenValidDepositAndOtp() {
        stored.set(entry());
        when(deliveryRepository.findByDeliveryNeedId(packetId)).thenReturn(Mono.just(gofpDelivery()));
        when(otpService.verifyOtp(OTP, "hash")).thenReturn(true);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("lot L1: a deposit keyed on a parcel id (no need, no announcement with that id) is retrieved through the parcel")
    void markAsRetrieved_depositKeyedOnTheParcel_findsTheDelivery() {
        stored.set(entry());
        when(deliveryRepository.findByDeliveryNeedId(packetId)).thenReturn(Mono.empty());
        when(deliveryRepository.findByParcelId(packetId)).thenReturn(Mono.just(gofpDelivery()));
        when(otpService.verifyOtp(OTP, "hash")).thenReturn(true);

        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectNextMatches(saved -> saved.getStatus() == RelayDepositStatus.RETRIEVED)
                .verifyComplete();
        verify(findHubPackagesUseCase, org.mockito.Mockito.atLeastOnce()).findEntry(depositId);
    }

    @Test
    void markAsRetrieved_happyPath_persistsRetrievedAndCompletesDeliveryCore() {
        givenValidDepositAndOtp();

        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectNextMatches(saved -> saved.getStatus() == RelayDepositStatus.RETRIEVED
                        && saved.getRetrievedAt() != null && saved.getId().equals(depositId))
                .verifyComplete();

        verify(deliveryLifecycleUseCase).completeDelivery(any(CompleteDeliveryCommand.class));
        verify(pickupHubPackageUseCase).pickupPackage("TRK-" + packetId.toString().toUpperCase(), clientId);
    }

    @Test
    void markAsRetrieved_inventoryPickupFails_propagatesError() {
        givenValidDepositAndOtp();
        when(pickupHubPackageUseCase.pickupPackage(anyString(), any()))
                .thenReturn(Mono.error(new RuntimeException("inventory down")));

        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectErrorSatisfies(e -> assertCoded(e, 500, RelayRetrievalException.RELAY_RETRIEVAL_FAILED))
                .verify();
        // D-190: step 3 failed → the place is not released
        verify(relayHubPort, org.mockito.Mockito.never()).releaseSlot(any(), any());
    }

    @Test
    void markAsRetrieved_deliveryCoreCompletionFails_propagatesError() {
        givenValidDepositAndOtp();
        when(deliveryLifecycleUseCase.completeDelivery(any(CompleteDeliveryCommand.class)))
                .thenReturn(Mono.error(new IllegalStateException("delivery-core rejected transition")));

        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectErrorSatisfies(e -> assertCoded(e, 409, RelayRetrievalException.DELIVERY_NOT_AT_RELAY))
                .verify();
        // D-190: step 2 failed → no inventory exit, no release
        verify(pickupHubPackageUseCase, org.mockito.Mockito.never()).pickupPackage(anyString(), any());
        verify(relayHubPort, org.mockito.Mockito.never()).releaseSlot(any(), any());
    }

    @Test
    void markAsRetrieved_geoHubMissing_softFailsAndStillPersistsRetrieved() {
        givenValidDepositAndOtp();
        when(relayHubPort.releaseSlot(any(), any()))
                .thenReturn(Mono.error(new IllegalStateException("RelayHub not found in geo-core: " + hubId)));

        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectNextMatches(saved -> saved.getStatus() == RelayDepositStatus.RETRIEVED)
                .verifyComplete();
    }

    /**
     * The exact bug from the review: storage-fee collection fails (relay point owner missing)
     * AFTER the parcel is already durably marked RETRIEVED. The retrieval must still succeed
     * from the caller's point of view — a wallet/reconciliation issue is not the courier's problem.
     */
    @Test
    void markAsRetrieved_postRetrievalPaymentFails_stillReturnsRetrievedDeposit() {
        givenValidDepositAndOtp();
        GofpRelayPoint rpNoOwner = GofpRelayPoint.builder()
                .id(UUID.randomUUID()).coreRelayPointId(hubId).coreFreelancerId(null).build();
        when(gofpRelayPointRepository.findByCoreRelayPointId(hubId)).thenReturn(Mono.just(rpNoOwner));

        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectNextMatches(saved -> saved.getStatus() == RelayDepositStatus.RETRIEVED)
                .verifyComplete();

        assertThat(stored.get().isPickedUp()).isTrue();
        verify(settlements, org.mockito.Mockito.never()).record(any());
    }

    @Test
    void markAsRetrieved_blockchainAnchoringFails_stillReturnsRetrievedDeposit() {
        givenValidDepositAndOtp();
        when(custodyTransferUseCase.record(any()))
                .thenReturn(Mono.error(new RuntimeException("Hyperledger Fabric unreachable")));

        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectNextMatches(saved -> saved.getStatus() == RelayDepositStatus.RETRIEVED)
                .verifyComplete();
    }

    @Test
    void markAsRetrieved_missingOtp_rejectsBeforeAnySideEffect() {
        stored.set(entry());

        StepVerifier.create(service.markAsRetrieved(depositId, ""))
                .expectErrorSatisfies(e -> assertCoded(e, 422, RelayRetrievalException.PICKUP_CODE_INVALID))
                .verify();

        verify(pickupHubPackageUseCase, org.mockito.Mockito.never()).pickupPackage(anyString(), any());
    }

    @Test
    void markAsRetrieved_wrongOtp_rejectsBeforeAnySideEffect() {
        stored.set(entry());
        when(deliveryRepository.findByDeliveryNeedId(packetId)).thenReturn(Mono.just(gofpDelivery()));
        when(otpService.verifyOtp("000000", "hash")).thenReturn(false);

        StepVerifier.create(service.markAsRetrieved(depositId, "000000"))
                .expectErrorSatisfies(e -> assertCoded(e, 422, RelayRetrievalException.PICKUP_CODE_INVALID))
                .verify();
        verify(deliveryLifecycleUseCase, org.mockito.Mockito.never()).completeDelivery(any());
        verify(relayHubPort, org.mockito.Mockito.never()).releaseSlot(any(), any());

        verify(pickupHubPackageUseCase, org.mockito.Mockito.never()).pickupPackage(anyString(), any());
    }

    @Test
    void createRelayDeposit_depositsTheEntryWithOwnerAndFee_andReturnsItAsTheDeposit() {
        GofpRelayPoint rp = GofpRelayPoint.builder().id(UUID.randomUUID()).coreRelayPointId(hubId).build();
        when(gofpRelayPointRepository.findByCoreRelayPointId(hubId)).thenReturn(Mono.just(rp));
        when(gofpRelayPointRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(relayHubPort.reserveSlot(any(), any()))
                .thenReturn(Mono.just(mock(com.yowyob.tiibntick.core.geo.domain.model.RelayHub.class)));
        UUID driver = UUID.randomUUID();
        when(depositHubPackageUseCase.depositPackage(any())).thenAnswer(inv -> {
            DepositHubPackageCommand c = inv.getArgument(0);
            return Mono.just(HubPackageEntry.deposit(c.tenantId(), c.hubId(), c.packageId(), c.trackingCode(),
                    c.storageLocation(), c.depositedByActorId(), c.recipientPhone(), c.ownerActorId(),
                    c.storageFee(), c.feeCurrency()));
        });

        StepVerifier.create(service.createRelayDeposit(packetId, clientId, hubId, 750.0, driver))
                .assertNext(d -> {
                    assertThat(d.getPacketId()).isEqualTo(packetId);
                    assertThat(d.getClientId()).isEqualTo(clientId);
                    assertThat(d.getRelayPointId()).isEqualTo(hubId);
                    assertThat(d.getStorageFee()).isEqualTo(750.0);
                    assertThat(d.getCurrency()).isEqualTo("XAF");
                    assertThat(d.getStatus()).isEqualTo(RelayDepositStatus.DELIVERED);
                    assertThat(d.getRetrievedAt()).isNull();
                })
                .verifyComplete();

        org.mockito.ArgumentCaptor<DepositHubPackageCommand> cmd =
                org.mockito.ArgumentCaptor.forClass(DepositHubPackageCommand.class);
        verify(depositHubPackageUseCase).depositPackage(cmd.capture());
        assertThat(cmd.getValue().ownerActorId()).isEqualTo(clientId);
        assertThat(cmd.getValue().depositedByActorId()).isEqualTo(driver);
        assertThat(cmd.getValue().storageFee()).isEqualByComparingTo("750");
        assertThat(rp.getTotalDeposits()).isEqualTo(1);
    }

    @Test
    void retrievalRecordsTheStorageFeeOfTheEntry() {
        givenValidDepositAndOtp();
        UUID owner = UUID.randomUUID();
        GofpRelayPoint rp = GofpRelayPoint.builder().id(UUID.randomUUID()).coreRelayPointId(hubId)
                .coreFreelancerId(owner).build();
        when(gofpRelayPointRepository.findByCoreRelayPointId(hubId)).thenReturn(Mono.just(rp));
        when(settlements.record(any())).thenReturn(Mono.empty());
        when(notificationService.sendEvaluationRequest(any(), any(), any(), any())).thenReturn(Mono.empty());

        StepVerifier.create(service.markAsRetrieved(depositId, OTP)).expectNextCount(1).verifyComplete();

        org.mockito.ArgumentCaptor<com.yowyob.tiibntick.core.billing.wallet.application.port.in.command.RecordSettlementCommand>
                st = org.mockito.ArgumentCaptor.forClass(
                        com.yowyob.tiibntick.core.billing.wallet.application.port.in.command.RecordSettlementCommand.class);
        verify(settlements).record(st.capture());
        assertThat(st.getValue().referenceId()).isEqualTo(depositId);
        assertThat(st.getValue().amount()).isEqualByComparingTo("500");
        assertThat(st.getValue().payeeUserId()).isEqualTo(owner);
    }

    @Test
    void depositsAreReadFromTheInventoryAsViews() {
        RelayDepositRepository reader = new com.yowyob.tiibntick.core.gofreelancer.adapter.out.inventory
                .InventoryRelayDepositReader(findHubPackagesUseCase);
        HubPackageEntry picked = entry().markPickedUp(clientId);
        when(findHubPackagesUseCase.findEntriesOfHub(hubId)).thenReturn(reactor.core.publisher.Flux.just(picked));
        when(findHubPackagesUseCase.findEntriesOfOwner(clientId)).thenReturn(reactor.core.publisher.Flux.just(picked));

        StepVerifier.create(reader.findByRelayPointId(hubId))
                .assertNext(d -> {
                    assertThat(d.getId()).isEqualTo(depositId);
                    assertThat(d.getStatus()).isEqualTo(RelayDepositStatus.RETRIEVED);
                    assertThat(d.getRetrievedAt()).isNotNull();
                    assertThat(d.isNew()).isFalse();
                }).verifyComplete();
        StepVerifier.create(reader.findByClientId(clientId)).expectNextCount(1).verifyComplete();
        StepVerifier.create(reader.findByClientId(null)).verifyComplete();
    }

    // ── D-190: retrieval in the delivery's tenant, in sequence, typed refusals ──────────────────

    @Test
    @org.junit.jupiter.api.DisplayName("D-190: the delivery is closed in its own tenant (the shipper's), never the system tenant")
    void markAsRetrieved_closesTheDeliveryInItsOwnTenant() {
        givenValidDepositAndOtp();

        StepVerifier.create(service.markAsRetrieved(depositId, OTP)).expectNextCount(1).verifyComplete();

        org.mockito.ArgumentCaptor<CompleteDeliveryCommand> cmd = org.mockito.ArgumentCaptor.forClass(CompleteDeliveryCommand.class);
        verify(deliveryLifecycleUseCase).completeDelivery(cmd.capture());
        assertThat(cmd.getValue().tenantId()).isEqualTo(shipperTenant);
        assertThat(cmd.getValue().tenantId()).isNotEqualTo(TenantContextHolder.SYSTEM_TENANT);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("D-190: OTP → close in the core → inventory exit → place released, in this order")
    void markAsRetrieved_runsTheStepsInSequence() {
        givenValidDepositAndOtp();

        StepVerifier.create(service.markAsRetrieved(depositId, OTP)).expectNextCount(1).verifyComplete();

        org.mockito.InOrder order = org.mockito.Mockito.inOrder(otpService, deliveryLifecycleUseCase,
                pickupHubPackageUseCase, relayHubPort);
        order.verify(otpService).verifyOtp(OTP, "hash");
        order.verify(deliveryLifecycleUseCase).completeDelivery(any(CompleteDeliveryCommand.class));
        order.verify(pickupHubPackageUseCase).pickupPackage(anyString(), any());
        order.verify(relayHubPort).releaseSlot(hubId, TenantContextHolder.SYSTEM_TENANT);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("D-190: unknown deposit → 404 RELAY_DEPOSIT_NOT_FOUND")
    void markAsRetrieved_unknownDeposit_is404() {
        stored.set(null);
        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectErrorSatisfies(e -> assertCoded(e, 404, RelayRetrievalException.RELAY_DEPOSIT_NOT_FOUND))
                .verify();
    }

    @Test
    @org.junit.jupiter.api.DisplayName("D-190: no delivery for the parcel → 404 DELIVERY_NOT_FOUND")
    void markAsRetrieved_noDelivery_is404() {
        stored.set(entry());
        when(deliveryRepository.findByDeliveryNeedId(packetId)).thenReturn(Mono.empty());
        when(deliveryRepository.findByParcelId(packetId)).thenReturn(Mono.empty());
        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectErrorSatisfies(e -> assertCoded(e, 404, RelayRetrievalException.DELIVERY_NOT_FOUND))
                .verify();
    }

    @Test
    @org.junit.jupiter.api.DisplayName("D-190: already retrieved → 409 ALREADY_RETRIEVED, nothing changes")
    void markAsRetrieved_alreadyRetrieved_is409() {
        stored.set(entry().markPickedUp(clientId));
        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectErrorSatisfies(e -> assertCoded(e, 409, RelayRetrievalException.ALREADY_RETRIEVED))
                .verify();
        verify(deliveryLifecycleUseCase, org.mockito.Mockito.never()).completeDelivery(any());
        verify(relayHubPort, org.mockito.Mockito.never()).releaseSlot(any(), any());
    }

    @Test
    @org.junit.jupiter.api.DisplayName("D-190: delivery unknown to the core → 404 DELIVERY_NOT_FOUND, nothing released")
    void markAsRetrieved_coreDeliveryNotFound_is404() {
        givenValidDepositAndOtp();
        when(deliveryLifecycleUseCase.completeDelivery(any(CompleteDeliveryCommand.class))).thenReturn(Mono.error(
                new com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException(deliveryId)));
        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectErrorSatisfies(e -> assertCoded(e, 404, RelayRetrievalException.DELIVERY_NOT_FOUND))
                .verify();
        verify(relayHubPort, org.mockito.Mockito.never()).releaseSlot(any(), any());
    }

    // ── D-189: deposit = reserve → inventory; compensation in reverse order ─────────────────────

    private GofpRelayPoint givenRelayPoint() {
        GofpRelayPoint rp = GofpRelayPoint.builder().id(UUID.randomUUID()).coreRelayPointId(hubId).build();
        when(gofpRelayPointRepository.findByCoreRelayPointId(hubId)).thenReturn(Mono.just(rp));
        return rp;
    }

    @Test
    @org.junit.jupiter.api.DisplayName("D-189: hub full → refused, the inventory is never written")
    void reserveDeposit_hubFull_writesNothing() {
        givenRelayPoint();
        when(relayHubPort.reserveSlot(any(), any())).thenReturn(Mono.error(
                new com.yowyob.tiibntick.core.geo.domain.exception.RelayHubStateException("no available slots")));

        StepVerifier.create(service.reserveDeposit(packetId, clientId, hubId, 0.0, UUID.randomUUID()))
                .expectError(IllegalStateException.class).verify();
        verify(depositHubPackageUseCase, org.mockito.Mockito.never()).depositPackage(any());
    }

    @Test
    @org.junit.jupiter.api.DisplayName("D-189: the place is reserved before the inventory entry is written")
    void reserveDeposit_reservesBeforeTheInventory() {
        givenRelayPoint();
        when(relayHubPort.reserveSlot(any(), any()))
                .thenReturn(Mono.just(mock(com.yowyob.tiibntick.core.geo.domain.model.RelayHub.class)));
        when(depositHubPackageUseCase.depositPackage(any())).thenReturn(Mono.just(entry()));

        StepVerifier.create(service.reserveDeposit(packetId, clientId, hubId, 0.0, UUID.randomUUID()))
                .assertNext(r -> assertThat(r.placeReserved()).isTrue()).verifyComplete();
        org.mockito.InOrder order = org.mockito.Mockito.inOrder(relayHubPort, depositHubPackageUseCase);
        order.verify(relayHubPort).reserveSlot(hubId, TenantContextHolder.SYSTEM_TENANT);
        order.verify(depositHubPackageUseCase).depositPackage(any());
    }

    @Test
    @org.junit.jupiter.api.DisplayName("D-189: the inventory entry fails → the place is released, the error propagates")
    void reserveDeposit_inventoryFails_releasesThePlace() {
        givenRelayPoint();
        when(relayHubPort.reserveSlot(any(), any()))
                .thenReturn(Mono.just(mock(com.yowyob.tiibntick.core.geo.domain.model.RelayHub.class)));
        when(depositHubPackageUseCase.depositPackage(any())).thenReturn(Mono.error(new RuntimeException("db down")));

        StepVerifier.create(service.reserveDeposit(packetId, clientId, hubId, 0.0, UUID.randomUUID()))
                .expectErrorMessage("db down").verify();
        verify(relayHubPort).releaseSlot(hubId, TenantContextHolder.SYSTEM_TENANT);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("D-189: compensation cancels the inventory entry, then releases the place")
    void cancelReservedDeposit_cancelsThenReleases() {
        GofpRelayPoint rp = GofpRelayPoint.builder().id(UUID.randomUUID()).coreRelayPointId(hubId).build();
        when(cancelHubDepositUseCase.cancelDeposit(depositId)).thenReturn(Mono.empty());
        RelayDepositService.ReservedDeposit reserved = new RelayDepositService.ReservedDeposit(
                rp, hubId, RelayDepositViews.of(entry()), true);

        StepVerifier.create(service.cancelReservedDeposit(reserved)).verifyComplete();
        org.mockito.InOrder order = org.mockito.Mockito.inOrder(cancelHubDepositUseCase, relayHubPort);
        order.verify(cancelHubDepositUseCase).cancelDeposit(depositId);
        order.verify(relayHubPort).releaseSlot(hubId, TenantContextHolder.SYSTEM_TENANT);
    }
    @Test
    @org.junit.jupiter.api.DisplayName("a retrieval whose inventory exit failed after the closing is replayable: the delivery is not closed twice")
    void markAsRetrieved_replayAfterAPartialFailure_resumesAtTheInventoryExit() {
        givenValidDepositAndOtp();
        // first attempt: the core closes the delivery, then the inventory exit fails
        when(pickupHubPackageUseCase.pickupPackage(anyString(), any()))
                .thenReturn(Mono.error(new RuntimeException("inventory down")));
        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectErrorSatisfies(e -> assertCoded(e, 500, RelayRetrievalException.RELAY_RETRIEVAL_FAILED))
                .verify();
        verify(deliveryLifecycleUseCase, org.mockito.Mockito.times(1)).completeDelivery(any(CompleteDeliveryCommand.class));
        verify(relayHubPort, org.mockito.Mockito.never()).releaseSlot(any(), any());

        // second attempt: the core already holds DELIVERED → no second closing, the inventory exit and the place follow
        com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort.CoreDeliveryState delivered =
                mock(com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort.CoreDeliveryState.class);
        when(delivered.status()).thenReturn("DELIVERED");
        when(lifecycle.findState(shipperTenant, deliveryId)).thenReturn(Mono.just(delivered));
        when(pickupHubPackageUseCase.pickupPackage(anyString(), any())).thenAnswer(inv -> Mono.fromRunnable(
                () -> stored.set(stored.get().markPickedUp(inv.getArgument(1)))));

        StepVerifier.create(service.markAsRetrieved(depositId, OTP))
                .expectNextMatches(saved -> saved.getStatus() == RelayDepositStatus.RETRIEVED)
                .verifyComplete();
        verify(deliveryLifecycleUseCase, org.mockito.Mockito.times(1)).completeDelivery(any(CompleteDeliveryCommand.class));
        verify(relayHubPort).releaseSlot(hubId, TenantContextHolder.SYSTEM_TENANT);
    }
}
