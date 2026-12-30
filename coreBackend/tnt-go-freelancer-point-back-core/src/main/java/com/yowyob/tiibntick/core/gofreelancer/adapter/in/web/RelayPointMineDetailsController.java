package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.OpeningHoursDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointHoursService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.OpeningHours;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayPointVisuals;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Lot C-49 — opening hours and photos of the caller's own relay point, so that the owner's phone
 * reads them back from the server. 404 when the caller has no relay point.
 */
@RestController
@RequestMapping("/api/v1/gofp/relay-point-profiles/mine")
@RequiredArgsConstructor
public class RelayPointMineDetailsController {

    private final RelayPointAccessGuard guard;
    private final RelayPointHoursService service;

    /** The caller's current point, once he may read it (opening hours, visuals). */
    private Mono<GofpRelayPoint> mine(TntSecurityContext ctx) {
        return guard.currentWith(ctx, a -> a.hasPermission("relay-point", "read"));
    }

    /** The caller's current point, once he may manage it (replace the opening hours). */
    private Mono<GofpRelayPoint> mineToManage(TntSecurityContext ctx) {
        return guard.currentWith(ctx, a -> a.hasPermission("relay-point", "manage"));
    }

    @GetMapping("/opening-hours")
    public Mono<ResponseEntity<List<OpeningHours>>> getMyOpeningHours(
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return mine(ctx)
                .flatMap(rp -> service.hoursOf(rp.getCoreRelayPointId()).collectList())
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @PutMapping("/opening-hours")
    public Mono<ResponseEntity<List<OpeningHours>>> replaceMyOpeningHours(
            @RequestBody List<OpeningHoursDTO> week,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return mineToManage(ctx)
                .flatMap(rp -> service.replaceHours(rp.getCoreRelayPointId(), week).collectList()
                        .map(ResponseEntity::ok)
                        .onErrorResume(IllegalArgumentException.class,
                                e -> Mono.just(ResponseEntity.badRequest().<List<OpeningHours>>build())))
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    private com.yowyob.tiibntick.core.geo.application.service.RelayScheduleService schedules;

    /** D-374: hours, timezone and closures that the counter enforces. Optional (setter): absent, the routes answer 404. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setSchedules(com.yowyob.tiibntick.core.geo.application.service.RelayScheduleService schedules) {
        this.schedules = schedules;
    }

    private static final org.springframework.web.server.ResponseStatusException NO_SCHEDULES =
            new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,
                    "Opening schedules are not available");

    /** D-374: the opening schedule of the point (weekly hours with timezone, closures, open now / next opening). */
    @GetMapping("/schedule")
    public Mono<ResponseEntity<com.yowyob.tiibntick.core.geo.adapter.in.web.RelayScheduleController.ScheduleView>>
            getMySchedule(@CurrentUser(required = false) TntSecurityContext ctx) {
        if (schedules == null) {
            return Mono.error(NO_SCHEDULES);
        }
        return mine(ctx)
                .flatMap(rp -> com.yowyob.tiibntick.core.geo.adapter.in.web.RelayScheduleController
                        .view(rp.getCoreRelayPointId(), schedules))
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    /**
     * D-374: replaces the weekly hours enforced at the counter (timezone required with hours, {@code HH:mm}); empty
     * hours = always open. Same body as the platform administrator's route.
     */
    @PutMapping("/schedule")
    public Mono<ResponseEntity<com.yowyob.tiibntick.core.geo.adapter.in.web.RelayScheduleController.ScheduleView>>
            putMySchedule(
            @RequestBody com.yowyob.tiibntick.core.geo.adapter.in.web.RelayScheduleController.ScheduleRequest body,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        if (schedules == null) {
            return Mono.error(NO_SCHEDULES);
        }
        return mineToManage(ctx)
                .flatMap(rp -> com.yowyob.tiibntick.core.geo.adapter.in.web.RelayScheduleController
                        .save(rp.getCoreRelayPointId(), body, ctx != null ? ctx.userId() : null, schedules)
                        .then(Mono.defer(() -> com.yowyob.tiibntick.core.geo.adapter.in.web.RelayScheduleController
                                .view(rp.getCoreRelayPointId(), schedules))))
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    /** D-374: declares a closure of the point (holiday, works, leave): whole days, both bounds included. */
    @org.springframework.web.bind.annotation.PostMapping("/closures")
    public Mono<ResponseEntity<com.yowyob.tiibntick.core.geo.adapter.in.web.RelayScheduleController.ClosureDto>>
            addMyClosure(
            @RequestBody com.yowyob.tiibntick.core.geo.adapter.in.web.RelayScheduleController.ClosureRequest body,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        if (schedules == null) {
            return Mono.error(NO_SCHEDULES);
        }
        return mineToManage(ctx)
                .flatMap(rp -> schedules.addClosure(rp.getCoreRelayPointId(), body.startsOn(), body.endsOn(),
                        body.label(), body.reason(), ctx != null ? ctx.userId() : null))
                .map(com.yowyob.tiibntick.core.geo.adapter.in.web.RelayScheduleController.ClosureDto::of)
                .map(c -> ResponseEntity.status(org.springframework.http.HttpStatus.CREATED).body(c))
                .onErrorMap(IllegalArgumentException.class, e -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.BAD_REQUEST, e.getMessage(), e))
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    /** D-374: removes a closure of the caller's own point. */
    @org.springframework.web.bind.annotation.DeleteMapping("/closures/{closureId}")
    public Mono<ResponseEntity<Void>> deleteMyClosure(@org.springframework.web.bind.annotation.PathVariable java.util.UUID closureId,
                                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        if (schedules == null) {
            return Mono.error(NO_SCHEDULES);
        }
        return mineToManage(ctx)
                .flatMap(rp -> schedules.allClosures(rp.getCoreRelayPointId())
                        .filter(c -> closureId.equals(c.id())).hasElements()
                        .flatMap(own -> own ? schedules.deleteClosure(closureId).thenReturn(ResponseEntity.noContent().<Void>build())
                                : Mono.just(ResponseEntity.notFound().<Void>build())))
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @GetMapping("/visuals")
    public Mono<ResponseEntity<RelayPointVisuals>> getMyVisuals(
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return mine(ctx)
                .flatMap(rp -> service.visualsOf(rp.getCoreRelayPointId()))
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }
}
