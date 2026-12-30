package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Who sees what on the Link map (D-241)")
class NodeVisibilityTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final GeoPoint EXACT = GeoPoint.of(3.866712, 11.516634);

    private static NetworkNode person(LocationSharing sharing) {
        NetworkNode node = NetworkNode.project(TENANT, NodeRefType.DELIVERER, UUID.randomUUID(), null, EXACT,
                NodeStatus.ONLINE, null);
        if (sharing != LocationSharing.OFF) {
            node.shareLocation(sharing);
        }
        return node;
    }

    private static NetworkNode place() {
        return NetworkNode.project(TENANT, NodeRefType.RELAY_POINT, UUID.randomUUID(), "Relais", EXACT,
                NodeStatus.ONLINE, 20);
    }

    @Test
    @DisplayName("a person nobody was told about is not shared: hidden from everybody but themselves")
    void offByDefault() {
        NetworkNode node = person(LocationSharing.OFF);
        assertThat(node.getLocationSharing()).isEqualTo(LocationSharing.OFF);
        assertThat(NodeVisibility.forViewer(node, NodeViewer.visitor())).isEmpty();
        assertThat(NodeVisibility.forViewer(node, NodeViewer.of(UUID.randomUUID()))).isEmpty();
        assertThat(NodeVisibility.forViewer(node, NodeViewer.of(node.getRefId()))).containsSame(node);
    }

    @Test
    @DisplayName("a place of the catalogue is public and exact, for a visitor too")
    void fixedPlacesAreExact() {
        NetworkNode relay = place();
        assertThat(NodeVisibility.forViewer(relay, NodeViewer.visitor()).orElseThrow().getLastKnownLocation()).isEqualTo(EXACT);
        assertThat(NodeVisibility.forViewer(relay, NodeViewer.of(UUID.randomUUID())).orElseThrow().getLastKnownLocation()).isEqualTo(EXACT);
    }

    @Test
    @DisplayName("approximate sharing: a connected viewer gets a ~300 m grid, a visitor a ~1 km grid, never the exact point")
    void approximateSharing() {
        NetworkNode node = person(LocationSharing.APPROXIMATE);
        GeoPoint connected = NodeVisibility.forViewer(node, NodeViewer.of(UUID.randomUUID())).orElseThrow().getLastKnownLocation();
        GeoPoint visitor = NodeVisibility.forViewer(node, NodeViewer.visitor()).orElseThrow().getLastKnownLocation();
        assertThat(connected).isNotEqualTo(EXACT);
        assertThat(visitor).isNotEqualTo(EXACT);
        assertThat(connected.haversineDistanceTo(EXACT)).isLessThan(0.3);
        assertThat(visitor.haversineDistanceTo(EXACT)).isLessThan(1.0);
        assertThat(visitor).isNotEqualTo(connected);
    }

    @Test
    @DisplayName("exact sharing: connected viewers see the exact point, a visitor still only a rounded one")
    void exactSharing() {
        NetworkNode node = person(LocationSharing.EXACT);
        assertThat(NodeVisibility.forViewer(node, NodeViewer.of(UUID.randomUUID())).orElseThrow().getLastKnownLocation()).isEqualTo(EXACT);
        assertThat(NodeVisibility.forViewer(node, NodeViewer.visitor()).orElseThrow().getLastKnownLocation()).isNotEqualTo(EXACT);
    }

    @Test
    @DisplayName("the heading leaves with the precision: a blurred node has none")
    void headingIsDroppedWhenBlurred() {
        NetworkNode node = person(LocationSharing.APPROXIMATE);
        node.markSeen(EXACT, 135.0, java.time.Instant.now());
        assertThat(NodeVisibility.forViewer(node, NodeViewer.of(UUID.randomUUID())).orElseThrow().getHeading()).isNull();
        assertThat(node.getHeading()).isEqualTo(135.0);
    }

    @Test
    @DisplayName("blurring is a snap to a grid: two nearby positions become the same point, so movement inside a cell is invisible")
    void blurSnapsToGrid() {
        GeoPoint a = NodeVisibility.blur(GeoPoint.of(3.8661, 11.5161), NodeVisibility.APPROXIMATE_GRID_DEGREES);
        GeoPoint b = NodeVisibility.blur(GeoPoint.of(3.8669, 11.5169), NodeVisibility.APPROXIMATE_GRID_DEGREES);
        assertThat(a).isEqualTo(b);
        GeoPoint far = NodeVisibility.blur(GeoPoint.of(3.9, 11.6), NodeVisibility.APPROXIMATE_GRID_DEGREES);
        assertThat(far).isNotEqualTo(a);
    }

    @Test
    @DisplayName("LA-3: a person whose account is suspended or banned disappears from everybody else, not from themselves, members included")
    void standingHidesTheNode() {
        NetworkNode node = person(LocationSharing.EXACT);
        node.hideByStanding(true);
        assertThat(NodeVisibility.forViewer(node, NodeViewer.of(UUID.randomUUID()))).isEmpty();
        assertThat(NodeVisibility.forViewer(node, NodeViewer.visitor())).isEmpty();
        assertThat(NodeVisibility.forMember(node)).isEmpty();
        assertThat(NodeVisibility.forViewer(node, NodeViewer.of(node.getRefId()))).isPresent();
        assertThat(node.isOnTheMapForOthers()).isFalse();

        node.hideByStanding(false);
        assertThat(NodeVisibility.forViewer(node, NodeViewer.of(UUID.randomUUID()))).isPresent();
        assertThat(NodeVisibility.forMember(node)).isPresent();
        assertThat(node.isOnTheMapForOthers()).isTrue();
    }

    @Test
    @DisplayName("LA-3: lifting a sanction does not show again a node an administrator hid by moderation")
    void moderationOutlivesTheLifting() {
        NetworkNode node = person(LocationSharing.EXACT);
        node.hideByAdmin(true);
        node.hideByStanding(true);
        node.hideByStanding(false);
        assertThat(NodeVisibility.forViewer(node, NodeViewer.of(UUID.randomUUID()))).isEmpty();
    }

    @Test
    @DisplayName("a node hidden by an administrator disappears for everybody except its owner")
    void moderationHidesNodes() {
        NetworkNode node = person(LocationSharing.EXACT);
        node.hideByAdmin(true);
        assertThat(NodeVisibility.forViewer(node, NodeViewer.of(UUID.randomUUID()))).isEmpty();
        assertThat(NodeVisibility.forViewer(node, NodeViewer.visitor())).isEmpty();
        assertThat(NodeVisibility.forViewer(node, NodeViewer.of(node.getRefId()))).isPresent();
        NetworkNode relay = place();
        relay.hideByAdmin(true);
        assertThat(NodeVisibility.forViewer(relay, NodeViewer.visitor())).isEmpty();
        assertThat(relay.isOnTheMapForOthers()).isFalse();
    }

    @Test
    @DisplayName("a hand-registered node is on the map approximately; a fixed place has no position to hide")
    void registrationAndPlaces() {
        NetworkNode registered = NetworkNode.register(TENANT, NodeRefType.FREELANCER, UUID.randomUUID(), null, null, null, null);
        assertThat(registered.getLocationSharing()).isEqualTo(LocationSharing.APPROXIMATE);
        assertThatThrownBy(() -> place().shareLocation(LocationSharing.OFF))
                .isInstanceOf(com.yowyob.tiibntick.core.linkback.domain.exception.NetworkNodeDomainException.class);
        assertThatThrownBy(() -> person(LocationSharing.OFF).shareLocation(null))
                .isInstanceOf(com.yowyob.tiibntick.core.linkback.domain.exception.NetworkNodeDomainException.class);
    }

    @Test
    @DisplayName("members of the same Kernel context see each other exactly, whatever the public sharing mode (D-255)")
    void membersSeeEachOtherExactly() {
        NetworkNode hidden = person(LocationSharing.OFF);
        assertThat(NodeVisibility.forMember(hidden)).containsSame(hidden);
        NetworkNode approximate = person(LocationSharing.APPROXIMATE);
        assertThat(NodeVisibility.forMember(approximate).orElseThrow().getLastKnownLocation()).isEqualTo(EXACT);
    }

    @Test
    @DisplayName("moderation still hides a member, and a node with no position cannot be placed")
    void moderationAndMissingPositionStillHide() {
        NetworkNode moderated = person(LocationSharing.EXACT);
        moderated.hideByAdmin(true);
        assertThat(NodeVisibility.forMember(moderated)).isEmpty();
        NetworkNode unplaced = NetworkNode.project(TENANT, NodeRefType.DELIVERER, UUID.randomUUID(), null, null,
                NodeStatus.ONLINE, null);
        assertThat(NodeVisibility.forMember(unplaced)).isEmpty();
    }

    @Test
    @DisplayName("claiming a Kernel context keeps the known ids when a session carries none, and reports changes")
    void claimingKeepsKnownIds() {
        NetworkNode node = person(LocationSharing.OFF);
        UUID org = UUID.randomUUID();
        UUID agency = UUID.randomUUID();
        assertThat(node.claimKernelContext(org, agency)).isTrue();
        assertThat(node.claimKernelContext(org, null)).isFalse();
        assertThat(node.isInKernelContext(KernelScope.ORGANIZATION, org)).isTrue();
        assertThat(node.isInKernelContext(KernelScope.AGENCY, agency)).isTrue();
        assertThat(node.isInKernelContext(KernelScope.AGENCY, org)).isFalse();
        assertThat(node.isInKernelContext(KernelScope.AGENCY, null)).isFalse();
    }
}
