package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.ActivateBeaconUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.AwardNodeReputationUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.GetLeaderboardUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryDaoZonesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkNodesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.RegisterNetworkNodeUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.UpdateNodeLocationUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.UpdateNodeStatusUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.command.RegisterNetworkNodeCommand;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkTileEventPublisher;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.common.util.TntGeohashUtil;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import com.yowyob.tiibntick.core.linkback.domain.exception.NetworkNodeDomainException;
import com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeVisibility;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageNodePrivacyUseCase;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.UUID;

/**
 * Genuinely new Link business logic — orchestrates Link's own node registry,
 * a thin extension layer over existing tnt-actor-core/tnt-organization-core
 * entities (see {@link NetworkNode} javadoc).
 *
 * @author Dilane PAFE
 */
@Service
@RequiredArgsConstructor
public class NetworkNodeApplicationService implements
        com.yowyob.tiibntick.core.linkback.application.port.in.KernelContextMapUseCase,
        RegisterNetworkNodeUseCase, UpdateNodeStatusUseCase,
        UpdateNodeLocationUseCase, QueryNetworkNodesUseCase,
        GetLeaderboardUseCase, AwardNodeReputationUseCase,
        ActivateBeaconUseCase, ManageNodePrivacyUseCase {

    private final NetworkNodeRepository repository;
    private final QueryDaoZonesUseCase queryDaoZonesUseCase;
    private final ILinkTileEventPublisher tilePublisher;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.NetworkNodeProjectionUseCase projection;

    @Override
    public Mono<NetworkNode> register(RegisterNetworkNodeCommand command) {
        NetworkNode node = NetworkNode.register(command.tenantId(), command.refType(), command.refId(),
                command.description(), command.declaredZoneName(), command.declaredCity(),
                command.declaredCapacityParcels());
        return repository.save(node);
    }

    @Override
    public Mono<NetworkNode> updateStatus(UUID tenantId, UUID actorId, UUID nodeId, NodeStatus status) {
        return findOwned(tenantId, actorId, nodeId)
                .flatMap(node -> {
                    node.updateStatus(status);
                    return repository.save(node);
                });
    }

    @Override
    public Mono<NetworkNode> updateLocation(UUID tenantId, UUID actorId, UUID nodeId, GeoPoint location,
                                            Double heading, int polPeerCount) {
        return findOwned(tenantId, actorId, nodeId)
                .flatMap(node -> {
                    GeoPoint previousLocation = node.getLastKnownLocation();
                    node.updateLocation(location, heading);
                    node.recordProofOfLocation(polPeerCount);
                    // .next() + .map() yields an empty Mono when no zone contains the point —
                    // doOnNext simply doesn't fire in that case, .then(...) still proceeds.
                    return queryDaoZonesUseCase.findContaining(tenantId, location)
                            .next()
                            .map(zone -> zone.getId())
                            .doOnNext(node::recordZoneTransition)
                            .then(Mono.defer(() -> {
                                node.refreshBadges();
                                return repository.save(node);
                            }))
                            .flatMap(saved -> publishIfTileChanged(saved, previousLocation).thenReturn(saved));
                });
    }

    /**
     * Chantier G tile fan-out: only publish when the node actually entered a different
     * geohash tile (or this is its first fix) — an in-tile GPS jitter doesn't need to
     * reach subscribers, keeping fan-out volume proportional to real movement (Audit n6
     * S23 / n7 P1 bis: "n'émettre que les entités entrées/sorties/déplacées de la tuile").
     */
    private Mono<Void> publishIfTileChanged(NetworkNode saved, GeoPoint previousLocation) {
        GeoPoint current = saved.getLastKnownLocation();
        if (current == null || !saved.isOnTheMapForOthers()) {
            return Mono.empty();
        }
        String newTile = TntGeohashUtil.encode(current.latitude(), current.longitude());
        boolean tileChanged = previousLocation == null
                || !newTile.equals(TntGeohashUtil.encode(previousLocation.latitude(), previousLocation.longitude()));
        return tileChanged ? tilePublisher.publishNodeMoved(saved) : Mono.empty();
    }

    @Override
    public Mono<NetworkNode> findById(UUID tenantId, UUID nodeId, NodeViewer viewer) {
        return repository.findById(tenantId, nodeId).flatMap(node -> visibleTo(node, viewer));
    }

    @Override
    public Mono<NetworkNode> findByRefId(UUID tenantId, UUID refId, NodeViewer viewer) {
        return repository.findByRefId(tenantId, refId).flatMap(node -> visibleTo(node, viewer));
    }

    @Override
    public Flux<NetworkNode> findByRefIds(UUID tenantId, java.util.Collection<UUID> refIds, NodeViewer viewer) {
        return repository.findByRefIds(tenantId, refIds).flatMap(node -> visibleTo(node, viewer));
    }

    @Override
    public Flux<NetworkNode> findWithinBoundingBox(UUID tenantId, double minLat, double minLng, double maxLat,
                                                   double maxLng, NodeViewer viewer) {
        return projection.ensureHubsReconciled(tenantId)
                .thenMany(Flux.defer(() -> repository.findWithinBoundingBox(tenantId, minLat, minLng, maxLat, maxLng)))
                .flatMap(node -> visibleTo(node, viewer));
    }

    @Override
    public Mono<Void> claimKernelContext(UUID tenantId, UUID actorId, UUID organizationId, UUID agencyId) {
        if (organizationId == null && agencyId == null) {
            return Mono.empty();
        }
        return repository.findByRefId(tenantId, actorId)
                .filter(node -> node.claimKernelContext(organizationId, agencyId))
                .flatMap(repository::save)
                .then();
    }

    @Override
    public Flux<NetworkNode> membersWithinBoundingBox(UUID tenantId,
            com.yowyob.tiibntick.core.linkback.domain.model.KernelScope scope, UUID contextId, double minLat,
            double minLng, double maxLat, double maxLng) {
        if (contextId == null) {
            return Flux.empty();
        }
        return repository.findMembersWithinBoundingBox(tenantId, scope, contextId, minLat, minLng, maxLat, maxLng)
                .flatMap(node -> Mono.justOrEmpty(NodeVisibility.forMember(node)));
    }

    @Override
    public Flux<NetworkNode> getTopNodes(UUID tenantId, int limit) {
        return repository.findTopRanked(tenantId, limit);
    }

    @Override
    public Mono<Void> awardTrust(UUID tenantId, UUID refId, double trustDelta) {
        return repository.findByRefId(tenantId, refId)
                .flatMap(node -> {
                    node.earnTrust(trustDelta);
                    node.refreshBadges();
                    return repository.save(node);
                })
                .then();
    }

    @Override
    public Mono<Void> awardPoints(UUID tenantId, UUID refId, int pointsDelta) {
        return repository.findByRefId(tenantId, refId)
                .flatMap(node -> {
                    node.awardPoints(pointsDelta);
                    node.refreshBadges();
                    return repository.save(node);
                })
                .then();
    }

    @Override
    public Mono<NetworkNode> activate(UUID tenantId, UUID actorId, UUID nodeId, String message, double radiusKm,
                                      Duration duration) {
        return findOwned(tenantId, actorId, nodeId)
                .flatMap(node -> {
                    node.activateBeacon(message, radiusKm, duration);
                    return repository.save(node);
                });
    }

    @Override
    public Mono<NetworkNode> deactivate(UUID tenantId, UUID actorId, UUID nodeId) {
        return findOwned(tenantId, actorId, nodeId)
                .flatMap(node -> {
                    node.deactivateBeacon();
                    return repository.save(node);
                });
    }

    /** Hides what the viewer may not see: an empty result, indistinguishable from "not found". */
    private static Mono<NetworkNode> visibleTo(NetworkNode node, NodeViewer viewer) {
        return Mono.justOrEmpty(NodeVisibility.forViewer(node, viewer));
    }

    /** A node can be changed only by the actor it extends; a place of the catalogue only in its own console. */
    private Mono<NetworkNode> findOwned(UUID tenantId, UUID actorId, UUID nodeId) {
        return findOrError(tenantId, nodeId).flatMap(node -> {
            if (!node.isOwnedBy(actorId)) {
                return Mono.error(new LinkAccessDeniedException("Only the owner of a node can change it"));
            }
            return Mono.just(node);
        });
    }

    @Override
    public Mono<NetworkNode> setLocationSharing(UUID tenantId, UUID actorId, LocationSharing sharing) {
        return Mono.defer(() -> repository.findByRefId(tenantId, actorId)
                .switchIfEmpty(Mono.error(new NetworkNodeDomainException(
                        "You have no node on the network yet: send a position or register one first")))
                .flatMap(node -> {
                    node.shareLocation(sharing);
                    return repository.save(node);
                }));
    }

    @Override
    public Mono<NetworkNode> setHiddenByAdmin(UUID tenantId, UUID nodeId, boolean hidden) {
        return findOrError(tenantId, nodeId).flatMap(node -> {
            node.hideByAdmin(hidden);
            return repository.save(node);
        });
    }

    private Mono<NetworkNode> findOrError(UUID tenantId, UUID nodeId) {
        return repository.findById(tenantId, nodeId)
                .switchIfEmpty(Mono.error(new NetworkNodeDomainException("Network node not found: " + nodeId)));
    }
}
