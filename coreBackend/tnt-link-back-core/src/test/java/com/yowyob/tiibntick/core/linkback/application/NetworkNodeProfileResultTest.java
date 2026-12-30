package com.yowyob.tiibntick.core.linkback.application;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.result.NetworkNodeProfileResult;
import com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("A node's profile: contact details are the owner's only")
class NetworkNodeProfileResultTest {

    private static final GeoPoint EXACT = GeoPoint.of(3.866712, 11.516634);

    private NetworkNodeProfileResult profile(NetworkNode node) {
        return new NetworkNodeProfileResult(node, "Awa", "+237600000000", "awa@example.org", 4.5, 10, 30L, 1L,
                List.of(UUID.randomUUID()), 3);
    }

    private NetworkNode sharedNode(LocationSharing sharing) {
        NetworkNode node = NetworkNode.project(UUID.randomUUID(), NodeRefType.FREELANCER, UUID.randomUUID(), null, EXACT,
                NodeStatus.ONLINE, null);
        if (sharing != LocationSharing.OFF) {
            node.shareLocation(sharing);
        }
        return node;
    }

    @Test
    @DisplayName("the owner sees everything, exactly")
    void ownerSeesAll() {
        NetworkNode node = sharedNode(LocationSharing.APPROXIMATE);
        NetworkNodeProfileResult seen = profile(node).forViewer(NodeViewer.of(node.getRefId())).orElseThrow();
        assertThat(seen.phoneNumber()).isEqualTo("+237600000000");
        assertThat(seen.email()).isEqualTo("awa@example.org");
        assertThat(seen.containingZoneIds()).hasSize(1);
        assertThat(seen.node().getLastKnownLocation()).isEqualTo(EXACT);
    }

    @Test
    @DisplayName("somebody else sees the name and the track record, not the phone, the e-mail, the zones or the exact position")
    void othersSeeNoContactDetails() {
        NetworkNode node = sharedNode(LocationSharing.APPROXIMATE);
        NetworkNodeProfileResult seen = profile(node).forViewer(NodeViewer.of(UUID.randomUUID())).orElseThrow();
        assertThat(seen.displayName()).isEqualTo("Awa");
        assertThat(seen.rating()).isEqualTo(4.5);
        assertThat(seen.phoneNumber()).isNull();
        assertThat(seen.email()).isNull();
        assertThat(seen.containingZoneIds()).isEmpty();
        assertThat(seen.node().getLastKnownLocation()).isNotEqualTo(EXACT);
    }

    @Test
    @DisplayName("a person who shares nothing has no public profile at all")
    void nothingSharedNoProfile() {
        NetworkNode node = sharedNode(LocationSharing.OFF);
        assertThat(profile(node).forViewer(NodeViewer.of(UUID.randomUUID()))).isEmpty();
        assertThat(profile(node).forViewer(NodeViewer.visitor())).isEmpty();
    }
}
