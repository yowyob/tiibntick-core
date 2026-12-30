package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.ratelimit.NearbyRateLimiter;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.MapLayersResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.NetworkAlertResponseMapper;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.NetworkNodeResponseMapper;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryMapLayersUseCase;
import com.yowyob.tiibntick.core.linkback.application.service.NetworkMapQueryService;
import com.yowyob.tiibntick.core.linkback.domain.exception.NearbyRateLimitExceededException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/** The map layer by layer, in one round trip: nodes, alerts and beacons inside a box. */
@Tag(name = "Link Map Layers", description = "Nodes, alerts and beacons of a map box in one call")
@RestController
@RequestMapping("/api/v1/platform/link/map")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class LinkMapController {

    private final QueryMapLayersUseCase layersUseCase;
    private final NearbyRateLimiter rateLimiter;

    @Operation(summary = "Layers of a map box: layers=nodes,alerts,beacons (default all), kinds=node kinds (default all)")
    @GetMapping("/layers")
    @PreAuthorize("isAuthenticated()")
    public Mono<MapLayersResponse> layers(
            @RequestParam double minLat, @RequestParam double minLng,
            @RequestParam double maxLat, @RequestParam double maxLng,
            @RequestParam(value = "layers", required = false) String layers,
            @RequestParam(value = "kinds", required = false) String kinds,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return rateLimiter.tryAcquire(currentUser.tenantId(), currentUser.userId(), "layers")
                .flatMap(allowed -> allowed
                        ? layersUseCase.layers(currentUser.tenantId(), LinkCaller.viewer(currentUser), minLat, minLng,
                                maxLat, maxLng, NetworkMapQueryService.parseLayers(layers),
                                NetworkNodeController.parseKinds(kinds))
                        : Mono.error(new NearbyRateLimitExceededException(
                                "Too many /layers requests — please slow down and try again shortly")))
                .map(l -> new MapLayersResponse(
                        l.nodes().stream().map(NetworkNodeResponseMapper::toResponse).toList(),
                        l.alerts().stream().map(NetworkAlertResponseMapper::toResponse).toList(),
                        l.beacons().stream().map(NetworkNodeResponseMapper::toResponse).toList()));
    }
}
