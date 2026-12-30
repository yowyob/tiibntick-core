package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.NetworkNodeProjectionUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryDaoZonesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkTileEventPublisher;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkAlertRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import com.yowyob.tiibntick.core.linkback.domain.exception.NetworkAlertDomainException;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertSeverity;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertType;
import com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Link rights: who may change a node or an alert")
class NetworkRightsServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private final Map<UUID, NetworkNode> nodes = new HashMap<>();
    private final Map<UUID, NetworkAlert> alerts = new HashMap<>();
    private final Set<String> confirmations = new HashSet<>();
    private final java.util.List<String> standingCalls = new java.util.ArrayList<>();
    private NetworkNodeApplicationService nodeService;
    private NetworkAlertApplicationService alertService;
    private ILinkTileEventPublisher tiles;
    private InMemoryStandingHold holds;

    @BeforeEach
    void setUp() {
        tiles = mock(ILinkTileEventPublisher.class);
        when(tiles.publishNodeMoved(any())).thenReturn(Mono.empty());
        when(tiles.publishAlertReported(any())).thenReturn(Mono.empty());
        when(tiles.publishAlertResolved(any())).thenReturn(Mono.empty());
        NetworkNodeRepository nodeRepo = new NetworkNodeRepository() {
            @Override public Mono<NetworkNode> save(NetworkNode n) { nodes.put(n.getId(), n); return Mono.just(n); }
            @Override public Mono<NetworkNode> findById(UUID t, UUID id) { return Mono.justOrEmpty(nodes.get(id)); }
            @Override public Mono<NetworkNode> findByRefId(UUID t, UUID r) { return Flux.fromIterable(nodes.values()).filter(n -> n.getRefId().equals(r)).next(); }
            @Override public Flux<NetworkNode> findByRefIds(UUID t, Collection<UUID> ids) { return Flux.fromIterable(nodes.values()).filter(n -> ids.contains(n.getRefId())); }
            @Override public Flux<NetworkNode> findWithinBoundingBox(UUID t, double a, double b, double c, double d) { return Flux.fromIterable(nodes.values()); }
            @Override public Flux<NetworkNode> findMembersWithinBoundingBox(UUID t, com.yowyob.tiibntick.core.linkback.domain.model.KernelScope s, UUID c, double a, double b, double d, double e) { return Flux.fromIterable(nodes.values()).filter(n -> n.getLastKnownLocation() != null && n.isInKernelContext(s, c)); }
            @Override public Flux<NetworkNode> findTopRanked(UUID t, int l) { return Flux.fromIterable(nodes.values()); }
            @Override public Flux<NetworkNode> findAllByRefId(UUID r) { return Flux.fromIterable(nodes.values()).filter(n -> n.getRefId().equals(r)); }
            @Override public Mono<Integer> deactivateExpiredBeacons(Instant now) { return Mono.just(0); }
            @Override public Mono<Long> setHiddenByStanding(UUID refId, boolean hidden) { standingCalls.add(refId + "=" + hidden); return Mono.just(1L); }
            @Override public Flux<NetworkNode> searchByText(UUID t, String p, Collection<String> r, int l) { return Flux.empty(); }
        };
        NetworkNodeProjectionUseCase projection = mock(NetworkNodeProjectionUseCase.class);
        when(projection.ensureHubsReconciled(any())).thenReturn(Mono.empty());
        QueryDaoZonesUseCase zones = mock(QueryDaoZonesUseCase.class);
        when(zones.findContaining(any(), any())).thenReturn(Flux.empty());
        nodeService = new NetworkNodeApplicationService(nodeRepo, zones, tiles, projection);

        NetworkAlertRepository alertRepo = new NetworkAlertRepository() {
            @Override public Mono<NetworkAlert> save(NetworkAlert a) { alerts.put(a.getId(), a); return Mono.just(a); }
            @Override public Mono<NetworkAlert> findById(UUID t, UUID id) { return Mono.justOrEmpty(alerts.get(id)); }
            @Override public Flux<NetworkAlert> findActiveByTenant(UUID t) { return Flux.fromIterable(alerts.values()); }
            @Override public Flux<NetworkAlert> findActiveWithinBoundingBox(UUID t, double a, double b, double c, double d) { return Flux.fromIterable(alerts.values()); }
            @Override public Flux<NetworkAlert> findActiveByReporter(UUID r) { return Flux.fromIterable(alerts.values()).filter(a -> a.getReporterId().equals(r) && a.getStatus() == AlertStatus.ACTIVE); }
            @Override public Mono<Boolean> addConfirmation(UUID t, UUID alertId, UUID actor) { return Mono.just(confirmations.add(alertId + ":" + actor)); }
            @Override public Flux<NetworkAlert> findActiveDueForExpiry(Instant now) {
                return Flux.fromIterable(alerts.values()).filter(a -> a.getStatus() == AlertStatus.ACTIVE && a.isExpiredAt(now));
            }
        };
        com.yowyob.tiibntick.core.linkback.application.port.in.AwardNodeReputationUseCase reputation = nodeService;
        holds = new InMemoryStandingHold();
        alertService = new NetworkAlertApplicationService(alertRepo, reputation, tiles, holds);
    }

    private NetworkNode ownedNode(UUID actor) {
        NetworkNode node = NetworkNode.register(TENANT, NodeRefType.DELIVERER, actor, null, null, null, null);
        nodes.put(node.getId(), node);
        return node;
    }

    @Test
    @DisplayName("only the owner changes a node's status, position or beacon; anybody else gets 403, nothing changes")
    void ownershipIsEnforced() {
        UUID owner = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        NetworkNode node = ownedNode(owner);

        StepVerifier.create(nodeService.updateStatus(TENANT, stranger, node.getId(), NodeStatus.ONLINE))
                .expectError(LinkAccessDeniedException.class).verify();
        StepVerifier.create(nodeService.updateLocation(TENANT, stranger, node.getId(), GeoPoint.of(3, 11), null, 0))
                .expectError(LinkAccessDeniedException.class).verify();
        StepVerifier.create(nodeService.activate(TENANT, stranger, node.getId(), "hi", 1.0, Duration.ofMinutes(5)))
                .expectError(LinkAccessDeniedException.class).verify();
        StepVerifier.create(nodeService.deactivate(TENANT, stranger, node.getId()))
                .expectError(LinkAccessDeniedException.class).verify();
        assertThat(node.getStatus()).isEqualTo(NodeStatus.OFFLINE);

        StepVerifier.create(nodeService.updateStatus(TENANT, owner, node.getId(), NodeStatus.ONLINE))
                .assertNext(n -> assertThat(n.getStatus()).isEqualTo(NodeStatus.ONLINE)).verifyComplete();
    }

    @Test
    @DisplayName("a node a viewer may not see answers exactly like a node that does not exist")
    void readsGoThroughTheViewerRights() {
        UUID owner = UUID.randomUUID();
        NetworkNode node = NetworkNode.project(TENANT, NodeRefType.DELIVERER, owner, null, GeoPoint.of(3.8667, 11.5166),
                NodeStatus.ONLINE, null);
        nodes.put(node.getId(), node);
        NodeViewer other = NodeViewer.of(UUID.randomUUID());

        StepVerifier.create(nodeService.findById(TENANT, node.getId(), other)).verifyComplete();
        StepVerifier.create(nodeService.findByRefId(TENANT, owner, NodeViewer.visitor())).verifyComplete();
        StepVerifier.create(nodeService.findWithinBoundingBox(TENANT, 3, 11, 4, 12, other)).verifyComplete();
        StepVerifier.create(nodeService.findById(TENANT, node.getId(), NodeViewer.of(owner))).expectNextCount(1).verifyComplete();

        StepVerifier.create(nodeService.setLocationSharing(TENANT, owner, LocationSharing.APPROXIMATE)).expectNextCount(1).verifyComplete();
        StepVerifier.create(nodeService.findById(TENANT, node.getId(), other))
                .assertNext(n -> assertThat(n.getLastKnownLocation()).isNotEqualTo(GeoPoint.of(3.8667, 11.5166))).verifyComplete();
    }

    @Test
    @DisplayName("colleagues of one Kernel context see each other exactly, even with sharing OFF; nobody sees another context (D-255)")
    void kernelContextMembersSeeEachOther() {
        UUID org = UUID.randomUUID();
        UUID agency = UUID.randomUUID();
        UUID colleague = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        GeoPoint exact = GeoPoint.of(3.866712, 11.516634);
        for (UUID actor : new UUID[] {colleague, stranger}) {
            NetworkNode n = NetworkNode.project(TENANT, NodeRefType.DELIVERER, actor, null, exact, NodeStatus.ONLINE, null);
            nodes.put(n.getId(), n);
        }
        StepVerifier.create(nodeService.claimKernelContext(TENANT, colleague, org, agency)).verifyComplete();
        StepVerifier.create(nodeService.claimKernelContext(TENANT, stranger, UUID.randomUUID(), null)).verifyComplete();
        // a person with no node yet, or a session with no context: nothing to claim, no error
        StepVerifier.create(nodeService.claimKernelContext(TENANT, UUID.randomUUID(), org, agency)).verifyComplete();
        StepVerifier.create(nodeService.claimKernelContext(TENANT, colleague, null, null)).verifyComplete();

        StepVerifier.create(nodeService.membersWithinBoundingBox(TENANT,
                        com.yowyob.tiibntick.core.linkback.domain.model.KernelScope.AGENCY, agency, 3, 11, 4, 12))
                .assertNext(n -> {
                    assertThat(n.getRefId()).isEqualTo(colleague);
                    assertThat(n.getLastKnownLocation()).isEqualTo(exact);
                }).verifyComplete();
        StepVerifier.create(nodeService.membersWithinBoundingBox(TENANT,
                        com.yowyob.tiibntick.core.linkback.domain.model.KernelScope.ORGANIZATION, null, 3, 11, 4, 12))
                .verifyComplete();
        // moderation still wins over membership
        nodes.values().stream().filter(n -> n.getRefId().equals(colleague)).findFirst().orElseThrow().hideByAdmin(true);
        StepVerifier.create(nodeService.membersWithinBoundingBox(TENANT,
                        com.yowyob.tiibntick.core.linkback.domain.model.KernelScope.ORGANIZATION, org, 3, 11, 4, 12))
                .verifyComplete();
    }

    @Test
    @DisplayName("choosing a sharing mode without having a node says what to do first")
    void sharingNeedsANode() {
        StepVerifier.create(nodeService.setLocationSharing(TENANT, UUID.randomUUID(), LocationSharing.EXACT))
                .expectErrorMatches(e -> e.getMessage().contains("no node")).verify();
    }

    @Test
    @DisplayName("an administrator hides a node and shows it again")
    void moderationOfNodes() {
        NetworkNode node = ownedNode(UUID.randomUUID());
        assertThat(nodeService.setHiddenByAdmin(TENANT, node.getId(), true).block().isHiddenByAdmin()).isTrue();
        assertThat(nodeService.setHiddenByAdmin(TENANT, node.getId(), false).block().isHiddenByAdmin()).isFalse();
    }

    private NetworkAlert reported(UUID reporter) {
        NetworkAlert a = NetworkAlert.report(TENANT, reporter, AlertType.POTHOLE, "d", GeoPoint.of(3.8, 11.5), AlertSeverity.LOW);
        alerts.put(a.getId(), a);
        return a;
    }

    @Test
    @DisplayName("one confirmation per person: the second is refused and the count stays")
    void oneConfirmationPerPerson() {
        NetworkAlert a = reported(UUID.randomUUID());
        UUID neighbour = UUID.randomUUID();
        StepVerifier.create(alertService.confirm(TENANT, neighbour, a.getId())).expectNextCount(1).verifyComplete();
        StepVerifier.create(alertService.confirm(TENANT, neighbour, a.getId()))
                .expectErrorMatches(e -> e instanceof NetworkAlertDomainException && e.getMessage().contains("already")).verify();
        assertThat(a.getConfirmCount()).isEqualTo(1);
        StepVerifier.create(alertService.confirm(TENANT, UUID.randomUUID(), a.getId())).expectNextCount(1).verifyComplete();
        assertThat(a.getConfirmCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("the reporter cannot confirm, and nothing is recorded when the confirmation is refused")
    void reporterConfirmationRecordsNothing() {
        UUID reporter = UUID.randomUUID();
        NetworkAlert a = reported(reporter);
        StepVerifier.create(alertService.confirm(TENANT, reporter, a.getId())).expectError(NetworkAlertDomainException.class).verify();
        assertThat(confirmations).isEmpty();
    }

    @Test
    @DisplayName("only the reporter closes an alert; an administrator archives it with a reason and the map is told")
    void closingAndModeration() {
        UUID reporter = UUID.randomUUID();
        NetworkAlert a = reported(reporter);
        StepVerifier.create(alertService.resolve(TENANT, UUID.randomUUID(), a.getId())).expectError(LinkAccessDeniedException.class).verify();
        StepVerifier.create(alertService.archive(TENANT, UUID.randomUUID(), a.getId(), "spam"))
                .assertNext(x -> assertThat(x.getStatus()).isEqualTo(AlertStatus.ARCHIVED)).verifyComplete();
        verify(tiles).publishAlertResolved(a);
    }

    @Test
    @DisplayName("the sweep expires only the active alerts whose lifetime is over")
    void sweepExpiresDueAlerts() {
        NetworkAlert old = reported(UUID.randomUUID());
        NetworkAlert fresh = reported(UUID.randomUUID());
        Instant inThreeHours = Instant.now().plus(Duration.ofHours(3));
        NetworkAlert jam = NetworkAlert.report(TENANT, UUID.randomUUID(), AlertType.TRAFFIC_JAM, "d", GeoPoint.of(3.8, 11.5), AlertSeverity.LOW);
        alerts.put(jam.getId(), jam);

        StepVerifier.create(alertService.expireDueAlerts(inThreeHours)).expectNext(1L).verifyComplete();
        assertThat(jam.getStatus()).isEqualTo(AlertStatus.EXPIRED);
        assertThat(old.getStatus()).isEqualTo(AlertStatus.ACTIVE);
        assertThat(fresh.getStatus()).isEqualTo(AlertStatus.ACTIVE);
        StepVerifier.create(alertService.expireDueAlerts(inThreeHours)).expectNext(0L).verifyComplete();
    }

    @Test
    @DisplayName("D-320: an alert of a person held out by a sanction cannot be confirmed (it reads as missing), until the hold is lifted")
    void alertOfAHeldReporterIsMasked() {
        UUID reporter = UUID.randomUUID();
        NetworkAlert a = reported(reporter);
        holds.hold(reporter, "SUSPENDED").block();
        StepVerifier.create(alertService.confirm(TENANT, UUID.randomUUID(), a.getId()))
                .expectErrorSatisfies(e -> assertThat(e).isInstanceOf(NetworkAlertDomainException.class).hasMessageStartingWith("Alert not found")).verify();
        holds.release(reporter).block();
        StepVerifier.create(alertService.confirm(TENANT, UUID.randomUUID(), a.getId())).expectNextCount(1).verifyComplete();
    }
}
