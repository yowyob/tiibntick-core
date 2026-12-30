package com.yowyob.tiibntick.core.linkback.adapter.out.realtime;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.util.TntGeohashUtil;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.out.realtime.dto.TileStandingEvent;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertSeverity;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertType;
import com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.realtime.application.port.out.IWebSocketBroadcaster;
import com.yowyob.tiibntick.core.realtime.domain.model.BroadcastTopic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Tile events of a sanction (D-320)")
class LinkTileRealtimePublisherTest {

    private static final UUID TENANT = UUID.randomUUID();
    private final List<String> topics = new ArrayList<>();
    private final List<Object> payloads = new ArrayList<>();
    private LinkTileRealtimePublisher publisher;

    @BeforeEach
    void setUp() {
        IWebSocketBroadcaster broadcaster = new IWebSocketBroadcaster() {
            @Override public Mono<Void> broadcast(BroadcastTopic topic, Object payload) { topics.add(topic.path()); payloads.add(payload); return Mono.empty(); }
            @Override public Mono<Void> broadcastRaw(BroadcastTopic topic, String json) { return Mono.empty(); }
            @Override public Mono<Void> broadcastToTopic(String topicPath, Object payload) { return Mono.empty(); }
        };
        publisher = new LinkTileRealtimePublisher(broadcaster);
    }

    private NetworkNode node(LocationSharing sharing) {
        NetworkNode n = NetworkNode.project(TENANT, NodeRefType.DELIVERER, UUID.randomUUID(), "Ada", GeoPoint.of(3.86712, 11.51634),
                NodeStatus.ONLINE, null);
        n.shareLocation(sharing);
        n.hideByStanding(true);
        return n;
    }

    @Test
    @DisplayName("an exact sharer: the removal goes to the tile of their position, with the node id and kind, never a reason")
    void removalOnTheTile() {
        NetworkNode n = node(LocationSharing.EXACT);
        publisher.publishNodeRemoved(n).block();

        assertThat(topics).containsExactly("/topic/link/tile/" + TntGeohashUtil.encode(3.86712, 11.51634));
        TileStandingEvent e = (TileStandingEvent) payloads.get(0);
        assertThat(e.kind()).isEqualTo(TileStandingEvent.NODE_REMOVED);
        assertThat(e.nodeId()).isEqualTo(n.getId());
        assertThat(e.alertId()).isNull();
        assertThat(e.entityType()).isEqualTo("DELIVERER");
        assertThat(e.ownerId()).isEqualTo(n.getRefId());
        assertThat(e.tenantId()).isEqualTo(TENANT);
        String json = jsonOf(e);
        assertThat(json).doesNotContain("SUSPENDED", "BANNED", "reason", "alertId");
    }

    @Test
    @DisplayName("an approximate sharer: the event carries the rounded position, never the exact one")
    void approximateSharerKeepsItsPrivacy() {
        NetworkNode n = node(LocationSharing.APPROXIMATE);
        publisher.publishNodeRemoved(n).block();
        TileStandingEvent e = (TileStandingEvent) payloads.get(0);
        assertThat(e.latitude()).isNotEqualTo(3.86712);
        assertThat(e.longitude()).isNotEqualTo(11.51634);
        assertThat(topics.get(0)).isEqualTo("/topic/link/tile/" + TntGeohashUtil.encode(e.latitude(), e.longitude()));
    }

    @Test
    @DisplayName("a node nobody could see has nothing to remove; a restored node is announced like it is shown")
    void invisibleAndRestored() {
        publisher.publishNodeRemoved(node(LocationSharing.OFF)).block();
        assertThat(payloads).isEmpty();

        NetworkNode n = node(LocationSharing.EXACT);
        n.hideByStanding(false);
        publisher.publishNodeRestored(n).block();
        TileStandingEvent e = (TileStandingEvent) payloads.get(0);
        assertThat(e.kind()).isEqualTo(TileStandingEvent.NODE_RESTORED);
        assertThat(e.nodeId()).isEqualTo(n.getId());
    }

    @Test
    @DisplayName("alerts: removed and restored on the tile of the hazard, with the alert id and type")
    void alerts() {
        NetworkAlert a = NetworkAlert.report(TENANT, UUID.randomUUID(), AlertType.TRAFFIC_JAM, "d", GeoPoint.of(3.8, 11.5), AlertSeverity.LOW);
        publisher.publishAlertRemoved(a).block();
        publisher.publishAlertRestored(a).block();

        assertThat(topics).containsOnly("/topic/link/tile/" + TntGeohashUtil.encode(3.8, 11.5));
        TileStandingEvent removed = (TileStandingEvent) payloads.get(0);
        TileStandingEvent restored = (TileStandingEvent) payloads.get(1);
        assertThat(removed.kind()).isEqualTo(TileStandingEvent.ALERT_REMOVED);
        assertThat(restored.kind()).isEqualTo(TileStandingEvent.ALERT_RESTORED);
        assertThat(removed.alertId()).isEqualTo(a.getId());
        assertThat(removed.nodeId()).isNull();
        assertThat(removed.entityType()).isEqualTo("TRAFFIC_JAM");
        assertThat(removed.ownerId()).isEqualTo(a.getReporterId());
    }

    private static String jsonOf(Object o) {
        try {
            return new ObjectMapper().findAndRegisterModules().writeValueAsString(o);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
