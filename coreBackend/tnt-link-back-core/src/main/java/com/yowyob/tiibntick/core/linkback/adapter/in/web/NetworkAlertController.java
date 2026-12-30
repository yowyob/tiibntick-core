package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.ratelimit.NearbyRateLimiter;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.ReportNetworkAlertRequest;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.NetworkAlertResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.NetworkAlertResponseMapper;
import com.yowyob.tiibntick.core.linkback.application.port.in.ConfirmNetworkAlertUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkAlertsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ReportNetworkAlertUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ResolveNetworkAlertUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.command.ReportNetworkAlertCommand;
import com.yowyob.tiibntick.core.linkback.domain.exception.NearbyRateLimitExceededException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Generic Link business API for community-reported network alerts — the single
 * entry point the Link BFF calls; this is genuinely new Link domain logic, not
 * a proxy over an existing L2-L5 module.
 *
 * <p>Endpoints require authentication ({@code @CurrentUser}) but no additional
 * {@code @RequirePermission} gate in this first pass — any authenticated Link
 * actor may report/confirm/resolve a community alert. Finer-grained authorization
 * (e.g. restricting resolve to staff roles) is a deliberate future refinement,
 * not implemented here to avoid touching the shared {@code TntRole} permission
 * vocabulary before it's actually needed.
 *
 * @author Dilane PAFE
 */
@Tag(name = "Link Network Alerts", description = "Community-reported traffic alerts for the TiiBnTick Link network")
@RestController
@RequestMapping("/api/v1/platform/link/alerts")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class NetworkAlertController {

    private final ReportNetworkAlertUseCase reportUseCase;
    private final ConfirmNetworkAlertUseCase confirmUseCase;
    private final ResolveNetworkAlertUseCase resolveUseCase;
    private final QueryNetworkAlertsUseCase queryUseCase;
    private final NearbyRateLimiter nearbyRateLimiter;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.ModerateNetworkAlertUseCase moderateUseCase;

    @Operation(summary = "Report a new network alert (pothole, flooding, road closure...)")
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public Mono<NetworkAlertResponse> report(
            @Valid @RequestBody ReportNetworkAlertRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        ReportNetworkAlertCommand command = new ReportNetworkAlertCommand(
                currentUser.tenantId(),
                resolveActorId(currentUser),
                request.type(),
                request.description(),
                GeoPoint.of(request.latitude(), request.longitude()),
                request.severity());
        return limited(currentUser, "alert-report", REPORTS_PER_HOUR, () -> reportUseCase.report(command))
                .map(NetworkAlertResponseMapper::toResponse);
    }

    @Operation(summary = "Confirm (community upvote) an existing alert")
    @PostMapping("/{alertId}/confirm")
    @PreAuthorize("isAuthenticated()")
    public Mono<NetworkAlertResponse> confirm(
            @PathVariable UUID alertId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return limited(currentUser, "alert-confirm", CONFIRMS_PER_HOUR,
                () -> confirmUseCase.confirm(currentUser.tenantId(), resolveActorId(currentUser), alertId))
                .map(NetworkAlertResponseMapper::toResponse);
    }

    @Operation(summary = "Close an alert the caller reported (the issue is fixed / no longer relevant)")
    @PostMapping("/{alertId}/resolve")
    @PreAuthorize("isAuthenticated()")
    public Mono<NetworkAlertResponse> resolve(
            @PathVariable UUID alertId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return resolveUseCase.resolve(currentUser.tenantId(), resolveActorId(currentUser), alertId)
                .map(NetworkAlertResponseMapper::toResponse);
    }

    @Operation(summary = "Get an alert by id")
    @GetMapping("/{alertId}")
    public Mono<NetworkAlertResponse> getById(
            @PathVariable UUID alertId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return queryUseCase.findById(currentUser.tenantId(), alertId).map(NetworkAlertResponseMapper::toResponse);
    }

    @Operation(summary = "Find active alerts near a location (capped at "
            + "NetworkAlertR2dbcRepository.MAX_NEARBY_RESULTS results, throttled per user — Phase 0 stop-gap)")
    @GetMapping("/nearby")
    public Flux<NetworkAlertResponse> nearby(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "5") double radiusKm,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return nearbyRateLimiter.tryAcquire(currentUser.tenantId(), currentUser.userId(), "alerts")
                .flatMapMany(allowed -> allowed
                        ? queryUseCase.findActiveNearby(currentUser.tenantId(), GeoPoint.of(lat, lng), radiusKm)
                                .map(NetworkAlertResponseMapper::toResponse)
                        : Flux.error(new NearbyRateLimitExceededException(
                                "Too many /nearby requests — please slow down and try again shortly")));
    }

    @Operation(summary = "Moderation: remove an alert from the map, with a reason (administrator)")
    @PostMapping("/{alertId}/archive")
    @com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission(resource = "gofp-admin", action = "manage")
    public Mono<NetworkAlertResponse> archive(
            @PathVariable UUID alertId,
            @Valid @RequestBody com.yowyob.tiibntick.core.linkback.adapter.in.web.request.ArchiveAlertRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return moderateUseCase.archive(currentUser.tenantId(), resolveActorId(currentUser), alertId, request.reason())
                .map(NetworkAlertResponseMapper::toResponse);
    }

    private static final int REPORTS_PER_HOUR = 10;
    private static final int CONFIRMS_PER_HOUR = 60;

    /** Runs the write only if the caller still has budget for it this hour; otherwise answers 429. */
    private <T> Mono<T> limited(TntUserIdentity user, String what, int perHour,
                                java.util.function.Supplier<Mono<T>> action) {
        return nearbyRateLimiter.tryAcquire(user.tenantId() + ":" + user.userId(), what, perHour, 3600)
                .flatMap(allowed -> allowed
                        ? Mono.defer(action)
                        : Mono.error(new NearbyRateLimitExceededException(
                                "Too many requests for this action, please wait a little")));
    }

    private UUID resolveActorId(TntUserIdentity currentUser) {
        return currentUser.userId();
    }
}
