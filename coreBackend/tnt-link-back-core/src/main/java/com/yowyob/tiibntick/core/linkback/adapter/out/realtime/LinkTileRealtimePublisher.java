package com.yowyob.tiibntick.core.linkback.adapter.out.realtime;

import com.yowyob.tiibntick.common.util.TntGeohashUtil;
import com.yowyob.tiibntick.core.linkback.adapter.out.realtime.dto.AlertTileEvent;
import com.yowyob.tiibntick.core.linkback.adapter.out.realtime.dto.NodeTileEvent;
import com.yowyob.tiibntick.core.linkback.adapter.out.realtime.dto.TileStandingEvent;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkTileEventPublisher;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeVisibility;
import com.yowyob.tiibntick.core.realtime.application.port.out.IWebSocketBroadcaster;
import com.yowyob.tiibntick.core.realtime.domain.model.BroadcastTopic;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Delegates the Link live-map fan-out to {@code tnt-realtime-core}'s STOMP+Redis engine
 * (Chantier G — reuses the existing multi-instance broadcaster, per Audit n7 P1 bis: "ne
 * pas réécrire un second moteur"). Each entity is published on the geohash tile channel
 * covering its current location.
 *
 * @author MANFOUO Braun
 */
@Component
@RequiredArgsConstructor
public class LinkTileRealtimePublisher implements ILinkTileEventPublisher {

    /** Stands for whoever is watching the live map: connected, and not the owner of the node. */
    private static final NodeViewer ANY_OTHER_CONNECTED_PERSON = NodeViewer.of(new java.util.UUID(0L, 0L));

    private final IWebSocketBroadcaster broadcaster;

    @Override
    public Mono<Void> publishNodeMoved(NetworkNode exact) {
        // The live map is for connected people other than the node's owner: it carries what they are allowed to
        // see (nothing when the person does not share, a rounded position when they share approximately).
        NetworkNode node = NodeVisibility.forViewer(exact, ANY_OTHER_CONNECTED_PERSON).orElse(null);
        if (node == null || node.getLastKnownLocation() == null) {
            return Mono.empty();
        }
        String geohash = TntGeohashUtil.encode(
                node.getLastKnownLocation().latitude(), node.getLastKnownLocation().longitude());
        NodeTileEvent event = new NodeTileEvent(
                node.getId(), node.getTenantId(), node.getRefType().name(), node.getRefId(),
                node.getStatus().name(),
                node.getLastKnownLocation().latitude(), node.getLastKnownLocation().longitude(),
                node.getHeading(), node.getTrustScore(), node.getGamificationLevel(),
                node.getUpdatedAt());
        return broadcaster.broadcast(BroadcastTopic.forTile(geohash), event);
    }

    @Override
    public Mono<Void> publishAlertReported(NetworkAlert alert) {
        return publishAlertTile(alert);
    }

    @Override
    public Mono<Void> publishAlertResolved(NetworkAlert alert) {
        return publishAlertTile(alert);
    }

    @Override
    public Mono<Void> publishNodeRemoved(NetworkNode node) {
        // Move events were published at the position others were allowed to see (rounded for an approximate sharer),
        // so the removal goes to that tile with that position: the exact position never leaves the server. A node
        // nobody could see (sharing off, hidden by an administrator) has nothing to remove.
        NetworkNode shown = NodeVisibility.forViewer(node.toBuilder().hiddenByStanding(false).build(),
                ANY_OTHER_CONNECTED_PERSON).orElse(null);
        if (shown == null || shown.getLastKnownLocation() == null) {
            return Mono.empty();
        }
        var p = shown.getLastKnownLocation();
        return broadcaster.broadcast(BroadcastTopic.forTile(tileOf(p.latitude(), p.longitude())),
                nodeEvent(TileStandingEvent.NODE_REMOVED, node, p.latitude(), p.longitude()));
    }

    @Override
    public Mono<Void> publishNodeRestored(NetworkNode exact) {
        NetworkNode node = NodeVisibility.forViewer(exact, ANY_OTHER_CONNECTED_PERSON).orElse(null);
        if (node == null || node.getLastKnownLocation() == null) {
            return Mono.empty();
        }
        var p = node.getLastKnownLocation();
        return broadcaster.broadcast(BroadcastTopic.forTile(tileOf(p.latitude(), p.longitude())),
                nodeEvent(TileStandingEvent.NODE_RESTORED, node, p.latitude(), p.longitude()));
    }

    @Override
    public Mono<Void> publishAlertRemoved(NetworkAlert alert) {
        return publishAlertStanding(TileStandingEvent.ALERT_REMOVED, alert);
    }

    @Override
    public Mono<Void> publishAlertRestored(NetworkAlert alert) {
        return publishAlertStanding(TileStandingEvent.ALERT_RESTORED, alert);
    }

    private Mono<Void> publishAlertStanding(String kind, NetworkAlert alert) {
        double lat = alert.getLocation().latitude();
        double lng = alert.getLocation().longitude();
        TileStandingEvent event = new TileStandingEvent(kind, alert.getTenantId(), null, alert.getId(),
                alert.getType().name(), alert.getReporterId(), lat, lng, Instant.now());
        return broadcaster.broadcast(BroadcastTopic.forTile(tileOf(lat, lng)), event);
    }

    private static TileStandingEvent nodeEvent(String kind, NetworkNode node, double lat, double lng) {
        return new TileStandingEvent(kind, node.getTenantId(), node.getId(), null, node.getRefType().name(),
                node.getRefId(), lat, lng, Instant.now());
    }

    private static String tileOf(double latitude, double longitude) {
        return TntGeohashUtil.encode(latitude, longitude);
    }

    private Mono<Void> publishAlertTile(NetworkAlert alert) {
        String geohash = TntGeohashUtil.encode(alert.getLocation().latitude(), alert.getLocation().longitude());
        AlertTileEvent event = new AlertTileEvent(
                alert.getId(), alert.getTenantId(), alert.getType().name(), alert.getSeverity().name(),
                alert.getStatus().name(), alert.getLocation().latitude(), alert.getLocation().longitude(),
                alert.getUpdatedAt());
        return broadcaster.broadcast(BroadcastTopic.forTile(geohash), event);
    }
}
