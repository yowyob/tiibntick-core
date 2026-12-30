package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageDaoRulesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.IPoolingDeliveryPort;
import com.yowyob.tiibntick.core.linkback.application.port.out.IPoolingDeliveryPort.ActiveDelivery;
import com.yowyob.tiibntick.core.linkback.application.port.out.IRoadRoutePort;
import com.yowyob.tiibntick.core.linkback.application.port.out.LinkHubSource;
import com.yowyob.tiibntick.core.linkback.domain.model.RoadLink;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.PoolingEventPublisher;
import com.yowyob.tiibntick.core.linkback.application.port.out.PoolingSuggestionRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import com.yowyob.tiibntick.core.linkback.domain.exception.PoolingException;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Parcel pooling: detection, answers and the hand-over")
class PoolingApplicationServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID A = UUID.randomUUID();   // carries the parcel
    private static final UUID B = UUID.randomUUID();   // on their own delivery, passing the hub
    private static final UUID HUB_ID = UUID.randomUUID();
    private static final GeoPoint HUB = GeoPoint.of(3.85, 11.50);
    private static final GeoPoint PARCEL_DESTINATION = GeoPoint.of(3.80, 11.50);
    private static final GeoPoint B_DESTINATION = GeoPoint.of(3.78, 11.50);

    private static final class Book implements PoolingSuggestionRepository {
        final Map<UUID, PoolingSuggestion> byId = new LinkedHashMap<>();

        public Mono<PoolingSuggestion> save(PoolingSuggestion s) {
            boolean liveElsewhere = byId.values().stream().anyMatch(o -> !o.getId().equals(s.getId())
                    && o.getDeliveryId().equals(s.getDeliveryId()) && o.getStatus().isLive() && s.getStatus().isLive());
            if (liveElsewhere) return Mono.error(new DataIntegrityViolationException("uq_pooling_one_live_per_delivery"));
            byId.put(s.getId(), s.toBuilder().build()); // stored as a copy, like a database row
            return Mono.just(s);
        }
        public Mono<PoolingSuggestion> findById(UUID t, UUID id) { return Mono.justOrEmpty(byId.get(id)).map(o -> o.toBuilder().build()); }
        public Flux<PoolingSuggestion> findInvolving(UUID t, UUID a, int n) { return Flux.fromIterable(byId.values()).filter(s -> s.involves(a)); }
        public Flux<PoolingSuggestion> findAtHub(UUID t, UUID h, Collection<String> st, int n) {
            return Flux.fromIterable(byId.values()).filter(s -> s.getHubId().equals(h) && st.contains(s.getStatus().name()));
        }
        public Flux<UUID> findLiveDeliveryIds(UUID t, Collection<UUID> ids) {
            return Flux.fromIterable(byId.values()).filter(s -> s.getStatus().isLive() && ids.contains(s.getDeliveryId())).map(PoolingSuggestion::getDeliveryId);
        }
        public Flux<PoolingSuggestion> findDueForExpiry(Instant now) { return Flux.fromIterable(new ArrayList<>(byId.values())).filter(s -> s.isExpiredAt(now)); }
    }

    private static final class Deliveries implements IPoolingDeliveryPort {
        final List<ActiveDelivery> active = new ArrayList<>();
        final Map<UUID, UUID> atHub = new LinkedHashMap<>();
        final List<String> handOvers = new ArrayList<>();
        boolean handOverFails;

        public Flux<ActiveDelivery> activeDeliveries(UUID t) { return Flux.fromIterable(active); }
        public Mono<RelayState> relayState(UUID t, UUID d) { return Mono.just(new RelayState(d, atHub.get(d))); }
        public Mono<Void> handOver(UUID t, UUID d, UUID hub, GeoPoint p, UUID courier) {
            if (handOverFails) return Mono.error(new IllegalStateException("delivery is not at the relay hub"));
            handOvers.add(d + ">" + courier + "@" + hub);
            return Mono.empty();
        }
    }

    private Book book;
    private Deliveries deliveries;
    private NetworkNodeRepository nodes;
    private LinkHubSource hubs;
    private ManageDaoRulesUseCase rules;
    private final List<String> events = new ArrayList<>();
    private PoolingApplicationService service;
    private InMemoryStandingHold holds;
    private ActiveDelivery parcel;
    private ActiveDelivery route;
    /** The routing service: by default the road is the straight line; a test can make it longer or fail. */
    private java.util.function.BiFunction<GeoPoint, GeoPoint, Mono<RoadLink>> roadService;

    private static NetworkNode courierAt(UUID courier, double lat, double lng) {
        return NetworkNode.project(TENANT, NodeRefType.DELIVERER, courier, "c", GeoPoint.of(lat, lng), NodeStatus.ONLINE, null);
    }

    @BeforeEach
    void setUp() {
        book = new Book();
        deliveries = new Deliveries();
        nodes = mock(NetworkNodeRepository.class);
        hubs = mock(LinkHubSource.class);
        rules = mock(ManageDaoRulesUseCase.class);
        PoolingEventPublisher publisher = (type, s) -> events.add(type + ":" + s.getStatus());
        when(rules.parametersAt(eq(TENANT), any())).thenReturn(Mono.just(Map.of()));
        when(hubs.findActiveHubs(TENANT)).thenReturn(Flux.just(new LinkHubSource.HubView(HUB_ID, NodeRefType.RELAY_POINT,
                "Relais Bastos", HUB, NodeStatus.ONLINE, 20)));
        when(nodes.findByRefId(TENANT, A)).thenReturn(Mono.just(courierAt(A, 3.90, 11.50)));
        when(nodes.findByRefId(TENANT, B)).thenReturn(Mono.just(courierAt(B, 3.86, 11.50)));
        parcel = new ActiveDelivery(UUID.randomUUID(), A, PARCEL_DESTINATION, false, new BigDecimal("2500"));
        route = new ActiveDelivery(UUID.randomUUID(), B, B_DESTINATION, false, new BigDecimal("1800"));
        deliveries.active.addAll(List.of(parcel, route));
        roadService = (a, b) -> Mono.just(new RoadLink(null, null, "MOTORCYCLE", a.haversineDistanceTo(b) * 1000.0, 600, List.of()));
        IRoadRoutePort roads = (from, to, mode) -> roadService.apply(from, to);
        holds = new InMemoryStandingHold();
        service = new PoolingApplicationService(book, deliveries, nodes, hubs, rules, publisher, roads, "MOTORCYCLE", new BigDecimal("100000"), holds);
    }

    // ── detection ───────────────────────────────────────────────────────

    @Test
    @DisplayName("the giver scanning finds the taker through the hub; the suggestion is saved, announced, and holds no position")
    void giverScan() {
        List<PoolingSuggestion> found = service.scan(TENANT, A).block();
        assertThat(found).hasSize(1);
        PoolingSuggestion s = found.get(0);
        assertThat(s.getGiverId()).isEqualTo(A);
        assertThat(s.getTakerId()).isEqualTo(B);
        assertThat(s.getDeliveryId()).isEqualTo(parcel.deliveryId());
        assertThat(s.getTakerDeliveryId()).isEqualTo(route.deliveryId());
        assertThat(s.getHubId()).isEqualTo(HUB_ID);
        assertThat(s.getStatus()).isEqualTo(PoolingStatus.SUGGESTED);
        assertThat(s.getNetSavedKm()).isGreaterThan(5.0);
        assertThat(events).containsExactly("PoolingSuggested:SUGGESTED");
    }

    @Test
    @DisplayName("the taker scanning finds the same opportunity; scanning again does not duplicate it")
    void takerScanAndNoDuplicate() {
        assertThat(service.scan(TENANT, B).block()).hasSize(1);
        assertThat(service.scan(TENANT, B).block()).isEmpty();
        assertThat(service.scan(TENANT, A).block()).isEmpty();
        assertThat(book.byId).hasSize(1);
    }

    @Test
    @DisplayName("a scan only concerns the caller: two couriers who are not the caller are not paired")
    void callerOnly() {
        assertThat(service.scan(TENANT, UUID.randomUUID()).block()).isEmpty();
    }

    @Test
    @DisplayName("D-320: a courier held out by a sanction is proposed no pooling, and is proposed to nobody")
    void heldCourierIsOutOfPooling() {
        holds.hold(A, "SUSPENDED").block();
        assertThat(service.scan(TENANT, A).block()).isEmpty();
        // the other courier does not get a suggestion involving the held one either
        assertThat(service.scan(TENANT, B).block()).isEmpty();
        assertThat(book.byId).isEmpty();

        holds.hold(B, "BANNED").block();
        holds.release(A).block();
        assertThat(service.scan(TENANT, A).block()).isEmpty();

        holds.release(B).block();
        assertThat(service.scan(TENANT, A).block()).hasSize(1);
    }

    @Test
    @DisplayName("sensitive and high-value parcels are never pooled")
    void exclusions() {
        deliveries.active.clear();
        deliveries.active.addAll(List.of(new ActiveDelivery(parcel.deliveryId(), A, PARCEL_DESTINATION, true, new BigDecimal("2500")), route));
        assertThat(service.scan(TENANT, A).block()).isEmpty();
        deliveries.active.clear();
        deliveries.active.addAll(List.of(new ActiveDelivery(parcel.deliveryId(), A, PARCEL_DESTINATION, false, new BigDecimal("100000")), route));
        assertThat(service.scan(TENANT, A).block()).isEmpty();
        deliveries.active.clear();
        deliveries.active.addAll(List.of(new ActiveDelivery(parcel.deliveryId(), A, PARCEL_DESTINATION, false, new BigDecimal("99999")), route));
        assertThat(service.scan(TENANT, A).block()).hasSize(1);
    }

    @Test
    @DisplayName("a courier with no recent position, or a closed relay point, gives no suggestion")
    void noPositionOrNoHub() {
        when(nodes.findByRefId(TENANT, B)).thenReturn(Mono.empty());
        assertThat(service.scan(TENANT, A).block()).isEmpty();
        when(nodes.findByRefId(TENANT, B)).thenReturn(Mono.just(courierAt(B, 3.86, 11.50)));
        when(hubs.findActiveHubs(TENANT)).thenReturn(Flux.just(new LinkHubSource.HubView(HUB_ID, NodeRefType.RELAY_POINT,
                "Closed", HUB, NodeStatus.OFFLINE, 20)));
        assertThat(service.scan(TENANT, A).block()).isEmpty();
    }

    @Test
    @DisplayName("a zone that votes a stricter detour changes what is suggested")
    void zoneParametersApply() {
        // taker 1.5 km east of the line: detour about 0.1 km, fine by default, refused when the zone allows 0.01 km
        when(nodes.findByRefId(TENANT, B)).thenReturn(Mono.just(courierAt(B, 3.86, 11.514)));
        deliveries.active.set(1, new ActiveDelivery(route.deliveryId(), B, GeoPoint.of(3.78, 11.514), false, null));
        assertThat(service.scan(TENANT, A).block()).hasSize(1);
        book.byId.clear();
        when(rules.parametersAt(eq(TENANT), any())).thenReturn(Mono.just(Map.of(DaoRuleType.POOLING_MAX_DETOUR_KM, 0.01)));
        assertThat(service.scan(TENANT, A).block()).isEmpty();
        when(rules.parametersAt(eq(TENANT), any())).thenReturn(Mono.just(Map.of(DaoRuleType.POOLING_VALIDITY_MINUTES, 10.0)));
        PoolingSuggestion s = service.scan(TENANT, A).block().get(0);
        assertThat(s.getExpiresAt()).isBefore(Instant.now().plusSeconds(11 * 60));
    }

    // ── the road ────────────────────────────────────────────────────────

    @Test
    @DisplayName("the roads confirm the suggestion: it is marked as checked by road")
    void roadConfirms() {
        assertThat(service.scan(TENANT, A).block().get(0).isRoadChecked()).isTrue();
    }

    @Test
    @DisplayName("when the roads make the taker's detour too long, the suggestion is dropped")
    void roadsRejectWhatTheStraightLineAccepted() {
        // the road between the taker and the relay point is twice the straight line: a detour the policy refuses
        roadService = (a, b) -> Mono.just(new RoadLink(null, null, "MOTORCYCLE",
                a.haversineDistanceTo(b) * 1000.0 * (b.equals(HUB) && !a.equals(GeoPoint.of(3.90, 11.50)) ? 6.0 : 1.0), 600, List.of()));
        assertThat(service.scan(TENANT, A).block()).isEmpty();
        assertThat(book.byId).isEmpty();
    }

    @Test
    @DisplayName("when the routing service is down, the straight-line estimate is kept and marked as an estimate")
    void routingDownKeepsTheEstimate() {
        roadService = (a, b) -> Mono.error(new com.yowyob.tiibntick.core.linkback.domain.exception.RoadRouteUnavailableException("down"));
        PoolingSuggestion s = service.scan(TENANT, A).block().get(0);
        assertThat(s.isRoadChecked()).isFalse();
        assertThat(s.getNetSavedKm()).isGreaterThan(5.0);
    }

    // ── steps ───────────────────────────────────────────────────────────

    private PoolingSuggestion accepted() {
        PoolingSuggestion s = service.scan(TENANT, A).block().get(0);
        service.answer(TENANT, A, s.getId(), true).block();
        return service.answer(TENANT, B, s.getId(), true).block();
    }

    @Test
    @DisplayName("both accept: accepted; one refusal ends it")
    void answers() {
        PoolingSuggestion s = service.scan(TENANT, A).block().get(0);
        assertThat(service.answer(TENANT, A, s.getId(), true).block().getStatus()).isEqualTo(PoolingStatus.SUGGESTED);
        assertThat(service.answer(TENANT, B, s.getId(), true).block().getStatus()).isEqualTo(PoolingStatus.ACCEPTED);
        assertThat(events).contains("PoolingAnswered:SUGGESTED", "PoolingAccepted:ACCEPTED");
        StepVerifier.create(service.answer(TENANT, UUID.randomUUID(), s.getId(), true)).expectError(LinkAccessDeniedException.class).verify();

        book.byId.clear();
        PoolingSuggestion other = service.scan(TENANT, A).block().get(0);
        assertThat(service.answer(TENANT, B, other.getId(), false).block().getStatus()).isEqualTo(PoolingStatus.DECLINED);
        assertThat(events).contains("PoolingDeclined:DECLINED");
        // a declined suggestion frees the parcel for a new one
        assertThat(service.scan(TENANT, A).block()).hasSize(1);
    }

    @Test
    @DisplayName("the deposit is confirmed only when the delivery really waits at that hub, and only by the giver")
    void depositIsChecked() {
        PoolingSuggestion s = accepted();
        StepVerifier.create(service.confirmDeposit(TENANT, A, s.getId())).expectErrorMessage("The parcel is not at the relay point yet").verify();
        deliveries.atHub.put(parcel.deliveryId(), UUID.randomUUID()); // at another hub
        StepVerifier.create(service.confirmDeposit(TENANT, A, s.getId())).expectError(PoolingException.class).verify();
        deliveries.atHub.put(parcel.deliveryId(), HUB_ID);
        StepVerifier.create(service.confirmDeposit(TENANT, B, s.getId())).expectError(LinkAccessDeniedException.class).verify();
        PoolingSuggestion deposited = service.confirmDeposit(TENANT, A, s.getId()).block();
        assertThat(deposited.getStatus()).isEqualTo(PoolingStatus.DEPOSITED);
        assertThat(deposited.getResponsibleId()).isEqualTo(A);
        assertThat(events).contains("PoolingDeposited:DEPOSITED");
    }

    @Test
    @DisplayName("reception: the delivery changes courier first, then the responsibility moves to the taker")
    void receptionMovesTheParcelAndTheResponsibility() {
        PoolingSuggestion s = accepted();
        deliveries.atHub.put(parcel.deliveryId(), HUB_ID);
        service.confirmDeposit(TENANT, A, s.getId()).block();

        StepVerifier.create(service.confirmReception(TENANT, A, s.getId())).expectError(LinkAccessDeniedException.class).verify();
        PoolingSuggestion done = service.confirmReception(TENANT, B, s.getId()).block();
        assertThat(done.getStatus()).isEqualTo(PoolingStatus.COMPLETED);
        assertThat(done.getResponsibleId()).isEqualTo(B);
        assertThat(deliveries.handOvers).containsExactly(parcel.deliveryId() + ">" + B + "@" + HUB_ID);
        assertThat(events).contains("PoolingCompleted:COMPLETED");
        StepVerifier.create(service.confirmReception(TENANT, B, s.getId())).expectError(PoolingException.class).verify();
        assertThat(deliveries.handOvers).hasSize(1);
    }

    @Test
    @DisplayName("when the delivery refuses the hand-over, nothing is saved: the giver stays responsible")
    void failedHandOverChangesNothing() {
        PoolingSuggestion s = accepted();
        deliveries.atHub.put(parcel.deliveryId(), HUB_ID);
        service.confirmDeposit(TENANT, A, s.getId()).block();
        deliveries.handOverFails = true;
        StepVerifier.create(service.confirmReception(TENANT, B, s.getId())).expectError(IllegalStateException.class).verify();
        PoolingSuggestion stored = book.byId.get(s.getId());
        assertThat(stored.getStatus()).isEqualTo(PoolingStatus.DEPOSITED);
        assertThat(stored.getResponsibleId()).isEqualTo(A);
    }

    @Test
    @DisplayName("cancelling, expiry, and who may read a suggestion")
    void cancelExpireAndRead() {
        PoolingSuggestion s = service.scan(TENANT, A).block().get(0);
        StepVerifier.create(service.get(TENANT, UUID.randomUUID(), s.getId())).expectError(LinkAccessDeniedException.class).verify();
        assertThat(service.get(TENANT, B, s.getId()).block().getId()).isEqualTo(s.getId());
        assertThat(service.mine(TENANT, A, 10).collectList().block()).hasSize(1);
        assertThat(service.mine(TENANT, UUID.randomUUID(), 10).collectList().block()).isEmpty();

        assertThat(service.expireDue(Instant.now()).block()).isZero();
        assertThat(service.expireDue(Instant.now().plusSeconds(31 * 60)).block()).isEqualTo(1);
        assertThat(book.byId.get(s.getId()).getStatus()).isEqualTo(PoolingStatus.EXPIRED);
        assertThat(events).contains("PoolingExpired:EXPIRED");

        PoolingSuggestion again = service.scan(TENANT, A).block().get(0);
        assertThat(service.cancel(TENANT, A, again.getId()).block().getStatus()).isEqualTo(PoolingStatus.CANCELLED);
        StepVerifier.create(service.cancel(TENANT, A, UUID.randomUUID()))
                .expectErrorSatisfies(e -> assertThat(e).isInstanceOf(PoolingException.class).hasMessageStartingWith("Pooling suggestion not found")).verify();
    }

    @Test
    @DisplayName("a relay point sees the transfers that are accepted or deposited at it, and no others")
    void expectedAtHub() {
        PoolingSuggestion s = accepted();
        assertThat(service.expectedAt(TENANT, HUB_ID, 10).collectList().block()).extracting(PoolingSuggestion::getId).containsExactly(s.getId());
        assertThat(service.expectedAt(TENANT, UUID.randomUUID(), 10).collectList().block()).isEmpty();
    }
}
