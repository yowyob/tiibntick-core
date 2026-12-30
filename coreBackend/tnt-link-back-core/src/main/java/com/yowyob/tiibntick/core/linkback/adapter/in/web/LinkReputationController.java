package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.CreateChallengeRequest;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.ChallengeProgressResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.ChallengeResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.HubPresenceResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.ZoneRankResponse;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageProximityUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageReputationUseCase;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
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

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Reputation by zone, geographic challenges and relay-point presence (D-247). */
@Tag(name = "Link Reputation", description = "Zone rankings, geographic challenges, relay-point presence")
@RestController
@RequestMapping("/api/v1/platform/link")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class LinkReputationController {

    private final ManageReputationUseCase reputation;
    private final ManageProximityUseCase proximity;

    @Operation(summary = "The couriers with the most verified deliveries in a zone over the last days")
    @GetMapping("/leaderboard/zones/{zoneId}")
    public Flux<ZoneRankResponse> zoneRanking(@PathVariable UUID zoneId,
                                              @RequestParam(value = "days", defaultValue = "30") int days,
                                              @RequestParam(value = "limit", defaultValue = "10") int limit,
                                              @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        Instant to = Instant.now();
        Instant from = to.minus(Duration.ofDays(Math.min(Math.max(days, 1), 366)));
        return reputation.zoneRanking(user.tenantId(), zoneId, from, to, limit).map(r -> ZoneRankResponse.of(r, LinkCaller.viewer(user)));
    }

    @Operation(summary = "Challenges still open, in one zone or in all")
    @GetMapping("/challenges")
    public Flux<ChallengeResponse> challenges(@RequestParam(value = "zoneId", required = false) UUID zoneId,
                                              @RequestParam(value = "limit", defaultValue = "50") int limit,
                                              @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        return reputation.openChallenges(user.tenantId(), zoneId, limit).map(ChallengeResponse::of);
    }

    @Operation(summary = "My progress in the open challenges")
    @GetMapping("/challenges/mine")
    public Mono<List<ChallengeProgressResponse>> mine(@RequestParam(value = "zoneId", required = false) UUID zoneId,
                                                      @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        return reputation.myProgress(user.tenantId(), LinkCaller.actorId(user), zoneId)
                .map(list -> list.stream().map(ChallengeProgressResponse::of).toList());
    }

    @Operation(summary = "Ranking of a challenge")
    @GetMapping("/challenges/{id}/ranking")
    public Flux<ZoneRankResponse> challengeRanking(@PathVariable UUID id,
                                                   @RequestParam(value = "limit", defaultValue = "10") int limit,
                                                   @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        return reputation.challengeRanking(user.tenantId(), id, limit).map(r -> ZoneRankResponse.of(r, LinkCaller.viewer(user)));
    }

    @Operation(summary = "Create a geographic challenge (administrators)")
    @PostMapping("/challenges")
    @RequirePermission(resource = "gofp-admin", action = "manage")
    public Mono<ChallengeResponse> create(@Valid @RequestBody CreateChallengeRequest request,
                                          @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        return reputation.createChallenge(user.tenantId(), request.zoneId(), request.title(), request.description(),
                        request.target(), request.rewardPoints(), request.startsAt(), request.endsAt(), LinkCaller.actorId(user))
                .map(ChallengeResponse::of);
    }

    @Operation(summary = "Cancel a challenge (administrators)")
    @PostMapping("/challenges/{id}/cancel")
    @RequirePermission(resource = "gofp-admin", action = "manage")
    public Mono<ChallengeResponse> cancel(@PathVariable UUID id, @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        return reputation.cancelChallenge(user.tenantId(), id).map(ChallengeResponse::of);
    }

    @Operation(summary = "Couriers at a relay point now (relay-point staff)")
    @GetMapping("/hubs/{hubId}/presence")
    @RequirePermission(resource = "delivery", action = "relay-handoff")
    public Flux<HubPresenceResponse> presence(@PathVariable UUID hubId, @Parameter(hidden = true) @CurrentUser TntUserIdentity user) {
        return proximity.presentAt(user.tenantId(), hubId).map(HubPresenceResponse::of);
    }
}
