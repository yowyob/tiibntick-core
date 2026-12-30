package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import reactor.core.publisher.Mono;

/**
 * Outbound port for the Link live-map geohash-tile fan-out (Chantier G — Link BFF +
 * temps réel par tuiles geohash, Audit n6 S23 / Audit n7 P1 bis). Implementations
 * publish on the tile channel covering the entity's current location so that only
 * clients whose viewport includes that tile receive the update — never a
 * tenant-wide broadcast.
 *
 * @author MANFOUO Braun
 */
public interface ILinkTileEventPublisher {

    /**
     * Publishes a network node's current position/state on its geohash tile channel.
     * Callers are expected to only invoke this when the node's tile actually changed
     * (or on first fix) — see {@code NetworkNodeApplicationService.updateLocation} —
     * so idle nodes don't generate tile traffic.
     */
    Mono<Void> publishNodeMoved(NetworkNode node);

    /** Publishes a newly reported alert on its geohash tile channel. */
    Mono<Void> publishAlertReported(NetworkAlert alert);

    /** Publishes an alert's resolution on its geohash tile channel (the hazard leaves the map). */
    Mono<Void> publishAlertResolved(NetworkAlert alert);

    /**
     * A sanction took the node off the map (D-320): tells the maps already open to drop it. Published on every tile the
     * node may have been shown on (its exact position and the rounded one a viewer sees).
     */
    Mono<Void> publishNodeRemoved(NetworkNode node);

    /** The sanction was lifted: tells the open maps the node is back (they read it again). */
    Mono<Void> publishNodeRestored(NetworkNode node);

    /** A sanction masked an alert of the person: the hazard leaves the open maps. */
    Mono<Void> publishAlertRemoved(NetworkAlert alert);

    /** The sanction was lifted: the alert (still active) is back. */
    Mono<Void> publishAlertRestored(NetworkAlert alert);
}
