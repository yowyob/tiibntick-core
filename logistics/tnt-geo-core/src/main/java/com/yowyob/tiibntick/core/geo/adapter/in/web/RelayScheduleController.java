package com.yowyob.tiibntick.core.geo.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.geo.application.service.RelayScheduleService;
import com.yowyob.tiibntick.core.geo.domain.model.RelayCalendar;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

/**
 * Opening hours, closures and holidays of the relays (D-374), for the administration of the platform.
 *
 * <ul>
 *   <li>{@code GET /api/v1/geo/relays/{relayId}/schedule}: any authenticated caller (apps show the hours);</li>
 *   <li>{@code PUT /api/v1/geo/relays/{relayId}/schedule}, {@code POST|GET /api/v1/geo/relay-closures},
 *       {@code DELETE /api/v1/geo/relay-closures/{id}}, {@code GET /api/v1/geo/relay-overrides} (journal of the
 *       counter-staff decisions that went against a rule): permission {@code relay:approve} (platform administrator).
 *       The operator of a relay point edits its own hours through the Go backend, with the same service.</li>
 * </ul>
 * A relay with no declared hours is always open. Hours are in minutes after local midnight, or {@code HH:mm}
 * ({@code 24:00} allowed for a closing at midnight).
 */
@Tag(name = "Geo Services", description = "Relay opening hours and closures")
@RestController
@RequestMapping("/api/v1/geo")
@SecurityRequirement(name = "bearerAuth")
public class RelayScheduleController {

    private final RelayScheduleService schedules;

    public RelayScheduleController(RelayScheduleService schedules) {
        this.schedules = schedules;
    }

    /** {@code opensAt} / {@code closesAt}: {@code HH:mm}. */
    public record HoursDto(int dayOfWeek, String opensAt, String closesAt) { }

    public record ScheduleRequest(String timezone, List<HoursDto> hours) { }

    public record ClosureRequest(UUID relayId, LocalDate startsOn, LocalDate endsOn, String label, String reason) { }

    public record ClosureDto(UUID id, UUID relayId, LocalDate startsOn, LocalDate endsOn, String label, String reason) {
        public static ClosureDto of(RelayCalendar.Closure c) {
            return new ClosureDto(c.id(), c.relayId(), c.startsOn(), c.endsOn(), c.label(), c.reason());
        }
    }

    public record ScheduleView(UUID relayId, String timezone, List<HoursDto> hours, List<ClosureDto> closures,
                               boolean openNow, Instant nextOpening, String closedBecause) { }

    @Operation(summary = "Opening hours, closures and state of a relay now")
    @GetMapping("/relays/{relayId}/schedule")
    public Mono<ScheduleView> get(@PathVariable UUID relayId) {
        return view(relayId, schedules);
    }

    public static Mono<ScheduleView> view(UUID relayId, RelayScheduleService schedules) {
        return Mono.zip(schedules.schedule(relayId).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()),
                        schedules.closures(relayId).collectList(), schedules.check(relayId, Instant.now()))
                .map(t -> {
                    var s = t.getT1().orElse(null);
                    return new ScheduleView(relayId, s != null ? s.timezone() : null,
                            s != null ? s.intervals().stream().map(RelayScheduleController::dto).toList() : List.of(),
                            t.getT2().stream().map(ClosureDto::of).toList(), t.getT3().open(),
                            t.getT3().nextOpening(), t.getT3().closedBecause());
                });
    }

    @Operation(summary = "Replace the weekly hours of a relay (administrator); empty hours = always open")
    @PutMapping("/relays/{relayId}/schedule")
    @RequirePermission(resource = "relay", action = "approve")
    public Mono<ScheduleView> put(@PathVariable UUID relayId, @RequestBody ScheduleRequest request,
                                  @CurrentUser(required = false) TntSecurityContext ctx) {
        return save(relayId, request, ctx != null ? ctx.userId() : null, schedules)
                .then(Mono.defer(() -> view(relayId, schedules)));
    }

    /** Shared with the operator route of the Go backend. */
    public static Mono<RelayCalendar.Schedule> save(UUID relayId, ScheduleRequest request, UUID actorId,
                                                    RelayScheduleService schedules) {
        try {
            List<RelayCalendar.Interval> hours = request.hours() == null ? List.of()
                    : request.hours().stream().map(h -> new RelayCalendar.Interval(h.dayOfWeek(), minutes(h.opensAt()),
                            minutes(h.closesAt()))).toList();
            if (!hours.isEmpty() && (request.timezone() == null || request.timezone().isBlank())) {
                throw new IllegalArgumentException("A timezone is required with the hours (e.g. Africa/Douala)");
            }
            return schedules.saveSchedule(relayId, request.timezone(), hours, actorId)
                    .onErrorMap(IllegalArgumentException.class,
                            e -> new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e));
        } catch (IllegalArgumentException | java.time.DateTimeException e) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e));
        }
    }

    @Operation(summary = "Closures and holidays not over (administrator); relayId filters one relay")
    @GetMapping("/relay-closures")
    @RequirePermission(resource = "relay", action = "approve")
    public Mono<List<ClosureDto>> closures(@RequestParam(required = false) UUID relayId) {
        return schedules.allClosures(relayId).map(ClosureDto::of).collectList();
    }

    @Operation(summary = "Counter-staff decisions that went against a rule (closed or full relay), newest first (administrator)")
    @GetMapping("/relay-overrides")
    @RequirePermission(resource = "relay", action = "approve")
    public Mono<List<RelayScheduleService.Override>> overrides(@RequestParam(required = false) UUID relayId,
                                                              @RequestParam(defaultValue = "100") int limit) {
        return schedules.overrides(relayId, limit).collectList();
    }

    @Operation(summary = "Declare a closure of a relay, or a holiday of the whole platform when relayId is absent")
    @PostMapping("/relay-closures")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(resource = "relay", action = "approve")
    public Mono<ClosureDto> addClosure(@RequestBody ClosureRequest request,
                                       @CurrentUser(required = false) TntSecurityContext ctx) {
        return schedules.addClosure(request.relayId(), request.startsOn(), request.endsOn(), request.label(),
                        request.reason(), ctx != null ? ctx.userId() : null)
                .map(ClosureDto::of)
                .onErrorMap(IllegalArgumentException.class,
                        e -> new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e));
    }

    @Operation(summary = "Remove a closure or a holiday (administrator)")
    @DeleteMapping("/relay-closures/{closureId}")
    @RequirePermission(resource = "relay", action = "approve")
    public Mono<Void> deleteClosure(@PathVariable UUID closureId) {
        return schedules.deleteClosure(closureId).flatMap(removed -> removed ? Mono.<Void>empty()
                : Mono.<Void>error(new ResponseStatusException(HttpStatus.NOT_FOUND, "No such closure")));
    }

    private static HoursDto dto(RelayCalendar.Interval i) {
        return new HoursDto(i.dayOfWeek(), hhmm(i.opensAt()), hhmm(i.closesAt()));
    }

    static String hhmm(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }

    static int minutes(String hhmm) {
        if (hhmm == null || !hhmm.matches("\\d{1,2}:\\d{2}")) {
            throw new IllegalArgumentException("Hours are written HH:mm, got " + hhmm);
        }
        String[] p = hhmm.split(":");
        int m = Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
        if (m > 1440 || Integer.parseInt(p[1]) > 59) {
            throw new IllegalArgumentException("Hours are between 00:00 and 24:00, got " + hhmm);
        }
        return m;
    }
}
