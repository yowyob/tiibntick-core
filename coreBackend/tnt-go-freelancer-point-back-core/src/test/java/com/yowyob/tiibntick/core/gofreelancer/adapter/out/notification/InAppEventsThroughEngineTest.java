package com.yowyob.tiibntick.core.gofreelancer.adapter.out.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AddressUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IAnnouncementRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IInAppInboxPort;
import com.yowyob.tiibntick.core.gofreelancer.application.service.InAppEvents;
import com.yowyob.tiibntick.core.gofreelancer.application.service.InAppNotificationService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Announcement;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.NeedInvitation;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.kernel.event.application.port.out.ProcessedEventStorePort;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;

/**
 * Matrix lines « candidature », « livreur assigné » and « invitation » (LA-2): the Go events travel through the REAL
 * chain — {@code InAppEvents} → {@code InAppNotificationService} → {@code GofpNotifyPushAdapter} → the REAL
 * {@code NotificationEngine} → a stand-in for the Kernel-facing notifier — and arrive at the right person, with the
 * right kind, the right channels, the right text key and the inbox metadata the Go app reads.
 */
@DisplayName("Go inbox events through the real notification engine")
class InAppEventsThroughEngineTest {

    private final EngineKit kit = new EngineKit();
    private final IDeliveryNeedRepository needs = mock(IDeliveryNeedRepository.class);
    private final IAnnouncementRepository announcements = mock(IAnnouncementRepository.class);
    private final GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
    private final GofpRelayPointRepository relays = mock(GofpRelayPointRepository.class);
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final AddressUseCase addresses = mock(AddressUseCase.class);
    private final UUID sender = UUID.randomUUID();
    private final UUID courierUser = UUID.randomUUID();
    private final UUID relayUser = UUID.randomUUID();
    private final UUID needId = UUID.randomUUID();
    private final UUID announcementId = UUID.randomUUID();
    private final GofpFreelancer courier = GofpFreelancer.builder().id(UUID.randomUUID())
            .coreFreelancerId(UUID.randomUUID()).coreUserId(courierUser).build();
    private final GofpFreelancer relayOwner = GofpFreelancer.builder().id(UUID.randomUUID())
            .coreFreelancerId(UUID.randomUUID()).coreUserId(relayUser).build();
    private final GofpRelayPoint relay = GofpRelayPoint.builder().id(UUID.randomUUID()).coreRelayPointId(UUID.randomUUID())
            .coreFreelancerId(relayOwner.getCoreFreelancerId()).name("Boutique Awa").build();
    private InAppEvents events;
    private DeliveryNeed need;
    private String ref;

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T bean) {
        ObjectProvider<T> p = mock(ObjectProvider.class);
        when(p.getIfAvailable()).thenReturn(bean);
        return p;
    }

    @BeforeEach
    void wire() {
        // the real adapter in front of the real engine
        GofpNotifyPushAdapter adapter = new GofpNotifyPushAdapter(null, new NotifyProperties());
        adapter.setNotifier(kit.engine);
        Set<String> done = new HashSet<>();
        ProcessedEventStorePort store = new ProcessedEventStorePort() {
            @Override public Mono<Boolean> isProcessed(String g, String t, String id) {
                return Mono.just(done.contains(id));
            }
            @Override public Mono<Void> markProcessed(String g, String t, String id) {
                done.add(id);
                return Mono.empty();
            }
            @Override public Mono<Long> purgeOlderThan(Duration retention) {
                return Mono.just(0L);
            }
        };
        InAppNotificationService inbox = new InAppNotificationService(mock(IInAppInboxPort.class), provider(store));
        inbox.setNotifier(provider(adapter));
        events = new InAppEvents(inbox, needs, announcements, freelancers, relays, users, addresses);

        need = DeliveryNeed.builder().id(needId).userId(sender).targetRelayPointId(relay.getId()).build();
        ref = needId.toString().substring(0, 8).toUpperCase();
        lenient().when(needs.findById(needId)).thenReturn(Mono.just(need));
        Announcement a = new Announcement();
        a.setId(announcementId);
        a.setDeliveryNeedId(needId);
        lenient().when(announcements.findById(announcementId)).thenReturn(Mono.just(a));
        lenient().when(freelancers.findById(any(UUID.class))).thenAnswer(i -> Mono.justOrEmpty(
                courier.getId().equals(i.getArgument(0)) ? courier : null));
        lenient().when(freelancers.findByCoreFreelancerId(any(UUID.class))).thenAnswer(i -> {
            UUID id = i.getArgument(0);
            if (courier.getCoreFreelancerId().equals(id)) return Mono.just(courier);
            if (relayOwner.getCoreFreelancerId().equals(id)) return Mono.just(relayOwner);
            return Mono.empty();
        });
        lenient().when(relays.findById(any(UUID.class))).thenAnswer(i -> Mono.justOrEmpty(
                relay.getId().equals(i.getArgument(0)) ? relay : null));
        lenient().when(relays.findByCoreRelayPointId(any(UUID.class))).thenAnswer(i -> Mono.justOrEmpty(
                relay.getCoreRelayPointId().equals(i.getArgument(0)) ? relay : null));
        GofpUser u = GofpUser.builder().coreUserId(courierUser).firstName("Paul").lastName("Biya").build();
        lenient().when(users.findByCoreUserId(any(UUID.class))).thenAnswer(i ->
                courierUser.equals(i.getArgument(0)) ? Mono.just(u) : Mono.empty());
        lenient().when(addresses.getAddressById(any())).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("candidature: the sender gets an IMPORTANT message — inbox, live, push — with the Go metadata")
    void candidateApplied() {
        events.candidateApplied(announcementId, courier.getCoreFreelancerId(), new BigDecimal("2500")).block();

        assertThat(kit.notifier.sent).singleElement().satisfies(s -> {
            var n = s.notification();
            assertThat(n.userId()).isEqualTo(sender);
            assertThat(n.kind()).isEqualTo(Kind.IMPORTANT);
            assertThat(n.templateKey()).isEqualTo("notify.gofp.inbox.candidate.applied_price");
            assertThat(n.params()).containsEntry("name", "Paul Biya").containsEntry("price", "2500").containsEntry("ref", ref);
            assertThat(n.application()).isEqualTo("tiibntick-go");
            assertThat(n.metadata()).containsEntry("type", "CANDIDATE_APPLIED").containsEntry("linkKind", "SHIPMENT")
                    .containsEntry("linkId", needId.toString()).containsEntry("eventKey", "applied:" + announcementId + ":"
                            + courier.getCoreFreelancerId() + ":" + sender);
            assertThat(n.metadata().get("params")).contains("\"price\":\"2500\"");
            assertThat(s.channels()).containsExactly("IN_APP", "WEBSOCKET", "PUSH");
        });
        assertThat(kit.rows).as("the engine wrote it to its durable outbox before sending").hasSize(1);
    }

    @Test
    @DisplayName("the same event replayed (Kafka redelivery) reaches the person once")
    void replayIsIdempotent() {
        events.candidateApplied(announcementId, courier.getCoreFreelancerId(), null).block();
        events.candidateApplied(announcementId, courier.getCoreFreelancerId(), null).block();
        assertThat(kit.notifier.sent).hasSize(1);
    }

    @Test
    @DisplayName("livreur assigné: the courier is told he was chosen (IMPORTANT), the sender that a courier accepted")
    void courierAssigned() {
        events.courierAssigned(need, courier).block();

        assertThat(kit.to(courierUser)).singleElement().satisfies(s -> {
            assertThat(s.notification().templateKey()).isEqualTo("notify.gofp.inbox.course.selected");
            assertThat(s.notification().kind()).isEqualTo(Kind.IMPORTANT);
            assertThat(s.notification().metadata()).containsEntry("type", "COURIER_SELECTED").containsEntry("linkKind", "COURSE");
            assertThat(s.channels()).containsExactly("IN_APP", "WEBSOCKET", "PUSH");
        });
        assertThat(kit.to(sender)).singleElement().satisfies(s -> {
            assertThat(s.notification().templateKey()).isEqualTo("notify.gofp.inbox.course.accepted");
            assertThat(s.notification().params()).containsEntry("name", "Paul Biya");
        });
        assertThat(kit.notifier.sent).hasSize(2);
    }

    @Test
    @DisplayName("invitation: proposed to the courier, and the sender is told when it is declined or expires")
    void invitation() {
        NeedInvitation open = NeedInvitation.builder().id(UUID.randomUUID()).deliveryNeedId(needId)
                .freelancerId(courier.getId()).status(NeedInvitation.OPEN).estimatedPrice(3000.0).build();
        NeedInvitation declined = NeedInvitation.builder().id(UUID.randomUUID()).deliveryNeedId(needId)
                .freelancerId(courier.getId()).status(NeedInvitation.DECLINED).build();
        NeedInvitation expired = NeedInvitation.builder().id(UUID.randomUUID()).deliveryNeedId(needId)
                .freelancerId(courier.getId()).status(NeedInvitation.EXPIRED).build();
        events.courseOffered(open).block();
        events.invitationClosed(declined).block();
        events.invitationClosed(expired).block();

        assertThat(kit.to(courierUser)).singleElement().satisfies(s -> {
            assertThat(s.notification().templateKey()).isEqualTo("notify.gofp.inbox.course.offered_price");
            assertThat(s.notification().kind()).isEqualTo(Kind.IMPORTANT);
            assertThat(s.notification().params()).containsEntry("price", "3000");
        });
        assertThat(kit.to(sender)).extracting(s -> s.notification().templateKey()).containsExactly(
                "notify.gofp.inbox.invitation.declined", "notify.gofp.inbox.invitation.expired");
        assertThat(kit.to(sender)).allSatisfy(s -> assertThat(s.channels()).containsExactly("IN_APP", "WEBSOCKET", "PUSH"));
    }

    @Test
    @DisplayName("colis récupéré / remis: INFO — inbox and live, no push (the status notifier already pushes)")
    void parcelStatusIsInfoOnly() {
        events.pickedUp(needId).block();
        events.handedOver(needId, courier.getId(), null).block();

        assertThat(kit.notifier.sent).extracting(s -> s.notification().templateKey()).containsExactlyInAnyOrder(
                "notify.gofp.inbox.parcel.picked_up", "notify.gofp.inbox.parcel.handed_over",
                "notify.gofp.inbox.parcel.handed_over");
        assertThat(kit.notifier.sent).allSatisfy(s -> {
            assertThat(s.notification().kind()).isEqualTo(Kind.INFO);
            assertThat(s.channels()).containsExactly("IN_APP", "WEBSOCKET");
        });
    }

    @Test
    @DisplayName("relais: the owner is told a parcel is coming, arrived and that the relay is full (IMPORTANT)")
    void relayOwner() {
        events.relayChosen(need).block();
        events.depositedAtRelay(needId, relay.getCoreRelayPointId()).block();

        assertThat(kit.to(relayUser)).extracting(s -> s.notification().templateKey()).containsExactly(
                "notify.gofp.inbox.relay.incoming", "notify.gofp.inbox.relay.parcel_received");
        assertThat(kit.to(relayUser)).allSatisfy(s -> assertThat(s.notification().kind()).isEqualTo(Kind.IMPORTANT));
        assertThat(kit.to(sender)).singleElement().satisfies(s -> {
            assertThat(s.notification().templateKey()).isEqualTo("notify.gofp.inbox.parcel.at_relay");
            assertThat(s.notification().params()).containsEntry("relay", "Boutique Awa");
        });
    }

    @Test
    @DisplayName("the sending system being switched off or failing never fails the business action")
    void neverFailsTheAction() {
        GofpNotifyPushAdapter broken = new GofpNotifyPushAdapter(null, new NotifyProperties());
        broken.setNotifier(new com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase() {
            @Override public Mono<List<String>> notifyAddress(AddressNotification n) {
                return Mono.error(new IllegalStateException("down"));
            }
            @Override public Mono<List<String>> notifyUser(UserNotification n) {
                return Mono.error(new IllegalStateException("down"));
            }
        });
        InAppNotificationService inbox = new InAppNotificationService(mock(IInAppInboxPort.class),
                provider(null));
        inbox.setNotifier(provider(broken));
        InAppEvents failing = new InAppEvents(inbox, needs, announcements, freelancers, relays, users, addresses);
        failing.pickedUp(needId).block();
        assertThat(kit.notifier.sent).isEmpty();
    }
}
