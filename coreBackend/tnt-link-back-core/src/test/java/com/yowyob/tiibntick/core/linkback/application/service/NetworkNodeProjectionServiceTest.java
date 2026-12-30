package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkTileEventPublisher;
import com.yowyob.tiibntick.core.linkback.application.port.out.LinkHubSource;
import com.yowyob.tiibntick.core.linkback.application.port.out.LinkHubSource.HubView;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Link network projection (D-239)")
class NetworkNodeProjectionServiceTest {

    private static final UUID TENANT = UUID.randomUUID();

    private final Map<UUID, NetworkNode> store = new HashMap<>();
    private NetworkNodeRepository repository;
    private ILinkTileEventPublisher tiles;
    private StubHubSource hubs;
    private NetworkNodeProjectionService service;
    private java.util.List<UUID> geofenced;

    @BeforeEach
    void setUp() {
        repository = new NetworkNodeRepository() {
            @Override public Mono<NetworkNode> save(NetworkNode node) { store.put(node.getId(), node); return Mono.just(node); }
            @Override public Mono<NetworkNode> findById(UUID t, UUID id) { return Mono.justOrEmpty(store.get(id)); }
            @Override public Mono<NetworkNode> findByRefId(UUID t, UUID refId) {
                return Flux.fromIterable(store.values()).filter(n -> n.getRefId().equals(refId)).next();
            }
            @Override public Flux<NetworkNode> findByRefIds(UUID t, Collection<UUID> ids) {
                return Flux.fromIterable(store.values()).filter(n -> ids.contains(n.getRefId()));
            }
            @Override public Flux<NetworkNode> findWithinBoundingBox(UUID t, double a, double b, double c, double d) { return Flux.fromIterable(store.values()); }
            @Override public Flux<NetworkNode> findMembersWithinBoundingBox(UUID t, com.yowyob.tiibntick.core.linkback.domain.model.KernelScope s, UUID c, double a, double b, double d, double e) { return Flux.empty(); }
            @Override public Flux<NetworkNode> findTopRanked(UUID t, int limit) { return Flux.fromIterable(store.values()); }
            @Override public Flux<NetworkNode> findAllByRefId(UUID refId) { return Flux.fromIterable(store.values()).filter(n -> n.getRefId().equals(refId)); }
            @Override public Mono<Integer> deactivateExpiredBeacons(Instant now) { return Mono.just(0); }
            @Override public Mono<Long> setHiddenByStanding(UUID refId, boolean hidden) { return Mono.just(0L); }
            @Override public Flux<NetworkNode> searchByText(UUID t, String p, Collection<String> r, int l) { return Flux.empty(); }
        };
        tiles = mock(ILinkTileEventPublisher.class);
        when(tiles.publishNodeMoved(any())).thenReturn(Mono.empty());
        hubs = new StubHubSource();
        geofenced = new java.util.ArrayList<>();
        service = new NetworkNodeProjectionService(repository, hubs, tiles,
                (tenant, hubId, name, center) -> { geofenced.add(hubId); return Mono.empty(); });
    }

    @Test
    @DisplayName("the first position of an actor makes its node appear, online and marked as projected")
    void firstPositionCreatesNode() {
        UUID actor = UUID.randomUUID();
        StepVerifier.create(service.projectActorPosition(TENANT, actor, NodeRefType.DELIVERER,
                        GeoPoint.of(3.85, 11.5), Instant.now()))
                .assertNext(node -> {
                    assertThat(node.getRefId()).isEqualTo(actor);
                    assertThat(node.isProjected()).isTrue();
                    assertThat(node.getStatus()).isEqualTo(NodeStatus.ONLINE);
                    assertThat(node.getLastKnownLocation().latitude()).isEqualTo(3.85);
                })
                .verifyComplete();
        assertThat(store).hasSize(1);
        // Nobody shares by default: nothing is announced on the live map.
        verify(tiles, org.mockito.Mockito.never()).publishNodeMoved(any());
    }

    @Test
    @DisplayName("once a person shares their position, their moves are announced on the live map")
    void sharedMovesAreAnnounced() {
        UUID actor = UUID.randomUUID();
        service.projectActorPosition(TENANT, actor, NodeRefType.DELIVERER, GeoPoint.of(3.85, 11.5), Instant.now()).block();
        store.values().iterator().next().shareLocation(com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing.APPROXIMATE);
        service.projectActorPosition(TENANT, actor, NodeRefType.DELIVERER, GeoPoint.of(3.90, 11.6), Instant.now()).block();
        verify(tiles).publishNodeMoved(any());
    }

    @Test
    @DisplayName("a second position moves the same node instead of creating another (idempotent)")
    void secondPositionMovesTheSameNode() {
        UUID actor = UUID.randomUUID();
        service.projectActorPosition(TENANT, actor, NodeRefType.FREELANCER, GeoPoint.of(3.85, 11.5), Instant.now()).block();
        NetworkNode moved = service.projectActorPosition(TENANT, actor, NodeRefType.FREELANCER,
                GeoPoint.of(3.90, 11.6), Instant.now()).block();
        assertThat(store).hasSize(1);
        assertThat(moved.getLastKnownLocation().latitude()).isEqualTo(3.90);
    }

    @Test
    @DisplayName("a node registered by hand is reused, not duplicated")
    void handRegisteredNodeIsReused() {
        UUID actor = UUID.randomUUID();
        NetworkNode manual = NetworkNode.register(TENANT, NodeRefType.DELIVERER, actor, "x", null, null, null);
        store.put(manual.getId(), manual);
        NetworkNode result = service.projectActorPosition(TENANT, actor, NodeRefType.DELIVERER,
                GeoPoint.of(3.85, 11.5), Instant.now()).block();
        assertThat(store).hasSize(1);
        assertThat(result.getId()).isEqualTo(manual.getId());
        assertThat(result.isProjected()).isFalse();
        assertThat(result.getLastSeenAt()).isNotNull();
    }

    @Test
    @DisplayName("a GPS fix moves an existing node, busy on a mission and online otherwise; an unknown actor is left alone")
    void gpsFixMovesExistingNodeOnly() {
        UUID actor = UUID.randomUUID();
        StepVerifier.create(service.projectGpsFix(TENANT, actor, GeoPoint.of(3.9, 11.6), 90.0, true, Instant.now()))
                .verifyComplete();
        assertThat(store).isEmpty();
        service.projectActorPosition(TENANT, actor, NodeRefType.DELIVERER, GeoPoint.of(3.85, 11.5), Instant.now()).block();
        NetworkNode busy = service.projectGpsFix(TENANT, actor, GeoPoint.of(3.9, 11.6), 90.0, true, Instant.now()).block();
        assertThat(busy.getStatus()).isEqualTo(NodeStatus.BUSY);
        assertThat(busy.getHeading()).isEqualTo(90.0);
        assertThat(busy.getLastKnownLocation().longitude()).isEqualTo(11.6);
        NetworkNode free = service.projectGpsFix(TENANT, actor, GeoPoint.of(3.91, 11.61), null, false, Instant.now()).block();
        assertThat(free.getStatus()).isEqualTo(NodeStatus.ONLINE);
        assertThat(free.getHeading()).isEqualTo(90.0);
    }

    @Test
    @DisplayName("a suspended actor leaves the network, and comes back when active again")
    void suspendedActorGoesOffline() {
        UUID actor = UUID.randomUUID();
        service.projectActorPosition(TENANT, actor, NodeRefType.DELIVERER, GeoPoint.of(3.85, 11.5), Instant.now()).block();
        assertThat(service.projectActorOperational(TENANT, actor, false).block().getStatus()).isEqualTo(NodeStatus.OFFLINE);
        assertThat(service.projectActorOperational(TENANT, actor, true).block().getStatus()).isEqualTo(NodeStatus.ONLINE);
    }

    @Test
    @DisplayName("a status change for an actor with no node does nothing")
    void statusOfUnknownActor() {
        StepVerifier.create(service.projectActorOperational(TENANT, UUID.randomUUID(), false)).verifyComplete();
        assertThat(store).isEmpty();
    }

    @Test
    @DisplayName("a relay hub becomes a fixed node with its name, and follows its state")
    void hubIsProjectedAndFollowsState() {
        UUID hub = UUID.randomUUID();
        NetworkNode created = service.projectHub(TENANT, hub, NodeRefType.RELAY_POINT, "Relais Bastos",
                GeoPoint.of(3.89, 11.52), NodeStatus.ONLINE, 40).block();
        assertThat(created.getDisplayName()).isEqualTo("Relais Bastos");
        assertThat(created.getDeclaredCapacityParcels()).isEqualTo(40);
        NetworkNode closed = service.projectHub(TENANT, hub, NodeRefType.RELAY_POINT, "Relais Bastos",
                GeoPoint.of(3.89, 11.52), NodeStatus.OFFLINE, 40).block();
        assertThat(closed.getId()).isEqualTo(created.getId());
        assertThat(closed.effectiveStatus(Instant.now())).isEqualTo(NodeStatus.OFFLINE);
        assertThat(store).hasSize(1);
    }

    @Test
    @DisplayName("reconcile projects every active hub of the tenant, counts them and has the realtime geofence watch each one")
    void reconcileProjectsAllHubs() {
        hubs.views = List.of(
                new HubView(UUID.randomUUID(), NodeRefType.RELAY_POINT, "A", GeoPoint.of(3.1, 11.1), NodeStatus.ONLINE, 10),
                new HubView(UUID.randomUUID(), NodeRefType.AGENCY_HUB, "B", GeoPoint.of(3.2, 11.2), NodeStatus.BUSY, 20));
        StepVerifier.create(service.reconcileHubs(TENANT)).expectNext(2L).verifyComplete();
        assertThat(store.values()).extracting(NetworkNode::getDisplayName).containsExactlyInAnyOrder("A", "B");
        assertThat(geofenced).containsExactlyInAnyOrderElementsOf(hubs.views.stream().map(HubView::hubId).toList());
    }

    @Test
    @DisplayName("hubs are reconciled once per period, not on every map read, and a failure never reaches the caller")
    void ensureHubsReconciledIsThrottledAndSafe() {
        hubs.views = List.of(new HubView(UUID.randomUUID(), NodeRefType.RELAY_POINT, "A", GeoPoint.of(3.1, 11.1), NodeStatus.ONLINE, 10));
        service.ensureHubsReconciled(TENANT).block();
        service.ensureHubsReconciled(TENANT).block();
        assertThat(hubs.calls.get()).isEqualTo(1);

        UUID other = UUID.randomUUID();
        hubs.fail = true;
        StepVerifier.create(service.ensureHubsReconciled(other)).verifyComplete();
        hubs.fail = false;
        service.ensureHubsReconciled(other).block();
        assertThat(hubs.calls.get()).isEqualTo(3);
    }

    @Test
    @DisplayName("a moving node silent for 15 minutes is shown offline; a fixed place keeps its state")
    void staleMovingNodeIsOffline() {
        NetworkNode mover = NetworkNode.project(TENANT, NodeRefType.DELIVERER, UUID.randomUUID(), null,
                GeoPoint.of(3.85, 11.5), NodeStatus.ONLINE, null);
        assertThat(mover.effectiveStatus(Instant.now())).isEqualTo(NodeStatus.ONLINE);
        assertThat(mover.effectiveStatus(Instant.now().plus(NetworkNode.STALE_AFTER).plusSeconds(60)))
                .isEqualTo(NodeStatus.OFFLINE);
        NetworkNode place = NetworkNode.project(TENANT, NodeRefType.RELAY_POINT, UUID.randomUUID(), "R",
                GeoPoint.of(3.85, 11.5), NodeStatus.ONLINE, 10);
        assertThat(place.effectiveStatus(Instant.now().plus(Duration.ofDays(2)))).isEqualTo(NodeStatus.ONLINE);
        NetworkNode never = NetworkNode.register(TENANT, NodeRefType.CLIENT, UUID.randomUUID(), null, null, null, null);
        never.updateStatus(NodeStatus.ONLINE);
        assertThat(never.effectiveStatus(Instant.now())).isEqualTo(NodeStatus.OFFLINE);
    }

    static final class StubHubSource implements LinkHubSource {
        List<HubView> views = List.of();
        boolean fail;
        final AtomicInteger calls = new AtomicInteger();

        @Override public Flux<HubView> findActiveHubs(UUID tenantId) {
            calls.incrementAndGet();
            return fail ? Flux.error(new IllegalStateException("geo down")) : Flux.fromIterable(views);
        }
        @Override public Mono<HubView> findHub(UUID tenantId, UUID hubId) {
            return Flux.fromIterable(views).filter(v -> v.hubId().equals(hubId)).next();
        }
    }
}
