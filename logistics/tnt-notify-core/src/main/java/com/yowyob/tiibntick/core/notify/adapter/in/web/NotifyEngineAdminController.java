package com.yowyob.tiibntick.core.notify.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.notify.application.service.engine.NotifyRule;
import com.yowyob.tiibntick.core.notify.application.service.engine.NotifySettings;
import com.yowyob.tiibntick.core.notify.application.service.engine.NotifySupervisionService;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The administration of the automatic sending system (LA-2, D-273): settings and rules ({@code platform-options:notify-manage}),
 * outbox, replay, cancellation and statistics ({@code notify:supervise}). Both permissions are granted to no role:
 * platform administrator only. Every change needs a reason and is journaled.
 */
@RestController
@RequestMapping("/api/v1/admin/notification-engine")
@Tag(name = "Notification administration", description = "Settings, rules and outbox of the automatic sending system")
public class NotifyEngineAdminController {

    public record SettingsBody(boolean enabled, Set<String> channelsOff, boolean quietEnabled, int quietStartHour,
                               int quietEndHour, @Size(max = TntInputLimits.SHORT_TEXT) String zone, int hourlyCap, int burstThreshold, int burstWindowSeconds,
                               int dedupeSeconds, int maxAttempts, int backoffSeconds, int failureAlertPercent,
                               int failureAlertMinVolume, @Size(max = TntInputLimits.LONG_TEXT) String reason) {
        NotifySettings toSettings() {
            return new NotifySettings(enabled, channelsOff == null ? Set.of() : channelsOff, quietEnabled, quietStartHour,
                    quietEndHour, zone, hourlyCap, burstThreshold, burstWindowSeconds, dedupeSeconds, maxAttempts,
                    backoffSeconds, failureAlertPercent, failureAlertMinVolume);
        }
    }

    public record RuleBody(@Size(max = TntInputLimits.MEDIUM_TEXT) String eventKey, boolean enabled, @Size(max = TntInputLimits.SHORT_TEXT) String kind, List<String> channels, boolean bypassQuiet,
                           Integer dedupeSeconds, @Size(max = TntInputLimits.LONG_TEXT) String description, @Size(max = TntInputLimits.LONG_TEXT) String reason) {
        NotifyRule toRule() {
            return new NotifyRule(eventKey, enabled, kind, channels == null ? List.of() : channels, bypassQuiet,
                    dedupeSeconds, description);
        }
    }

    public record ReasonBody(@Size(max = TntInputLimits.LONG_TEXT) String reason) { }

    private final ObjectProvider<NotifySupervisionService> service;

    public NotifyEngineAdminController(ObjectProvider<NotifySupervisionService> service) {
        this.service = service;
    }

    private NotifySupervisionService svc() {
        NotifySupervisionService s = service.getIfAvailable();
        if (s == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The automatic sending system is not active");
        }
        return s;
    }

    @GetMapping("/settings")
    @RequirePermission(resource = "platform-options", action = "notify-manage")
    @Operation(summary = "Settings of the automatic sending system")
    public Mono<NotifySettings> settings() {
        return Mono.defer(() -> svc().settings());
    }

    @PutMapping("/settings")
    @RequirePermission(resource = "platform-options", action = "notify-manage")
    @Operation(summary = "Change the settings; the reason is mandatory and the change is journaled")
    public Mono<NotifySettings> update(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                       @Valid @RequestBody SettingsBody body) {
        return Mono.defer(() -> svc().updateSettings(body.toSettings(), body.reason(), admin.userId()));
    }

    @GetMapping("/rules")
    @RequirePermission(resource = "platform-options", action = "notify-manage")
    @Operation(summary = "The rules catalogue")
    public Mono<List<NotifyRule>> rules() {
        return Mono.defer(() -> svc().rules());
    }

    @PutMapping("/rules")
    @RequirePermission(resource = "platform-options", action = "notify-manage")
    @Operation(summary = "Create or change a rule")
    public Mono<NotifyRule> upsertRule(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                       @Valid @RequestBody RuleBody body) {
        return Mono.defer(() -> svc().upsertRule(body.toRule(), body.reason(), admin.userId()));
    }

    @DeleteMapping("/rules")
    @RequirePermission(resource = "platform-options", action = "notify-manage")
    @Operation(summary = "Delete a rule")
    public Mono<Void> deleteRule(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                 @RequestParam String eventKey, @RequestParam String reason) {
        return Mono.defer(() -> svc().deleteRule(eventKey, reason, admin.userId()))
                .flatMap(deleted -> deleted ? Mono.<Void>empty()
                        : Mono.<Void>error(new ResponseStatusException(HttpStatus.NOT_FOUND, "No such rule")));
    }

    @GetMapping("/outbox")
    @RequirePermission(resource = "notify", action = "supervise")
    @Operation(summary = "The outbox, newest first; filter by status")
    public Flux<NotifySupervisionService.OutboxView> outbox(@RequestParam(required = false) String status,
                                                            @RequestParam(defaultValue = "50") int limit,
                                                            @RequestParam(defaultValue = "0") int offset) {
        return Flux.defer(() -> svc().outbox(status, limit, offset));
    }

    @PostMapping("/outbox/{id}/replay")
    @RequirePermission(resource = "notify", action = "supervise")
    @Operation(summary = "Send again a message that was given up on")
    public Mono<Void> replay(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin, @PathVariable UUID id,
                             @Valid @RequestBody ReasonBody body) {
        return Mono.defer(() -> svc().replay(id, body.reason(), admin.userId())).flatMap(done -> done ? Mono.<Void>empty()
                : Mono.<Void>error(new ResponseStatusException(HttpStatus.CONFLICT,
                        "Only a given-up message that still has its content can be replayed")));
    }

    @PostMapping("/outbox/{id}/cancel")
    @RequirePermission(resource = "notify", action = "supervise")
    @Operation(summary = "Cancel a message that has not been sent yet")
    public Mono<Void> cancel(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin, @PathVariable UUID id,
                             @Valid @RequestBody ReasonBody body) {
        return Mono.defer(() -> svc().cancel(id, body.reason(), admin.userId())).flatMap(done -> done ? Mono.<Void>empty()
                : Mono.<Void>error(new ResponseStatusException(HttpStatus.CONFLICT, "This message cannot be cancelled")));
    }

    @GetMapping("/stats")
    @RequirePermission(resource = "notify", action = "supervise")
    @Operation(summary = "Statistics of the last hours: by status, top messages, failure rate, last alarm")
    public Mono<NotifySupervisionService.Stats> stats(@RequestParam(defaultValue = "24") int hours) {
        return Mono.defer(() -> svc().stats(hours));
    }

    @ExceptionHandler(NotifySupervisionService.InvalidRequestException.class)
    public Mono<ProblemDetail> invalid(NotifySupervisionService.InvalidRequestException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
