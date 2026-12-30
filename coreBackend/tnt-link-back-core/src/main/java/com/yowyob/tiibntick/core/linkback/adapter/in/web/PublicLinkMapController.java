package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.ratelimit.NearbyRateLimiter;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.PublicAlertResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.PublicNodeResponse;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkAlertsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkNodesUseCase;
import com.yowyob.tiibntick.core.linkback.domain.exception.NearbyRateLimitExceededException;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.server.reactive.ServerHttpRequest;
import reactor.core.publisher.Flux;

import java.util.UUID;

/**
 * The map for somebody with no account (D-241): fixed places (relay points, agency hubs) exactly, people only
 * when they chose to share and then only roughly, alerts without their author. Needs the platform backend's
 * credentials like every Link route, but no user token. Limited per IP address.
 *
 * <p>A visitor has no tenant of their own: the one served is {@code tnt.link-back.public.tenant-id}. Left empty,
 * the public map is off and answers 503.
 */
@Tag(name = "Link Public Map", description = "The Link map for visitors without an account")
@RestController
@RequestMapping("/api/v1/platform/link/public")
@SecurityRequirement(name = "platformClient")
public class PublicLinkMapController {

    static final int REQUESTS_PER_MINUTE = 60;

    private final QueryNetworkNodesUseCase nodes;
    private final QueryNetworkAlertsUseCase alerts;
    private final NearbyRateLimiter rateLimiter;
    private final String publicTenant;

    public PublicLinkMapController(QueryNetworkNodesUseCase nodes, QueryNetworkAlertsUseCase alerts,
                                   NearbyRateLimiter rateLimiter,
                                   @Value("${tnt.link-back.public.tenant-id:}") String publicTenant) {
        this.nodes = nodes;
        this.alerts = alerts;
        this.rateLimiter = rateLimiter;
        this.publicTenant = publicTenant;
    }

    @Operation(summary = "Places and shared positions inside a bounding box, for a visitor")
    @GetMapping("/nodes")
    public Flux<PublicNodeResponse> nodes(@RequestParam double minLat, @RequestParam double minLng,
                                          @RequestParam double maxLat, @RequestParam double maxLng,
                                          ServerHttpRequest request) {
        UUID tenant = tenant();
        return throttled(request, "public-nodes", () -> nodes.findWithinBoundingBox(tenant, minLat, minLng, maxLat, maxLng,
                        NodeViewer.visitor())
                .map(node -> new PublicNodeResponse(node.getId(), node.getRefType().name(), node.getDisplayName(),
                        node.effectiveStatus(java.time.Instant.now()).name(),
                        node.getLastKnownLocation() != null ? node.getLastKnownLocation().latitude() : null,
                        node.getLastKnownLocation() != null ? node.getLastKnownLocation().longitude() : null,
                        node.getDeclaredCity(), node.getDeclaredCapacityParcels(),
                        !node.getRefType().isFixedPlace())));
    }

    @Operation(summary = "Active alerts around a point, for a visitor")
    @GetMapping("/alerts/nearby")
    public Flux<PublicAlertResponse> alerts(@RequestParam double lat, @RequestParam double lng,
                                            @RequestParam(defaultValue = "5") double radiusKm,
                                            ServerHttpRequest request) {
        UUID tenant = tenant();
        double radius = Math.min(Math.max(radiusKm, 0.1), 25);
        return throttled(request, "public-alerts", () -> alerts.findActiveNearby(tenant, GeoPoint.of(lat, lng), radius)
                .map(a -> new PublicAlertResponse(a.getId(), a.getType().name(), a.getSeverity().name(),
                        a.getLocation().latitude(), a.getLocation().longitude(), a.getConfirmCount(),
                        a.getCreatedAt(), a.getExpiresAt())));
    }

    private UUID tenant() {
        if (publicTenant == null || publicTenant.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The public map is not enabled");
        }
        return UUID.fromString(publicTenant.trim());
    }

    private <T> Flux<T> throttled(ServerHttpRequest request, String what,
                                  java.util.function.Supplier<Flux<T>> source) {
        String ip = clientIp(request);
        return rateLimiter.tryAcquire(ip, what, REQUESTS_PER_MINUTE, 60)
                .flatMapMany(allowed -> allowed ? Flux.defer(source) : Flux.error(new NearbyRateLimitExceededException(
                        "Too many requests, please slow down and try again shortly")));
    }

    static String clientIp(ServerHttpRequest request) {
        String address = com.yowyob.tiibntick.common.net.ClientAddress.resolve(
                request.getHeaders().getFirst("X-Forwarded-For"),
                request.getRemoteAddress() != null && request.getRemoteAddress().getAddress() != null
                        ? request.getRemoteAddress().getAddress().getHostAddress() : null);
        return address != null ? address : "unknown";
    }
}
