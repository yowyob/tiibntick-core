package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.ratelimit.NearbyRateLimiter;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.PoolingSuggestionResponse;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManagePoolingUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Parcel pooling (D-246): two couriers whose routes cross, a relay point in between. The system suggests, each courier
 * answers; the parcel changes hands at the relay point and the first courier stays responsible until the second one
 * confirms reception.
 */
@Tag(name = "Link Pooling", description = "Parcel pooling between couriers through a relay point")
@RestController
@RequestMapping("/api/v1/platform/link/pooling")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class LinkPoolingController {

    private static final int SCANS_PER_HOUR = 30;

    private final ManagePoolingUseCase pooling;
    private final NearbyRateLimiter rateLimiter;

    @Operation(summary = "Look for relay points where I could hand a parcel over, or take one on (at most 3 new suggestions)")
    @PostMapping("/scan")
    @PreAuthorize("isAuthenticated()")
    public Mono<List<PoolingSuggestionResponse>> scan(@Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        UUID me = LinkCaller.actorId(user);
        return rateLimiter.tryAcquire(user.tenantId() + ":" + user.userId(), "pooling-scan", SCANS_PER_HOUR, 3600)
                .flatMap(allowed -> allowed ? pooling.scan(user.tenantId(), me)
                        : Mono.<List<com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion>>error(
                                new com.yowyob.tiibntick.core.linkback.domain.exception.NearbyRateLimitExceededException(
                                        "Too many pooling scans — try again later")))
                .map(list -> list.stream().map(s -> PoolingSuggestionResponse.of(s, me)).toList());
    }

    @Operation(summary = "My pooling suggestions, newest first")
    @GetMapping("/mine")
    public Flux<PoolingSuggestionResponse> mine(@RequestParam(value = "limit", defaultValue = "50") int limit,
                                                @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        UUID me = LinkCaller.actorId(user);
        return pooling.mine(user.tenantId(), me, limit).map(s -> PoolingSuggestionResponse.of(s, me));
    }

    @Operation(summary = "One of my pooling suggestions")
    @GetMapping("/{id}")
    public Mono<PoolingSuggestionResponse> get(@PathVariable UUID id, @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        UUID me = LinkCaller.actorId(user);
        return pooling.get(user.tenantId(), me, id).map(s -> PoolingSuggestionResponse.of(s, me));
    }

    @Operation(summary = "Accept a suggestion (both couriers must accept)")
    @PostMapping("/{id}/accept")
    @PreAuthorize("isAuthenticated()")
    public Mono<PoolingSuggestionResponse> accept(@PathVariable UUID id, @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        UUID me = LinkCaller.actorId(user);
        return pooling.answer(user.tenantId(), me, id, true).map(s -> PoolingSuggestionResponse.of(s, me));
    }

    @Operation(summary = "Decline a suggestion")
    @PostMapping("/{id}/decline")
    @PreAuthorize("isAuthenticated()")
    public Mono<PoolingSuggestionResponse> decline(@PathVariable UUID id, @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        UUID me = LinkCaller.actorId(user);
        return pooling.answer(user.tenantId(), me, id, false).map(s -> PoolingSuggestionResponse.of(s, me));
    }

    @Operation(summary = "Withdraw before the parcel has been left at the relay point")
    @PostMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public Mono<PoolingSuggestionResponse> cancel(@PathVariable UUID id, @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        UUID me = LinkCaller.actorId(user);
        return pooling.cancel(user.tenantId(), me, id).map(s -> PoolingSuggestionResponse.of(s, me));
    }

    @Operation(summary = "The courier who gives the parcel confirms it is at the relay point (checked against the delivery)")
    @PostMapping("/{id}/deposited")
    @PreAuthorize("isAuthenticated()")
    public Mono<PoolingSuggestionResponse> deposited(@PathVariable UUID id, @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        UUID me = LinkCaller.actorId(user);
        return pooling.confirmDeposit(user.tenantId(), me, id).map(s -> PoolingSuggestionResponse.of(s, me));
    }

    @Operation(summary = "The courier who takes the parcel confirms reception: the delivery changes courier")
    @PostMapping("/{id}/receive")
    @PreAuthorize("isAuthenticated()")
    public Mono<PoolingSuggestionResponse> receive(@PathVariable UUID id, @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        UUID me = LinkCaller.actorId(user);
        return pooling.confirmReception(user.tenantId(), me, id).map(s -> PoolingSuggestionResponse.of(s, me));
    }

    @Operation(summary = "Transfers expected at a relay point (relay-point staff)")
    @GetMapping("/hubs/{hubId}/expected")
    @com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission(resource = "delivery", action = "relay-handoff")
    public Flux<PoolingSuggestionResponse> expected(@PathVariable UUID hubId,
                                                    @RequestParam(value = "limit", defaultValue = "50") int limit,
                                                    @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        return pooling.expectedAt(user.tenantId(), hubId, limit).map(s -> PoolingSuggestionResponse.of(s, null));
    }
}
