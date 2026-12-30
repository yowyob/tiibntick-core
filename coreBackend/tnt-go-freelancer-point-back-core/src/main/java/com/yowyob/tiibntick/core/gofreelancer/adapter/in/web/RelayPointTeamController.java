package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointTeamService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * The team of the caller's current relay point (managers, counter operators, drivers) and the caller's own place in it.
 * Permissions {@code relay-point-team:read|manage} are checked by {@link RelayPointTeamService} against the caller's
 * authority on the point (owner by ownership, member by role); refusals are typed ({@code RelayTeamException}).
 */
@RestController
@RequestMapping("/api/v1/gofp/relay-point-profiles/mine")
@RequiredArgsConstructor
public class RelayPointTeamController {

    private final RelayPointTeamService service;

    public record RoleBody(@Size(max = TntInputLimits.SHORT_TEXT) String roleCode, @Size(max = TntInputLimits.SHORT_TEXT) String contractType) {}

    /** What the caller is on his current point: owner or not, his roles, his permissions (drives the screens' navigation). */
    @GetMapping("/place")
    public Mono<ResponseEntity<RelayPointTeamService.MyPlace>> place(@CurrentUser(required = false) TntSecurityContext ctx) {
        return service.myPlace(ctx).map(ResponseEntity::ok).defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @GetMapping("/team")
    public Flux<RelayPointTeamService.MemberView> team(@CurrentUser(required = false) TntSecurityContext ctx) {
        return service.list(ctx);
    }

    @PostMapping("/team")
    public Mono<ResponseEntity<RelayPointTeamService.MemberView>> add(
            @Valid @RequestBody RelayPointTeamService.NewMember body, @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.add(ctx, body).map(m -> ResponseEntity.status(HttpStatus.CREATED).body(m));
    }

    @PostMapping("/team/{memberId}/revoke")
    public Mono<ResponseEntity<Void>> revoke(@PathVariable UUID memberId, @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.revoke(ctx, memberId).then(Mono.just(ResponseEntity.noContent().<Void>build()));
    }

    @PostMapping("/team/{memberId}/role")
    public Mono<RelayPointTeamService.MemberView> changeRole(
            @PathVariable UUID memberId, @Valid @RequestBody RoleBody body, @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.changeRole(ctx, memberId, body.roleCode(), body.contractType());
    }
}
