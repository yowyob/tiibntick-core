package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.NetworkNodeProjectionUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkTileEventPublisher;
import com.yowyob.tiibntick.core.linkback.application.port.out.LinkHubSource;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Projection of the platform's actors and relay hubs onto the Link network (D-239).
 *
 * <p>An actor never registers itself: its first position makes its node appear, its later positions
 * move it, a status change takes it off the network. A node somebody registered by hand is reused,
 * never duplicated: the lookup is by the actor id the node extends.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NetworkNodeProjectionService implements NetworkNodeProjectionUseCase {

    private final NetworkNodeRepository repository;
    private final LinkHubSource hubSource;
    private final ILinkTileEventPublisher tilePublisher;
    private final com.yowyob.tiibntick.core.linkback.application.port.out.IHubGeofencePort hubGeofence;

    /**
     * Two writers (the GPS stream and a status event) can touch the same node at once; the loser re-reads
     * the node and applies its change again, a few times, before giving up.
     */
    private static final reactor.util.retry.Retry RETRY_ON_CONFLICT = reactor.util.retry.Retry.max(3)
            .filter(ex -> ex instanceof org.springframework.dao.OptimisticLockingFailureException);

    /** How long a tenant's hubs stay "fresh" before the next map read reconciles them again. */
    static final java.time.Duration HUB_RECONCILE_EVERY = java.time.Duration.ofMinutes(10);
    private final java.util.concurrent.ConcurrentHashMap<UUID, Instant> lastHubReconcile =
            new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public Mono<NetworkNode> projectActorPosition(UUID tenantId, UUID actorId, NodeRefType refType,
                                                  GeoPoint location, Instant seenAt) {
        return Mono.defer(() -> positionOnce(tenantId, actorId, refType, location, seenAt)).retryWhen(RETRY_ON_CONFLICT);
    }

    private Mono<NetworkNode> positionOnce(UUID tenantId, UUID actorId, NodeRefType refType,
                                           GeoPoint location, Instant seenAt) {
        return repository.findByRefId(tenantId, actorId)
                .flatMap(existing -> {
                    GeoPoint previous = existing.getLastKnownLocation();
                    existing.markSeen(location, seenAt);
                    if (existing.getStatus() == NodeStatus.OFFLINE && existing.isProjected()) {
                        existing.updateStatus(NodeStatus.ONLINE);
                    }
                    return repository.save(existing).flatMap(saved -> announceMove(saved, previous));
                })
                .switchIfEmpty(Mono.defer(() -> repository
                        .save(NetworkNode.project(tenantId, refType, actorId, null, location,
                                NodeStatus.ONLINE, null))
                        .flatMap(saved -> announceMove(saved, null))));
    }

    @Override
    public Mono<NetworkNode> projectGpsFix(UUID tenantId, UUID actorId, GeoPoint location, Double heading,
                                           boolean onMission, Instant seenAt) {
        return Mono.defer(() -> repository.findByRefId(tenantId, actorId)
                        .flatMap(node -> {
                            GeoPoint previous = node.getLastKnownLocation();
                            node.markSeen(location, heading, seenAt);
                            node.updateStatus(onMission ? NodeStatus.BUSY : NodeStatus.ONLINE);
                            return repository.save(node).flatMap(saved -> announceMove(saved, previous));
                        }))
                .retryWhen(RETRY_ON_CONFLICT);
    }

    @Override
    public Mono<NetworkNode> projectActorOperational(UUID tenantId, UUID actorId, boolean operational) {
        return Mono.defer(() -> operationalOnce(tenantId, actorId, operational)).retryWhen(RETRY_ON_CONFLICT);
    }

    private Mono<NetworkNode> operationalOnce(UUID tenantId, UUID actorId, boolean operational) {
        return repository.findByRefId(tenantId, actorId)
                .flatMap(node -> {
                    if (!operational) {
                        node.updateStatus(NodeStatus.OFFLINE);
                    } else if (node.getStatus() == NodeStatus.OFFLINE && node.isProjected()) {
                        node.updateStatus(NodeStatus.ONLINE);
                    } else {
                        return Mono.just(node);
                    }
                    return repository.save(node);
                });
    }

    @Override
    public Mono<NetworkNode> projectHub(UUID tenantId, UUID hubId, NodeRefType refType, String name,
                                        GeoPoint location, NodeStatus status, Integer capacity) {
        return Mono.defer(() -> hubOnce(tenantId, hubId, refType, name, location, status, capacity))
                .retryWhen(RETRY_ON_CONFLICT);
    }

    private Mono<NetworkNode> hubOnce(UUID tenantId, UUID hubId, NodeRefType refType, String name,
                                      GeoPoint location, NodeStatus status, Integer capacity) {
        return repository.findByRefId(tenantId, hubId)
                .flatMap(node -> {
                    node.updateStatus(status);
                    node.renameTo(name);
                    if (location != null) {
                        node.markSeen(location, Instant.now());
                    }
                    return repository.save(node);
                })
                .switchIfEmpty(Mono.defer(() -> repository.save(
                        NetworkNode.project(tenantId, refType, hubId, name, location, status, capacity))));
    }

    @Override
    public Mono<Long> reconcileHubs(UUID tenantId) {
        return hubSource.findActiveHubs(tenantId)
                .concatMap(hub -> projectHub(tenantId, hub.hubId(), hub.refType(), hub.name(), hub.location(),
                        hub.status(), hub.capacity())
                        // The relay point is also watched by the realtime geofence, so its entries and exits reach Link.
                        .flatMap(node -> hubGeofence.ensureZone(tenantId, hub.hubId(), hub.name(), hub.location()).thenReturn(node)))
                .count();
    }

    @Override
    public Mono<Void> ensureHubsReconciled(UUID tenantId) {
        Instant now = Instant.now();
        Instant last = lastHubReconcile.get(tenantId);
        if (last != null && java.time.Duration.between(last, now).compareTo(HUB_RECONCILE_EVERY) < 0) {
            return Mono.empty();
        }
        lastHubReconcile.put(tenantId, now);
        return reconcileHubs(tenantId)
                .doOnNext(count -> log.debug("Link: {} hubs reconciled for tenant {}", count, tenantId))
                .onErrorResume(ex -> {
                    lastHubReconcile.remove(tenantId);
                    log.warn("Link: hub reconciliation failed for tenant {}: {}", tenantId, ex.getMessage());
                    return Mono.empty();
                })
                .then();
    }

    private Mono<NetworkNode> announceMove(NetworkNode saved, GeoPoint previous) {
        GeoPoint current = saved.getLastKnownLocation();
        boolean moved = current != null && saved.isOnTheMapForOthers() && (previous == null
                || previous.latitude() != current.latitude() || previous.longitude() != current.longitude());
        return (moved ? tilePublisher.publishNodeMoved(saved) : Mono.<Void>empty()).thenReturn(saved);
    }
}
