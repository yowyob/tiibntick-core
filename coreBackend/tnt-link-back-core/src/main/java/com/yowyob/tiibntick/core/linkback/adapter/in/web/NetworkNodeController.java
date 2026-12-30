package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.ActivateBeaconRequest;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.RegisterNetworkNodeRequest;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.UpdateNodeLocationRequest;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.UpdateNodeStatusRequest;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.NetworkNodeProfileResponseMapper;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.NetworkNodeResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.NetworkNodeProfileResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.NetworkNodeResponseMapper;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.ratelimit.NearbyRateLimiter;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.TrustLinkResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.TrustLinkResponseMapper;
import com.yowyob.tiibntick.core.linkback.application.port.in.ActivateBeaconUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.EndorseNodeUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.GetNetworkNodeProfileUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkNodesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryTrustLinksUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.RegisterNetworkNodeUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.UpdateNodeLocationUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.UpdateNodeStatusUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.command.RegisterNetworkNodeCommand;
import com.yowyob.tiibntick.core.linkback.domain.exception.NearbyRateLimitExceededException;
import com.yowyob.tiibntick.core.linkback.domain.exception.NetworkNodeDomainException;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.NodeLinkResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.RoadLinkResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.UpdateLocationSharingRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Generic Link business API for network nodes — the single entry point the
 * Link BFF calls to register/track drivers, hubs, agencies and relay points.
 * {@code refId} must already exist as an actor/organization in tnt-actor-core
 * or tnt-organization-core; this controller never creates profiles itself
 * (see {@link com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode} javadoc).
 *
 * @author Dilane PAFE
 */
@Tag(name = "Link Network Nodes", description = "Drivers, hubs, agencies and relay points on the Link network")
@RestController
@RequestMapping("/api/v1/platform/link/nodes")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class NetworkNodeController {

    private final RegisterNetworkNodeUseCase registerUseCase;
    private final UpdateNodeStatusUseCase updateStatusUseCase;
    private final UpdateNodeLocationUseCase updateLocationUseCase;
    private final QueryNetworkNodesUseCase queryUseCase;
    private final GetNetworkNodeProfileUseCase profileUseCase;
    private final ActivateBeaconUseCase beaconUseCase;
    private final EndorseNodeUseCase endorseNodeUseCase;
    private final QueryTrustLinksUseCase queryTrustLinksUseCase;
    private final NearbyRateLimiter nearbyRateLimiter;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.KernelContextMapUseCase kernelContextMap;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.NetworkNodeProjectionUseCase projectionUseCase;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.ManageNodePrivacyUseCase privacyUseCase;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.SearchNetworkNodesUseCase searchUseCase;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.QueryNodeRoadLinksUseCase roadLinksUseCase;

    @Operation(summary = "Register a Link network node for an existing actor/organization")
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public Mono<NetworkNodeResponse> register(
            @Valid @RequestBody RegisterNetworkNodeRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        // A person puts themselves on the network, never somebody else, and never a place of the catalogue
        // (relay points and hubs appear on their own from the geo catalogue).
        UUID me = LinkCaller.actorId(currentUser);
        boolean catalogue = request.refType() == com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType.RELAY_POINT
                || request.refType() == com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType.AGENCY_HUB
                || request.refType() == com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType.AGENCY;
        if (catalogue || !me.equals(request.refId())) {
            return Mono.error(new com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException(
                    "You can only register your own node"));
        }
        var command = new RegisterNetworkNodeCommand(currentUser.tenantId(), request.refType(), request.refId(),
                request.description(), request.declaredZoneName(), request.declaredCity(),
                request.declaredCapacityParcels());
        return registerUseCase.register(command).map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Get a network node by id")
    @GetMapping("/{nodeId}")
    public Mono<NetworkNodeResponse> getById(
            @PathVariable UUID nodeId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return queryUseCase.findById(currentUser.tenantId(), nodeId, LinkCaller.viewer(currentUser))
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Get a network node's full composed profile (identity, rating, deliveries, zones, endorsements)")
    @GetMapping("/{nodeId}/profile")
    public Mono<NetworkNodeProfileResponse> getProfile(
            @PathVariable UUID nodeId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return profileUseCase.getProfile(currentUser.tenantId(), nodeId, LinkCaller.viewer(currentUser)).map(NetworkNodeProfileResponseMapper::toResponse);
    }

    @Operation(summary = "Get the network node extending a given actor/organization, if one is registered")
    @GetMapping("/by-ref/{refId}")
    public Mono<NetworkNodeResponse> getByRefId(
            @PathVariable UUID refId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return queryUseCase.findByRefId(currentUser.tenantId(), refId, LinkCaller.viewer(currentUser))
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Get the network nodes extending a batch of actor/organization ids in one round trip")
    @PostMapping("/by-ref/batch")
    @PreAuthorize("isAuthenticated()")
    public Flux<NetworkNodeResponse> getByRefIds(
            @RequestBody List<UUID> refIds,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return queryUseCase.findByRefIds(currentUser.tenantId(), refIds, LinkCaller.viewer(currentUser))
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Find network nodes within a bounding box (capped at "
            + "NetworkNodeR2dbcRepository.MAX_NEARBY_RESULTS results, throttled per user — Phase 0 stop-gap)")
    @GetMapping("/nearby")
    public Flux<NetworkNodeResponse> nearby(
            @RequestParam double minLat,
            @RequestParam double minLng,
            @RequestParam double maxLat,
            @RequestParam double maxLng,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return nearbyRateLimiter.tryAcquire(currentUser.tenantId(), currentUser.userId(), "nodes")
                .flatMapMany(allowed -> allowed
                        ? queryUseCase.findWithinBoundingBox(currentUser.tenantId(), minLat, minLng, maxLat, maxLng,
                                        LinkCaller.viewer(currentUser))
                                .map(NetworkNodeResponseMapper::toResponse)
                        : Flux.error(new NearbyRateLimitExceededException(
                                "Too many /nearby requests — please slow down and try again shortly")));
    }

    @Operation(summary = "Search nodes by name, city, zone or description (at least 2 characters; kinds optional, max 50)")
    @GetMapping("/search")
    public Flux<NetworkNodeResponse> search(
            @RequestParam("q") String text,
            @RequestParam(value = "kinds", required = false) String kinds,
            @RequestParam(value = "limit", defaultValue = "20") int limit,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return searchUseCase.search(currentUser.tenantId(), LinkCaller.viewer(currentUser), text, parseKinds(kinds), limit)
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "The real road between two nodes (mode: PEDESTRIAN, BICYCLE, MOTORCYCLE or CAR)")
    @GetMapping("/{fromNodeId}/road-link/{toNodeId}")
    public Mono<RoadLinkResponse> roadLink(
            @PathVariable UUID fromNodeId,
            @PathVariable UUID toNodeId,
            @RequestParam(value = "mode", defaultValue = "CAR") String mode,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return roadLinksUseCase.roadLink(currentUser.tenantId(), LinkCaller.viewer(currentUser), fromNodeId, toNodeId, mode)
                .map(RoadLinkResponse::of);
    }

    @Operation(summary = "The nearest nodes around a node, each with its road when it can be drawn (max 5)")
    @GetMapping("/{nodeId}/links")
    public Flux<NodeLinkResponse> links(
            @PathVariable UUID nodeId,
            @RequestParam(value = "mode", defaultValue = "CAR") String mode,
            @RequestParam(value = "limit", defaultValue = "3") int limit,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return roadLinksUseCase.neighbours(currentUser.tenantId(), LinkCaller.viewer(currentUser), nodeId, mode, limit)
                .map(NodeLinkResponse::of);
    }

    @Operation(summary = "The caller's own node, with its exact position and sharing choice")
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public Mono<NetworkNodeResponse> mine(@Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        UUID me = LinkCaller.actorId(currentUser);
        // Opening Link is when we learn under which Kernel organization / agency the person works (from the token).
        return kernelContextMap.claimKernelContext(currentUser.tenantId(), me, currentUser.organizationId(), currentUser.agencyId())
                .then(Mono.defer(() -> queryUseCase.findByRefId(currentUser.tenantId(), me, NodeViewer.of(me))))
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Everybody working under the caller's own Kernel organization (scope=ORGANIZATION) or agency "
            + "(scope=AGENCY), at their exact position (D-255). Empty when the caller has no such context.")
    @GetMapping("/kernel-members")
    @PreAuthorize("isAuthenticated()")
    public Flux<NetworkNodeResponse> kernelMembers(
            @RequestParam com.yowyob.tiibntick.core.linkback.domain.model.KernelScope scope,
            @RequestParam double minLat,
            @RequestParam double minLng,
            @RequestParam double maxLat,
            @RequestParam double maxLng,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        UUID contextId = scope == com.yowyob.tiibntick.core.linkback.domain.model.KernelScope.AGENCY
                ? currentUser.agencyId() : currentUser.organizationId();
        return nearbyRateLimiter.tryAcquire(currentUser.tenantId(), currentUser.userId(), "kernel-members")
                .flatMapMany(allowed -> allowed
                        ? kernelContextMap.membersWithinBoundingBox(currentUser.tenantId(), scope, contextId,
                                        minLat, minLng, maxLat, maxLng)
                                .map(NetworkNodeResponseMapper::toResponse)
                        : Flux.error(new NearbyRateLimitExceededException(
                                "Too many requests — please slow down and try again shortly")));
    }

    @Operation(summary = "Choose who sees the caller's position: nobody (OFF), approximately, or exactly")
    @PutMapping("/me/location-sharing")
    @PreAuthorize("isAuthenticated()")
    public Mono<NetworkNodeResponse> shareLocation(
            @Valid @RequestBody UpdateLocationSharingRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return privacyUseCase.setLocationSharing(currentUser.tenantId(), LinkCaller.actorId(currentUser), request.mode())
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Moderation: hide a node from everybody else (administrator)")
    @PostMapping("/{nodeId}/hide")
    @com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission(resource = "gofp-admin", action = "manage")
    public Mono<NetworkNodeResponse> hide(@PathVariable UUID nodeId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return privacyUseCase.setHiddenByAdmin(currentUser.tenantId(), nodeId, true)
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Moderation: show a hidden node again (administrator)")
    @DeleteMapping("/{nodeId}/hide")
    @com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission(resource = "gofp-admin", action = "manage")
    public Mono<NetworkNodeResponse> unhide(@PathVariable UUID nodeId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return privacyUseCase.setHiddenByAdmin(currentUser.tenantId(), nodeId, false)
                .map(NetworkNodeResponseMapper::toResponse);
    }

    /** Runs the write only if the caller still has budget for it in the window; otherwise answers 429. */
    private <T> Mono<T> limited(TntUserIdentity user, String what, int max, long windowSeconds,
                                java.util.function.Supplier<Mono<T>> action) {
        return nearbyRateLimiter.tryAcquire(user.tenantId() + ":" + user.userId(), what, max, windowSeconds)
                .flatMap(allowed -> allowed
                        ? Mono.defer(action)
                        : Mono.error(new NearbyRateLimitExceededException(
                                "Too many requests for this action, please wait a little")));
    }

    /** A comma list of node kinds; names that are not kinds are ignored, none means every kind. */
    static java.util.Set<com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType> parseKinds(String csv) {
        if (csv == null || csv.isBlank()) {
            return java.util.Set.of();
        }
        java.util.Set<com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType> out = new java.util.HashSet<>();
        for (String name : csv.split(",")) {
            try {
                out.add(com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType.valueOf(name.trim().toUpperCase()));
            } catch (IllegalArgumentException ignored) {
                // an unknown kind is simply not a filter
            }
        }
        return out;
    }

    private static final int LOCATION_PER_MINUTE = 120;
    private static final int BEACONS_PER_HOUR = 5;

    @Operation(summary = "Rebuild the relay-hub nodes of the caller's tenant from the geo catalogue (administrator)")
    @PostMapping("/projection/reconcile")
    @com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission(resource = "gofp-admin", action = "manage")
    public Mono<java.util.Map<String, Long>> reconcile(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return projectionUseCase.reconcileHubs(currentUser.tenantId()).map(count -> java.util.Map.of("hubsProjected", count));
    }

    @Operation(summary = "Update a node's live status (online/offline/busy)")
    @PutMapping("/{nodeId}/status")
    @PreAuthorize("isAuthenticated()")
    public Mono<NetworkNodeResponse> updateStatus(
            @PathVariable UUID nodeId,
            @Valid @RequestBody UpdateNodeStatusRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return updateStatusUseCase.updateStatus(currentUser.tenantId(), LinkCaller.actorId(currentUser), nodeId, request.status())
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Update a node's last known location (heading and Proof-of-Location peer count optional)")
    @PutMapping("/{nodeId}/location")
    @PreAuthorize("isAuthenticated()")
    public Mono<NetworkNodeResponse> updateLocation(
            @PathVariable UUID nodeId,
            @Valid @RequestBody UpdateNodeLocationRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        GeoPoint location = GeoPoint.of(request.latitude(), request.longitude());
        int peerCount = request.polPeerCount() != null ? request.polPeerCount() : 0;
        return limited(currentUser, "node-location", LOCATION_PER_MINUTE, 60,
                () -> updateLocationUseCase.updateLocation(currentUser.tenantId(), LinkCaller.actorId(currentUser), nodeId,
                        location, request.heading(), peerCount))
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Activate this node's beacon (broadcasts a message within a radius until it expires)")
    @PostMapping("/{nodeId}/beacon")
    @PreAuthorize("isAuthenticated()")
    public Mono<NetworkNodeResponse> activateBeacon(
            @PathVariable UUID nodeId,
            @Valid @RequestBody ActivateBeaconRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return limited(currentUser, "beacon", BEACONS_PER_HOUR, 3600,
                () -> beaconUseCase.activate(currentUser.tenantId(), LinkCaller.actorId(currentUser), nodeId,
                        request.message(), request.radiusKm(), Duration.ofMinutes(request.durationMinutes())))
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Deactivate this node's beacon")
    @DeleteMapping("/{nodeId}/beacon")
    @PreAuthorize("isAuthenticated()")
    public Mono<NetworkNodeResponse> deactivateBeacon(
            @PathVariable UUID nodeId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return beaconUseCase.deactivate(currentUser.tenantId(), LinkCaller.actorId(currentUser), nodeId)
                .map(NetworkNodeResponseMapper::toResponse);
    }

    @Operation(summary = "Endorse another node, using the caller's own registered node as the source")
    @PostMapping("/{toNodeId}/endorse")
    @PreAuthorize("isAuthenticated()")
    public Mono<TrustLinkResponse> endorse(
            @PathVariable UUID toNodeId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        UUID actorId = LinkCaller.actorId(currentUser);
        return queryUseCase.findByRefId(currentUser.tenantId(), actorId, LinkCaller.viewer(currentUser))
                .switchIfEmpty(Mono.error(new NetworkNodeDomainException(
                        "You must register a network node before endorsing others")))
                .flatMap(myNode -> endorseNodeUseCase.endorse(currentUser.tenantId(), myNode.getId(), toNodeId))
                .map(TrustLinkResponseMapper::toResponse);
    }

    @Operation(summary = "List endorsements a node has received")
    @GetMapping("/{nodeId}/endorsements")
    public Flux<TrustLinkResponse> endorsements(
            @PathVariable UUID nodeId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return queryTrustLinksUseCase.findEndorsementsReceivedBy(currentUser.tenantId(), nodeId)
                .map(TrustLinkResponseMapper::toResponse);
    }
}
