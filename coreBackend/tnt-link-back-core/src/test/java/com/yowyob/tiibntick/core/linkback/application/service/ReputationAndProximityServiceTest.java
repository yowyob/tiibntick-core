package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageReputationUseCase.Outcome;
import com.yowyob.tiibntick.core.linkback.application.port.out.ChallengeRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoZoneRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.HubPresenceRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkNotifier;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkReputationDeliveryPort;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkReputationDeliveryPort.DeliveryFacts;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.PoolingSuggestionRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.ProximityAlertRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.ReputationRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.ChallengeException;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZone;
import com.yowyob.tiibntick.core.linkback.domain.model.DeliveryReputationEvent;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingPlanner;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingPolicy;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion;
import com.yowyob.tiibntick.core.linkback.domain.model.ZoneChallenge;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Reputation from verified deliveries, challenges, proximity alerts and relay-point presence")
class ReputationAndProximityServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID ZONE_ID = UUID.randomUUID();
    private static final GeoPoint DESTINATION = GeoPoint.of(3.8480, 11.5021);

    private final Map<UUID, NetworkNode> store = new LinkedHashMap<>();
    private final Map<UUID, DeliveryReputationEvent> events = new LinkedHashMap<>();
    private final List<ZoneChallenge> challengeBook = new ArrayList<>();
    private final Set<String> completions = new LinkedHashSet<>();
    private final Map<UUID, DeliveryFacts> factsByDelivery = new LinkedHashMap<>();
    private final List<String> notifications = new ArrayList<>();
    private final Set<String> alertsSent = new LinkedHashSet<>();
    private final Map<UUID, Instant> presence = new LinkedHashMap<>();
    private final List<PoolingSuggestion> poolingBook = new ArrayList<>();

    private NetworkNodeRepository nodes;
    private ReputationApplicationService reputation;
    private ProximityApplicationService proximity;
    private NetworkNode courier;
    private UUID courierActor;
    private DaoZone zone;

    @BeforeEach
    void setUp() {
        nodes = mock(NetworkNodeRepository.class);
        when(nodes.save(any())).thenAnswer(i -> { NetworkNode n = i.getArgument(0); store.put(n.getId(), n); return Mono.just(n); });
        when(nodes.findById(any(), any())).thenAnswer(i -> Mono.justOrEmpty(store.get(i.<UUID>getArgument(1))));
        when(nodes.findByRefId(any(), any())).thenAnswer(i -> Flux.fromIterable(store.values())
                .filter(n -> n.getRefId().equals(i.<UUID>getArgument(1))).next());

        zone = DaoZone.create(TENANT, "Bastos", "d", GeoPoint.of(3.848, 11.502), 2, UUID.randomUUID());
        DaoZoneRepository zones = mock(DaoZoneRepository.class);
        when(zones.findActiveContaining(any(), anyDouble(), anyDouble())).thenReturn(Flux.just(zone));
        when(zones.findById(any(), any())).thenAnswer(i -> i.<UUID>getArgument(1).equals(zone.getId()) ? Mono.just(zone) : Mono.empty());

        ReputationRepository repo = new ReputationRepository() {
            public Mono<Boolean> recordOnce(DeliveryReputationEvent e) { return Mono.just(events.putIfAbsent(e.deliveryId(), e) == null); }
            public Mono<Void> forget(UUID deliveryId) { events.remove(deliveryId); return Mono.empty(); }
            public Flux<ZoneRank> zoneRanking(UUID t, UUID z, Instant from, Instant to, int limit) {
                Map<UUID, Long> counts = new LinkedHashMap<>();
                events.values().stream().filter(e -> z.equals(e.zoneId()) && e.verified() && !e.occurredAt().isBefore(from) && e.occurredAt().isBefore(to))
                        .forEach(e -> counts.merge(e.nodeId(), 1L, Long::sum));
                return Flux.fromStream(counts.entrySet().stream().sorted(Map.Entry.<UUID, Long>comparingByValue().reversed())
                        .limit(limit).map(en -> new ZoneRank(en.getKey(), en.getValue())));
            }
            public Mono<Long> countVerified(UUID t, UUID z, UUID node, Instant from, Instant to) {
                return Mono.just(events.values().stream().filter(e -> z.equals(e.zoneId()) && node.equals(e.nodeId()) && e.verified()
                        && !e.occurredAt().isBefore(from) && e.occurredAt().isBefore(to)).count());
            }
        };
        ChallengeRepository challenges = new ChallengeRepository() {
            public Mono<ZoneChallenge> save(ZoneChallenge c) { challengeBook.removeIf(o -> o.getId().equals(c.getId())); challengeBook.add(c); return Mono.just(c); }
            public Mono<ZoneChallenge> findById(UUID t, UUID id) { return Flux.fromIterable(challengeBook).filter(c -> c.getId().equals(id)).next(); }
            public Flux<ZoneChallenge> findOpen(UUID t, UUID z, Instant now, int limit) {
                return Flux.fromIterable(challengeBook).filter(c -> !c.isCancelled() && c.getEndsAt().isAfter(now) && (z == null || z.equals(c.getZoneId())));
            }
            public Flux<ZoneChallenge> findActiveInZone(UUID t, UUID z, Instant now) {
                return Flux.fromIterable(challengeBook).filter(c -> c.getZoneId().equals(z) && c.isActiveAt(now));
            }
            public Mono<Boolean> markCompleted(UUID c, UUID node, int reward, Instant now) { return Mono.just(completions.add(c + ":" + node)); }
            public Flux<UUID> completedBy(UUID node, Collection<UUID> ids) {
                return Flux.fromIterable(ids).filter(id -> completions.contains(id + ":" + node));
            }
        };
        ILinkReputationDeliveryPort deliveries = (t, id) -> Mono.justOrEmpty(factsByDelivery.get(id));
        ILinkNotifier notifier = (t, to, key, params, actionable) -> { notifications.add(to + ":" + key); return Mono.empty(); };
        reputation = new ReputationApplicationService(repo, challenges, nodes, zones, deliveries, notifier, 500, 1800);

        ProximityAlertRepository alerts = (delivery, threshold, at) -> Mono.just(alertsSent.add(delivery + ":" + threshold));
        HubPresenceRepository presenceRepo = new HubPresenceRepository() {
            public Mono<Void> enter(UUID t, UUID hub, UUID actor, Instant at) { presence.put(actor, at); return Mono.empty(); }
            public Mono<Void> leave(UUID hub, UUID actor) { presence.remove(actor); return Mono.empty(); }
            public Flux<Presence> presentAt(UUID t, UUID hub) { return Flux.fromIterable(presence.entrySet()).map(e -> new Presence(hub, e.getKey(), e.getValue())); }
        };
        PoolingSuggestionRepository pooling = mock(PoolingSuggestionRepository.class);
        when(pooling.findInvolving(any(), any(), org.mockito.ArgumentMatchers.anyInt())).thenAnswer(i ->
                Flux.fromIterable(poolingBook).filter(s -> s.involves(i.getArgument(1))));
        proximity = new ProximityApplicationService(deliveries, alerts, notifier, presenceRepo, pooling);

        courierActor = UUID.randomUUID();
        courier = NetworkNode.project(TENANT, NodeRefType.DELIVERER, courierActor, "Paul", DESTINATION, NodeStatus.ONLINE, null);
        store.put(courier.getId(), courier);
    }

    private UUID delivered(GeoPoint address) {
        UUID id = UUID.randomUUID();
        factsByDelivery.put(id, new DeliveryFacts(id, courierActor, UUID.randomUUID(), address, true, false));
        return id;
    }

    // ── reputation ──────────────────────────────────────────────────────

    @Test
    @DisplayName("a delivery handed over where it should be counts: trust, points, delivered count, zone")
    void verifiedDeliveryCounts() {
        double trust = courier.getTrustScore();
        int points = courier.getGamificationLevel();
        UUID id = delivered(DESTINATION);

        assertThat(reputation.onDelivered(TENANT, id).block()).isEqualTo(Outcome.VERIFIED);
        assertThat(courier.getDeliveredCount()).isEqualTo(1);
        assertThat(courier.getTrustScore()).isGreaterThan(trust);
        assertThat(courier.getGamificationLevel()).isEqualTo(points + 10);
        assertThat(events.get(id).zoneId()).isEqualTo(zone.getId());
        assertThat(events.get(id).verified()).isTrue();
    }

    @Test
    @DisplayName("a replayed delivery event changes nothing")
    void idempotent() {
        UUID id = delivered(DESTINATION);
        reputation.onDelivered(TENANT, id).block();
        assertThat(reputation.onDelivered(TENANT, id).block()).isEqualTo(Outcome.NOT_RECORDED);
        assertThat(courier.getDeliveredCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("LMA-020: when the award fails the delivery is taken back, so that the redelivered event earns the reward")
    void failedAwardIsNotLostForever() {
        UUID id = delivered(DESTINATION);
        org.mockito.Mockito.reset(nodes);
        when(nodes.findById(any(), any())).thenAnswer(i -> Mono.justOrEmpty(store.get(i.<UUID>getArgument(1))));
        when(nodes.findByRefId(any(), any())).thenAnswer(i -> Flux.fromIterable(store.values())
                .filter(n -> n.getRefId().equals(i.<UUID>getArgument(1))).next());
        when(nodes.save(any())).thenReturn(Mono.error(new IllegalStateException("database down")));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> reputation.onDelivered(TENANT, id).block())
                .hasMessageContaining("database down");
        assertThat(events).doesNotContainKey(id);

        org.mockito.Mockito.reset(nodes);
        when(nodes.findById(any(), any())).thenAnswer(i -> Mono.justOrEmpty(store.get(i.<UUID>getArgument(1))));
        when(nodes.findByRefId(any(), any())).thenAnswer(i -> Flux.fromIterable(store.values())
                .filter(n -> n.getRefId().equals(i.<UUID>getArgument(1))).next());
        when(nodes.save(any())).thenAnswer(i -> { NetworkNode n = i.getArgument(0); store.put(n.getId(), n); return Mono.just(n); });
        // (the in-memory node is shared with the failed attempt, which already changed it: only the outcome is checked)
        assertThat(reputation.onDelivered(TENANT, id).block()).isEqualTo(Outcome.VERIFIED);
        assertThat(events).containsKey(id);
    }

    @Test
    @DisplayName("confirmed from far away, or with a stale position: delivered, but earns nothing")
    void unverified() {
        UUID far = delivered(GeoPoint.of(3.90, 11.60));
        assertThat(reputation.onDelivered(TENANT, far).block()).isEqualTo(Outcome.UNVERIFIED);
        assertThat(courier.getDeliveredCount()).isZero();
        assertThat(events.get(far).verified()).isFalse();
        assertThat(events.get(far).points()).isZero();

        NetworkNode stale = NetworkNode.project(TENANT, NodeRefType.FREELANCER, UUID.randomUUID(), "Old", DESTINATION, NodeStatus.ONLINE, null);
        stale.markSeen(DESTINATION, Instant.now().minus(Duration.ofHours(3)));
        store.put(stale.getId(), stale);
        UUID id = UUID.randomUUID();
        factsByDelivery.put(id, new DeliveryFacts(id, stale.getRefId(), UUID.randomUUID(), DESTINATION, true, false));
        assertThat(reputation.onDelivered(TENANT, id).block()).isEqualTo(Outcome.UNVERIFIED);
    }

    @Test
    @DisplayName("an undelivered parcel, an unknown courier or a parcel nobody carries are ignored")
    void ignored() {
        UUID id = UUID.randomUUID();
        factsByDelivery.put(id, new DeliveryFacts(id, courierActor, UUID.randomUUID(), DESTINATION, false, true));
        assertThat(reputation.onDelivered(TENANT, id).block()).isEqualTo(Outcome.NOT_RECORDED);
        UUID stranger = UUID.randomUUID();
        factsByDelivery.put(stranger, new DeliveryFacts(stranger, UUID.randomUUID(), null, DESTINATION, true, false));
        assertThat(reputation.onDelivered(TENANT, stranger).block()).isEqualTo(Outcome.NOT_RECORDED);
        assertThat(reputation.onDelivered(TENANT, UUID.randomUUID()).block()).isEqualTo(Outcome.NOT_RECORDED);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("the experience badge follows the single rule of TiiBnTick: NEW, then CONFIRMED after five verified deliveries")
    void tierBadge() {
        courier.refreshBadges();
        assertThat(courier.getBadges()).contains("NEW");
        for (int i = 0; i < 5; i++) {
            reputation.onDelivered(TENANT, delivered(DESTINATION)).block();
        }
        assertThat(courier.getDeliveredCount()).isEqualTo(5);
        assertThat(courier.getBadges()).contains("CONFIRMED").doesNotContain("NEW");
    }

    // ── challenges ──────────────────────────────────────────────────────

    private ZoneChallenge challenge(int target, int reward) {
        Instant now = Instant.now();
        return reputation.createChallenge(TENANT, zone.getId(), "Bastos 3", "d", target, reward,
                now.minusSeconds(60), now.plus(Duration.ofDays(7)), UUID.randomUUID()).block();
    }

    @Test
    @DisplayName("reaching the target wins the challenge once: reward points, a notification, never twice")
    void challengeCompleted() {
        ZoneChallenge c = challenge(2, 50);
        reputation.onDelivered(TENANT, delivered(DESTINATION)).block();
        assertThat(completions).isEmpty();
        int before = courier.getGamificationLevel();
        reputation.onDelivered(TENANT, delivered(DESTINATION)).block();
        assertThat(completions).containsExactly(c.getId() + ":" + courier.getId());
        assertThat(courier.getGamificationLevel()).isEqualTo(before + 10 + 50);
        assertThat(notifications).containsExactly(courierActor + ":" + ILinkNotifier.CHALLENGE_COMPLETED);
        reputation.onDelivered(TENANT, delivered(DESTINATION)).block();
        assertThat(notifications).hasSize(1);
    }

    @Test
    @DisplayName("my progress, the ranking of a zone and of a challenge")
    void progressAndRanking() {
        ZoneChallenge c = challenge(3, 0);
        reputation.onDelivered(TENANT, delivered(DESTINATION)).block();
        reputation.onDelivered(TENANT, delivered(DESTINATION)).block();

        var progress = reputation.myProgress(TENANT, courierActor, null).block();
        assertThat(progress).hasSize(1);
        assertThat(progress.get(0).done()).isEqualTo(2);
        assertThat(progress.get(0).completed()).isFalse();
        assertThat(reputation.myProgress(TENANT, UUID.randomUUID(), null).block()).isEmpty();

        var ranking = reputation.challengeRanking(TENANT, c.getId(), 10).collectList().block();
        assertThat(ranking).hasSize(1);
        assertThat(ranking.get(0).rank()).isEqualTo(1);
        assertThat(ranking.get(0).verifiedDeliveries()).isEqualTo(2);
        assertThat(reputation.zoneRanking(TENANT, UUID.randomUUID(), Instant.EPOCH, Instant.now().plusSeconds(5), 10).collectList().block()).isEmpty();
    }

    @Test
    @DisplayName("D-320: a courier held out by a sanction is not ranked, and the ranks stay consecutive")
    void heldCourierIsNotRanked() {
        ZoneChallenge c = challenge(3, 0);
        reputation.onDelivered(TENANT, delivered(DESTINATION)).block();
        assertThat(reputation.challengeRanking(TENANT, c.getId(), 10).collectList().block()).hasSize(1);

        courier.hideByStanding(true);
        assertThat(reputation.challengeRanking(TENANT, c.getId(), 10).collectList().block()).isEmpty();
        assertThat(reputation.zoneRanking(TENANT, zone.getId(), Instant.EPOCH, Instant.now().plusSeconds(5), 10).collectList().block()).isEmpty();

        courier.hideByStanding(false);
        var back = reputation.challengeRanking(TENANT, c.getId(), 10).collectList().block();
        assertThat(back).hasSize(1);
        assertThat(back.get(0).rank()).isEqualTo(1);
    }

    @Test
    @DisplayName("a challenge needs a known zone and sensible numbers; cancelling stops it")
    void challengeRules() {
        Instant now = Instant.now();
        StepVerifier.create(reputation.createChallenge(TENANT, UUID.randomUUID(), "x", null, 1, 1, now, now.plusSeconds(60), UUID.randomUUID()))
                .expectError(ChallengeException.class).verify();
        for (Runnable bad : List.<Runnable>of(
                () -> ZoneChallenge.create(TENANT, ZONE_ID, " ", null, 1, 1, now, now.plusSeconds(60), UUID.randomUUID(), now),
                () -> ZoneChallenge.create(TENANT, ZONE_ID, "t", null, 0, 1, now, now.plusSeconds(60), UUID.randomUUID(), now),
                () -> ZoneChallenge.create(TENANT, ZONE_ID, "t", null, 1, 5000, now, now.plusSeconds(60), UUID.randomUUID(), now),
                () -> ZoneChallenge.create(TENANT, ZONE_ID, "t", null, 1, 1, now, now.minusSeconds(5), UUID.randomUUID(), now),
                () -> ZoneChallenge.create(TENANT, ZONE_ID, "t", null, 1, 1, now, now.plus(Duration.ofDays(400)), UUID.randomUUID(), now),
                () -> ZoneChallenge.create(TENANT, ZONE_ID, "t", null, 1, 1, now.minusSeconds(120), now.minusSeconds(60), UUID.randomUUID(), now))) {
            assertThatThrownBy(bad::run).isInstanceOf(ChallengeException.class);
        }
        ZoneChallenge c = challenge(1, 5);
        assertThat(reputation.openChallenges(TENANT, zone.getId(), 10).collectList().block()).hasSize(1);
        assertThat(reputation.cancelChallenge(TENANT, c.getId()).block().isCancelled()).isTrue();
        assertThat(reputation.openChallenges(TENANT, zone.getId(), 10).collectList().block()).isEmpty();
        reputation.onDelivered(TENANT, delivered(DESTINATION)).block();
        assertThat(completions).isEmpty();
        StepVerifier.create(reputation.cancelChallenge(TENANT, UUID.randomUUID())).expectErrorSatisfies(e -> assertThat(e).isInstanceOf(ChallengeException.class).hasMessageStartingWith("Challenge not found")).verify();
    }

    // ── proximity ───────────────────────────────────────────────────────

    private UUID carried() {
        UUID id = UUID.randomUUID();
        factsByDelivery.put(id, new DeliveryFacts(id, courierActor, UUID.randomUUID(), DESTINATION, false, true));
        return id;
    }

    @Test
    @DisplayName("the sender is warned once at 500 m and once at 150 m, never twice, and never when the courier is far")
    void proximityAlerts() {
        UUID id = carried();
        UUID sender = factsByDelivery.get(id).senderId();
        // 0.001 degree of latitude is about 111 m
        proximity.onCourierPosition(TENANT, id, GeoPoint.of(3.8480 + 0.02, 11.5021)).block();
        assertThat(notifications).isEmpty();
        proximity.onCourierPosition(TENANT, id, GeoPoint.of(3.8480 + 0.004, 11.5021)).block();
        proximity.onCourierPosition(TENANT, id, GeoPoint.of(3.8480 + 0.003, 11.5021)).block();
        assertThat(notifications).containsExactly(sender + ":" + ILinkNotifier.COURIER_NEAR);
        proximity.onCourierPosition(TENANT, id, GeoPoint.of(3.8480 + 0.001, 11.5021)).block();
        proximity.onCourierPosition(TENANT, id, GeoPoint.of(3.8480 + 0.0005, 11.5021)).block();
        assertThat(notifications).containsExactly(sender + ":" + ILinkNotifier.COURIER_NEAR, sender + ":" + ILinkNotifier.COURIER_ARRIVING);
    }

    @Test
    @DisplayName("no alert for a parcel the courier does not carry yet, or without a sender or an address")
    void proximityIgnored() {
        UUID notCarried = UUID.randomUUID();
        factsByDelivery.put(notCarried, new DeliveryFacts(notCarried, courierActor, UUID.randomUUID(), DESTINATION, false, false));
        proximity.onCourierPosition(TENANT, notCarried, DESTINATION).block();
        UUID noSender = UUID.randomUUID();
        factsByDelivery.put(noSender, new DeliveryFacts(noSender, courierActor, null, DESTINATION, false, true));
        proximity.onCourierPosition(TENANT, noSender, DESTINATION).block();
        proximity.onCourierPosition(TENANT, UUID.randomUUID(), DESTINATION).block();
        assertThat(notifications).isEmpty();
    }

    // ── relay-point presence ────────────────────────────────────────────

    @Test
    @DisplayName("entering a relay point records the presence and reminds the giver to confirm the deposit; leaving ends it")
    void hubPresenceAndPoolingReminders() {
        UUID hub = UUID.randomUUID();
        UUID giver = UUID.randomUUID();
        UUID taker = UUID.randomUUID();
        var plan = PoolingPlanner.evaluate(PoolingPolicy.defaults(BigDecimal.TEN), GeoPoint.of(3.90, 11.50), GeoPoint.of(3.80, 11.50),
                GeoPoint.of(3.86, 11.50), GeoPoint.of(3.78, 11.50), GeoPoint.of(3.85, 11.50)).orElseThrow();
        PoolingSuggestion s = PoolingSuggestion.suggest(TENANT, UUID.randomUUID(), giver, taker, UUID.randomUUID(), hub, "Relais",
                GeoPoint.of(3.85, 11.50), plan, PoolingPolicy.defaults(BigDecimal.TEN), Instant.now());
        poolingBook.add(s);

        proximity.onHubCrossing(TENANT, hub, giver, true).block();
        assertThat(presence).containsKey(giver);
        assertThat(notifications).isEmpty(); // still only suggested

        s.answerBy(giver, true, Instant.now());
        s.answerBy(taker, true, Instant.now());
        proximity.onHubCrossing(TENANT, hub, taker, true).block();
        assertThat(notifications).isEmpty(); // accepted, nothing deposited: the taker has nothing to collect yet
        proximity.onHubCrossing(TENANT, hub, giver, true).block();
        assertThat(notifications).containsExactly(giver + ":" + ILinkNotifier.POOLING_CONFIRM_DEPOSIT);

        s.markDeposited(giver, Instant.now());
        proximity.onHubCrossing(TENANT, hub, taker, true).block();
        assertThat(notifications).contains(taker + ":" + ILinkNotifier.POOLING_PARCEL_WAITING);
        assertThat(proximity.presentAt(TENANT, hub).collectList().block()).hasSize(2);

        proximity.onHubCrossing(TENANT, hub, giver, false).block();
        assertThat(presence).doesNotContainKey(giver);
        proximity.onHubCrossing(TENANT, UUID.randomUUID(), taker, true).block(); // another relay point: no reminder
        assertThat(notifications).hasSize(2);
    }
}
