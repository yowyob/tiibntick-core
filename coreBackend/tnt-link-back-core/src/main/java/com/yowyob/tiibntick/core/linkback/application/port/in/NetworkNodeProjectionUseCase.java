package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Keeps the Link network in step with the platform (D-239): every deliverer, freelancer, client,
 * relay operator and relay hub the platform knows appears on the network without anyone
 * registering it. Every operation is idempotent: replaying an event changes nothing.
 */
public interface NetworkNodeProjectionUseCase {

    /** An actor sent a position: create its node if needed and move it. */
    Mono<NetworkNode> projectActorPosition(UUID tenantId, UUID actorId, NodeRefType refType,
                                           GeoPoint location, Instant seenAt);

    /**
     * A GPS fix from the live stream: moves an existing node, shows it busy while it carries a mission and
     * online otherwise. A node that does not exist yet is left alone: the stream does not say what kind of
     * actor sent it.
     */
    Mono<NetworkNode> projectGpsFix(UUID tenantId, UUID actorId, GeoPoint location, Double heading,
                                    boolean onMission, Instant seenAt);

    /** An actor changed status. A suspended or banned actor leaves the network (offline). */
    Mono<NetworkNode> projectActorOperational(UUID tenantId, UUID actorId, boolean operational);

    /** A physical hub exists, moved, was renamed or changed state. */
    Mono<NetworkNode> projectHub(UUID tenantId, UUID hubId, NodeRefType refType, String name,
                                 GeoPoint location, NodeStatus status, Integer capacity);

    /** Projects every active relay hub of the tenant from the geo catalogue; returns how many were written. */
    Mono<Long> reconcileHubs(UUID tenantId);

    /**
     * Cheap guard called before reading the map: reconciles the hubs of the tenant when it has not been
     * done for a while, so hubs created without any event still show up. Never fails the caller.
     */
    Mono<Void> ensureHubsReconciled(UUID tenantId);
}
