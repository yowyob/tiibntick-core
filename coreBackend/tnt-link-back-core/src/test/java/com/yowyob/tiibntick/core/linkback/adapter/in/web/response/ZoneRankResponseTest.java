package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageReputationUseCase.RankedNode;
import com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Names in a zone ranking follow the map's visibility rules")
class ZoneRankResponseTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final GeoPoint POINT = GeoPoint.of(3.866712, 11.516634);

    private static NetworkNode courier(String name, LocationSharing sharing) {
        NetworkNode node = NetworkNode.project(TENANT, NodeRefType.DELIVERER, UUID.randomUUID(), name, POINT,
                NodeStatus.ONLINE, null);
        if (sharing != LocationSharing.OFF) {
            node.shareLocation(sharing);
        }
        return node;
    }

    @Test
    @DisplayName("a courier who shares is shown with their name")
    void sharingCourierIsNamed() {
        NetworkNode node = courier("Awa K.", LocationSharing.APPROXIMATE);
        ZoneRankResponse r = ZoneRankResponse.of(new RankedNode(1, node, 12), NodeViewer.of(UUID.randomUUID()));
        assertThat(r.displayName()).isEqualTo("Awa K.");
        assertThat(r.verifiedDeliveries()).isEqualTo(12);
    }

    @Test
    @DisplayName("a courier who does not share stays anonymous to others, but sees themselves")
    void nonSharingCourierStaysAnonymous() {
        NetworkNode node = courier("Awa K.", LocationSharing.OFF);
        assertThat(ZoneRankResponse.of(new RankedNode(1, node, 3), NodeViewer.of(UUID.randomUUID())).displayName()).isNull();
        assertThat(ZoneRankResponse.of(new RankedNode(1, node, 3), NodeViewer.visitor()).displayName()).isNull();
        assertThat(ZoneRankResponse.of(new RankedNode(1, node, 3), NodeViewer.of(node.getRefId())).displayName()).isEqualTo("Awa K.");
    }

    @Test
    @DisplayName("a blank name is not a name")
    void blankNameIsAbsent() {
        NetworkNode node = courier("  ", LocationSharing.EXACT);
        assertThat(ZoneRankResponse.of(new RankedNode(1, node, 1), NodeViewer.of(UUID.randomUUID())).displayName()).isNull();
    }
}
