package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkTileEventPublisher;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkAlertRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertSeverity;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertType;
import com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Account standing in Link (D-292, D-320): held out while suspended or banned, back when lifted")
class AccountStandingApplicationServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID OTHER_TENANT = UUID.randomUUID();

    private final Map<UUID, NetworkNode> nodes = new LinkedHashMap<>();
    private final Map<UUID, NetworkAlert> alerts = new LinkedHashMap<>();
    private final List<String> events = new ArrayList<>();
    private boolean tilesFail;
    private InMemoryStandingHold holds;
    private AccountStandingApplicationService service;

    @BeforeEach
    void setUp() {
        NetworkNodeRepository nodeRepo = new NetworkNodeRepository() {
            @Override public Mono<NetworkNode> save(NetworkNode n) { nodes.put(n.getId(), n); return Mono.just(n); }
            @Override public Mono<NetworkNode> findById(UUID t, UUID id) { return Mono.justOrEmpty(nodes.get(id)); }
            @Override public Mono<NetworkNode> findByRefId(UUID t, UUID r) { return Flux.fromIterable(nodes.values()).filter(n -> n.getRefId().equals(r)).next(); }
            @Override public Flux<NetworkNode> findByRefIds(UUID t, Collection<UUID> ids) { return Flux.empty(); }
            @Override public Flux<NetworkNode> findWithinBoundingBox(UUID t, double a, double b, double c, double d) { return Flux.empty(); }
            @Override public Flux<NetworkNode> findMembersWithinBoundingBox(UUID t, com.yowyob.tiibntick.core.linkback.domain.model.KernelScope s, UUID c, double a, double b, double d, double e) { return Flux.empty(); }
            @Override public Flux<NetworkNode> findTopRanked(UUID t, int l) { return Flux.empty(); }
            @Override public Flux<NetworkNode> findAllByRefId(UUID r) { return Flux.fromIterable(new ArrayList<>(nodes.values())).filter(n -> n.getRefId().equals(r)); }
            @Override public Mono<Long> setHiddenByStanding(UUID refId, boolean hidden) {
                // Like the SQL statement: only the nodes whose flag changes are counted.
                long changed = nodes.values().stream().filter(n -> n.getRefId().equals(refId) && n.isHiddenByStanding() != hidden)
                        .peek(n -> n.hideByStanding(hidden)).count();
                return Mono.just(changed);
            }
            @Override public Mono<Integer> deactivateExpiredBeacons(Instant now) { return Mono.just(0); }
            @Override public Flux<NetworkNode> searchByText(UUID t, String p, Collection<String> r, int l) { return Flux.empty(); }
        };
        NetworkAlertRepository alertRepo = new NetworkAlertRepository() {
            @Override public Mono<NetworkAlert> save(NetworkAlert a) { alerts.put(a.getId(), a); return Mono.just(a); }
            @Override public Mono<NetworkAlert> findById(UUID t, UUID id) { return Mono.justOrEmpty(alerts.get(id)); }
            @Override public Flux<NetworkAlert> findActiveByTenant(UUID t) { return Flux.empty(); }
            @Override public Flux<NetworkAlert> findActiveWithinBoundingBox(UUID t, double a, double b, double c, double d) { return Flux.empty(); }
            @Override public Flux<NetworkAlert> findActiveByReporter(UUID r) { return Flux.fromIterable(alerts.values()).filter(a -> a.getReporterId().equals(r) && a.getStatus() == AlertStatus.ACTIVE); }
            @Override public Mono<Boolean> addConfirmation(UUID t, UUID alertId, UUID actor) { return Mono.just(true); }
            @Override public Flux<NetworkAlert> findActiveDueForExpiry(Instant now) { return Flux.empty(); }
        };
        ILinkTileEventPublisher tiles = new ILinkTileEventPublisher() {
            private Mono<Void> record(String what, Object id) {
                events.add(what + ":" + id);
                return tilesFail ? Mono.error(new IllegalStateException("broker down")) : Mono.empty();
            }
            @Override public Mono<Void> publishNodeMoved(NetworkNode node) { return Mono.empty(); }
            @Override public Mono<Void> publishAlertReported(NetworkAlert alert) { return Mono.empty(); }
            @Override public Mono<Void> publishAlertResolved(NetworkAlert alert) { return Mono.empty(); }
            @Override public Mono<Void> publishNodeRemoved(NetworkNode node) { return record("node-removed", node.getId()); }
            @Override public Mono<Void> publishNodeRestored(NetworkNode node) { return record("node-restored", node.getId()); }
            @Override public Mono<Void> publishAlertRemoved(NetworkAlert alert) { return record("alert-removed", alert.getId()); }
            @Override public Mono<Void> publishAlertRestored(NetworkAlert alert) { return record("alert-restored", alert.getId()); }
        };
        holds = new InMemoryStandingHold();
        service = new AccountStandingApplicationService(nodeRepo, alertRepo, holds, tiles);
    }

    private NetworkNode sharingNode(UUID person, UUID tenant) {
        NetworkNode n = NetworkNode.project(tenant, NodeRefType.DELIVERER, person, "Ada", GeoPoint.of(3.85, 11.50), NodeStatus.ONLINE, null);
        n.shareLocation(LocationSharing.EXACT);
        nodes.put(n.getId(), n);
        return n;
    }

    private NetworkAlert activeAlert(UUID reporter) {
        NetworkAlert a = NetworkAlert.report(TENANT, reporter, AlertType.TRAFFIC_JAM, "d", GeoPoint.of(3.8, 11.5), AlertSeverity.LOW);
        alerts.put(a.getId(), a);
        return a;
    }

    @Test
    @DisplayName("a suspension holds the person, flags their nodes in every tenant, and removes node and alert from the open maps")
    void suspensionRemoves() {
        UUID person = UUID.randomUUID();
        NetworkNode a = sharingNode(person, TENANT);
        NetworkNode b = sharingNode(person, OTHER_TENANT);
        NetworkAlert alert = activeAlert(person);

        assertThat(service.applyStanding(person, "SUSPENDED").block()).isEqualTo(2L);

        assertThat(holds.held).containsEntry(person, "SUSPENDED");
        assertThat(a.isHiddenByStanding()).isTrue();
        assertThat(b.isHiddenByStanding()).isTrue();
        assertThat(events).containsExactlyInAnyOrder("node-removed:" + a.getId(), "node-removed:" + b.getId(), "alert-removed:" + alert.getId());
        // masked, not deleted
        assertThat(alerts).containsKey(alert.getId());
        assertThat(alert.getStatus()).isEqualTo(AlertStatus.ACTIVE);
    }

    @Test
    @DisplayName("lifting the sanction gives the nodes and the alerts back, and tells the open maps")
    void liftingRestores() {
        UUID person = UUID.randomUUID();
        NetworkNode a = sharingNode(person, TENANT);
        NetworkAlert alert = activeAlert(person);
        service.applyStanding(person, "BANNED").block();
        events.clear();

        assertThat(service.applyStanding(person, "ACTIVE").block()).isEqualTo(1L);

        assertThat(holds.held).isEmpty();
        assertThat(a.isHiddenByStanding()).isFalse();
        assertThat(events).containsExactlyInAnyOrder("node-restored:" + a.getId(), "alert-restored:" + alert.getId());
    }

    @Test
    @DisplayName("the same standing twice changes and announces nothing more; a ban after a suspension only changes the level")
    void replayIsHarmless() {
        UUID person = UUID.randomUUID();
        sharingNode(person, TENANT);
        service.applyStanding(person, "SUSPENDED").block();
        events.clear();
        assertThat(service.applyStanding(person, "SUSPENDED").block()).isZero();
        assertThat(service.applyStanding(person, "BANNED").block()).isZero();
        assertThat(holds.held).containsEntry(person, "BANNED");
        assertThat(events).as("no second node removal").noneMatch(e -> e.startsWith("node-"));

        service.applyStanding(person, "ACTIVE").block();
        events.clear();
        assertThat(service.applyStanding(person, "ACTIVE").block()).isZero();
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("a restriction holds nothing out; a node nobody could see (sharing off) has no tile event")
    void restrictionAndInvisibleNode() {
        UUID person = UUID.randomUUID();
        NetworkNode shy = NetworkNode.project(TENANT, NodeRefType.DELIVERER, person, "Ada", GeoPoint.of(3.85, 11.5), NodeStatus.ONLINE, null);
        nodes.put(shy.getId(), shy);
        assertThat(service.applyStanding(person, "RESTRICTED").block()).isZero();
        assertThat(holds.held).isEmpty();
        assertThat(shy.isHiddenByStanding()).isFalse();

        assertThat(service.applyStanding(person, "SUSPENDED").block()).isEqualTo(1L);
        assertThat(shy.isHiddenByStanding()).isTrue();
        assertThat(events).as("never on anybody's map: nothing to remove").isEmpty();
        service.applyStanding(person, "ACTIVE").block();
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("a person with no node and no alert is still held; a failing broker never undoes the sanction; bad input is ignored")
    void robustness() {
        UUID person = UUID.randomUUID();
        assertThat(service.applyStanding(person, "BANNED").block()).isZero();
        assertThat(holds.held).containsKey(person);

        UUID other = UUID.randomUUID();
        NetworkNode n = sharingNode(other, TENANT);
        tilesFail = true;
        assertThat(service.applyStanding(other, "SUSPENDED").block()).isEqualTo(1L);
        assertThat(n.isHiddenByStanding()).isTrue();
        assertThat(holds.held).containsKey(other);

        assertThat(service.applyStanding(null, "BANNED").block()).isZero();
        assertThat(service.applyStanding(person, null).block()).isZero();
    }
}
