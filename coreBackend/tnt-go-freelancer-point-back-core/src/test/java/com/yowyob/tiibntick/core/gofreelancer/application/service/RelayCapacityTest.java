package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryLifecycleUseCase;
import com.yowyob.tiibntick.core.geo.domain.model.HubStatus;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import com.yowyob.tiibntick.core.geo.domain.model.RoadNodeId;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.RelayPointPublicView;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.AddressReactiveRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AddressUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IAnnouncementRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayHubPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayDepositRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayPointSubscriptionRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.InAppNotification;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.deliveryNeed.DeliveryNeedStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.logistics.RelayDepositStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.notification.NotificationType;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import com.yowyob.tiibntick.core.inventory.application.port.in.DepositHubPackageCommand;
import com.yowyob.tiibntick.core.inventory.application.port.in.DepositHubPackageUseCase;
import com.yowyob.tiibntick.core.inventory.application.port.in.FindHubPackagesUseCase;
import com.yowyob.tiibntick.core.inventory.application.port.in.PickupHubPackageUseCase;
import com.yowyob.tiibntick.core.inventory.domain.model.HubPackageEntry;
import com.yowyob.tiibntick.core.trust.application.port.in.RecordCustodyTransferUseCase;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Lot C-59 — a relay point counts the parcels it holds: full ones leave the senders' list, a
 * collected parcel frees the place, and the deposit that fills it tells the relay owner and the
 * senders still heading there (once, to them only).
 *
 * <p>Lot C-59s — since D-185 (PR #30) the core hub carries the capacity and refuses a deposit when full: the free
 * places are read from the hub (one truth), whether or not the relay declared a {@code parcelCapacity}.
 */
class RelayCapacityTest {

    /** The hub inventory: since the gofp de-duplication a relay deposit <em>is</em> a hub package entry. */
    final List<HubPackageEntry> hubEntries = new ArrayList<>();
    final RelayDepositRepository deposits = mock(RelayDepositRepository.class);
    final IDeliveryNeedRepository needs = mock(IDeliveryNeedRepository.class);
    final GofpRelayPointRepository relays = mock(GofpRelayPointRepository.class);
    final GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
    final AddressReactiveRepository addressRows = mock(AddressReactiveRepository.class);

    final InAppNotificationsTest.FakeKernelInbox table = new InAppNotificationsTest.FakeKernelInbox();
    final UUID relayUser = UUID.randomUUID();
    final UUID waitingSender = UUID.randomUUID();
    final UUID depositedSender = UUID.randomUUID();
    final UUID cancelledSender = UUID.randomUUID();
    final UUID stranger = UUID.randomUUID();
    final GofpFreelancer owner = GofpFreelancer.builder().id(UUID.randomUUID())
            .coreFreelancerId(UUID.randomUUID()).coreUserId(relayUser).build();
    final GofpRelayPoint relay = GofpRelayPoint.builder().id(UUID.randomUUID()).coreRelayPointId(UUID.randomUUID())
            .coreFreelancerId(owner.getCoreFreelancerId()).name("Boutique Awa")
            .status(RelayPointStatus.APPROVED).isActive(true).parcelCapacity(2).build();
    final UUID needA = UUID.randomUUID();
    final UUID needB = UUID.randomUUID();
    final UUID needWaiting = UUID.randomUUID();
    final UUID needCancelled = UUID.randomUUID();

    /** The relay's core hub: sized 2 (as D-185 does from the declared capacity), approved, empty. */
    RelayHub hub;
    final IRelayHubPort geo = mock(IRelayHubPort.class);

    RelayPointDirectoryService directory;
    RelayFullAlerts alerts;
    RelayDepositService depositService;

    @BeforeEach
    void setUp() {
        lenient().when(deposits.findByRelayPointId(any())).thenAnswer(i -> Flux.fromIterable(
                hubEntries.stream().filter(e -> e.hubId().equals(i.getArgument(0)))
                        .map(RelayDepositViews::of).toList()));
        lenient().when(needs.findAllByTargetRelayPointIdIn(any())).thenReturn(Flux.just(
                DeliveryNeed.builder().id(needA).userId(depositedSender).targetRelayPointId(relay.getId())
                        .status(DeliveryNeedStatus.IN_PROGRESS).build(),
                DeliveryNeed.builder().id(needB).userId(depositedSender).targetRelayPointId(relay.getId())
                        .status(DeliveryNeedStatus.IN_PROGRESS).build(),
                DeliveryNeed.builder().id(needWaiting).userId(waitingSender).targetRelayPointId(relay.getId())
                        .status(DeliveryNeedStatus.ASSIGNED).build(),
                DeliveryNeed.builder().id(needCancelled).userId(cancelledSender).targetRelayPointId(relay.getId())
                        .status(DeliveryNeedStatus.CANCELLED).build()));
        lenient().when(needs.findById(any(UUID.class))).thenReturn(Mono.empty());
        lenient().when(freelancers.findByCoreFreelancerId(owner.getCoreFreelancerId())).thenReturn(Mono.just(owner));
        lenient().when(relays.findByCoreRelayPointId(relay.getCoreRelayPointId())).thenReturn(Mono.just(relay));
        lenient().when(relays.findById(any(UUID.class))).thenReturn(Mono.empty());
        lenient().when(relays.save(any(GofpRelayPoint.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));

        Instant t = Instant.now();
        hub = RelayHub.rehydrate(relay.getCoreRelayPointId(), TenantContextHolder.PLATFORM_TENANT, null,
                RoadNodeId.generate(), 2, 0, "op", HubStatus.ACTIVE, t, t);
        lenient().when(geo.findHub(eq(relay.getCoreRelayPointId()), any())).thenAnswer(i -> Mono.just(hub));
        // same rule as the atomic reservation of geo-core (D-185, D-189: the hub refuses when full)
        lenient().when(geo.reserveSlot(eq(relay.getCoreRelayPointId()), any())).thenAnswer(i -> Mono.defer(() -> {
            if (!hub.isAvailable() || hub.availableSlots() <= 0) {
                return Mono.error(new IllegalStateException("RelayHub " + hub.id() + " has no available slots"));
            }
            hub.addParcel();
            return Mono.just(hub);
        }));
        directory = new RelayPointDirectoryService(addressRows, needs, deposits, mock(IAnnouncementRepository.class),
                geo);
        InAppNotificationService inbox = new InAppNotificationService(table,
                InAppNotificationsTest.provider(new InAppNotificationsTest.FakeProcessed()));
        inbox.setNotifier(InAppNotificationsTest.notifierProvider(new InAppNotificationsTest.FakeNotifier(table)));
        InAppEvents events = new InAppEvents(inbox, needs, mock(IAnnouncementRepository.class), freelancers, relays,
                mock(GofpUserRepository.class), mock(AddressUseCase.class));
        alerts = new RelayFullAlerts(directory, events);

        DepositHubPackageUseCase hub = mock(DepositHubPackageUseCase.class);
        lenient().when(hub.depositPackage(any())).thenAnswer(i -> {
            DepositHubPackageCommand c = i.getArgument(0);
            HubPackageEntry e = HubPackageEntry.deposit(c.tenantId(), c.hubId(), c.packageId(), c.trackingCode(),
                    c.storageLocation(), c.depositedByActorId(), c.recipientPhone(), c.ownerActorId(),
                    c.storageFee(), c.feeCurrency());
            hubEntries.add(e);
            return Mono.just(e);
        });
        depositService = new RelayDepositService(deposits, mock(DeliveryRepository.class), mock(OtpService.class),
                mock(RecordCustodyTransferUseCase.class), mock(NotificationService.class), relays,
                mock(GofpUserRepository.class), mock(ISettlementUseCase.class), needs,
                mock(RelayPointSubscriptionRepository.class), hub, mock(PickupHubPackageUseCase.class),
                mock(FindHubPackagesUseCase.class), geo,
                mock(DeliveryLifecycleUseCase.class),
                mock(com.yowyob.tiibntick.core.inventory.application.port.in.CancelHubDepositUseCase.class),
                mock(com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort.class));
        depositService.setRelayFullAlerts(alerts);
    }

    /** The relay owner hands the parcel over: its hub entry is picked up. */
    private void collect(RelayDeposit deposit) {
        hubEntries.replaceAll(e -> e.id().equals(deposit.getId()) ? e.markPickedUp(UUID.randomUUID()) : e);
        hub.removeParcel();
    }

    private RelayDeposit deposit(UUID needId) {
        return depositService.createRelayDeposit(needId, depositedSender, relay.getCoreRelayPointId(), 0.0).block();
    }

    private List<RelayPointPublicView> sendersList() {
        return directory.publicViews(directory.available(Flux.just(relay))).collectList().block();
    }

    @Test
    @DisplayName("capacity 2, two parcels held: out of the senders' list; one collected: back with 1 free place")
    void fullRelayLeavesTheListAndComesBack() {
        assertThat(sendersList()).singleElement().satisfies(v -> {
            assertThat(v.parcelCapacity()).isEqualTo(2);
            assertThat(v.freePlaces()).isEqualTo(2L);
        });
        deposit(needA);
        assertThat(sendersList()).singleElement().satisfies(v -> assertThat(v.freePlaces()).isEqualTo(1L));
        RelayDeposit second = deposit(needB);
        assertThat(sendersList()).isEmpty();

        collect(second);
        assertThat(sendersList()).singleElement().satisfies(v -> assertThat(v.freePlaces()).isEqualTo(1L));
    }

    @Test
    @DisplayName("no declared capacity: the hub's own capacity counts (default at approval), and the relay fills up")
    void relayWithoutDeclaredCapacityFollowsItsHub() {
        relay.setParcelCapacity(null);
        hub = RelayHub.rehydrate(relay.getCoreRelayPointId(), TenantContextHolder.PLATFORM_TENANT, null,
                RoadNodeId.generate(), 3, 0, "op", HubStatus.ACTIVE, Instant.now(), Instant.now());
        assertThat(sendersList()).singleElement().satisfies(v -> {
            assertThat(v.parcelCapacity()).isEqualTo(3);
            assertThat(v.freePlaces()).isEqualTo(3L);
        });
        deposit(needA);
        deposit(needB);
        deposit(needWaiting);
        assertThat(sendersList()).isEmpty();
        assertThat(table.of(relayUser)).singleElement()
                .satisfies(n -> assertThat(n.message()).isEqualTo("notify.gofp.inbox.relay.full_capacity"));
    }

    @Test
    @DisplayName("the deposit that fills the relay tells the owner and the waiting sender, once, nobody else")
    void fillingDepositAlertsOwnerAndWaitingSenderOnce() {
        RelayDeposit first = deposit(needA);
        assertThat(table.rows).isEmpty();
        RelayDeposit second = deposit(needB);

        List<InAppNotification> toRelay = table.of(relayUser);
        assertThat(toRelay).singleElement().satisfies(n -> {
            assertThat(n.type()).isEqualTo(NotificationType.RELAY_FULL);
            assertThat(n.message()).isEqualTo("notify.gofp.inbox.relay.full_capacity");
            assertThat(n.params()).contains("\"capacity\":\"2\"");
            assertThat(n.linkKind()).isEqualTo(InAppEvents.LINK_RELAY_PARCEL);
            assertThat(n.linkId()).isEqualTo(needB);
        });
        List<InAppNotification> toSender = table.of(waitingSender);
        assertThat(toSender).singleElement().satisfies(n -> {
            assertThat(n.type()).isEqualTo(NotificationType.CHOSEN_RELAY_FULL);
            assertThat(n.message()).isEqualTo("notify.gofp.inbox.relay.chosen_full");
            assertThat(n.params()).contains("Boutique Awa");
            assertThat(n.linkId()).isEqualTo(needWaiting);
        });
        assertThat(table.of(depositedSender)).isEmpty();
        assertThat(table.of(cancelledSender)).isEmpty();
        assertThat(table.of(stranger)).isEmpty();

        // the same check replayed for the same deposit: nothing new
        alerts.afterDeposit(relay, second).block();
        assertThat(table.rows).hasSize(2);

        // freed then filled again: the owner hears it again, the waiting sender only once per shipment
        collect(first);
        RelayDeposit third = deposit(UUID.randomUUID());
        assertThat(third).isNotNull();
        assertThat(table.of(relayUser)).hasSize(2);
        assertThat(table.of(waitingSender)).hasSize(1);
    }

    @Test
    @DisplayName("a deposit on a full relay is refused by the hub (D-185), nothing more is counted")
    void depositOnFullRelayIsRefusedByTheHub() {
        deposit(needA);
        deposit(needB);
        assertThatThrownBy(() -> deposit(needWaiting))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no available slots");
        assertThat(hub.currentOccupancy()).isEqualTo(2);
        assertThat(directory.withOccupancy(relay).block().getFreePlaces()).isZero();
        assertThat(sendersList()).isEmpty();
    }

    @Test
    @DisplayName("free places are the hub's (capacity minus occupancy), not a recount of the deposits")
    void freePlacesComeFromTheHub() {
        hub.addParcel();
        GofpRelayPoint read = directory.withOccupancy(relay).block();
        assertThat(read.getParcelsHeld()).isEqualTo(1L);
        assertThat(read.getFreePlaces()).isEqualTo(1L);
        assertThat(hubEntries).isEmpty();
    }

    @Test
    @DisplayName("no hub found (not approved yet): no figure, never hidden")
    void noHubNoFigure() {
        org.mockito.Mockito.when(geo.findHub(eq(relay.getCoreRelayPointId()), any()))
                .thenReturn(Mono.error(new IllegalStateException("RelayHub not found")));
        assertThat(sendersList()).singleElement().satisfies(v -> assertThat(v.freePlaces()).isNull());
    }
}
