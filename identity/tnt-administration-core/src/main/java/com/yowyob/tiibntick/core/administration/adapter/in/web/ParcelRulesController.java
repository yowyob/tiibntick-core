package com.yowyob.tiibntick.core.administration.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.administration.application.service.ParcelRulesService;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.ParcelRules;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Parcel rules (D-315): the fixed fee added to the delivery price when the sender changes the recipient after the
 * pickup, and the days after the deposit of the two reminders sent while a parcel waits at its relay. Permission {@code platform-options:parcel-rules-manage}, granted to no role: platform administrator only.
 */
@RestController
@RequestMapping("/api/v1/admin/parcel-rules")
@Tag(name = "Administration", description = "Fee added when the recipient of a parcel changes after the pickup")
public class ParcelRulesController {

    public record RulesView(BigDecimal recipientChangeFee, String currency, int firstEarlyReminderDay,
                            int secondEarlyReminderDay) {
        static RulesView of(ParcelRules r) {
            return new RulesView(r.recipientChangeFee(), r.currency(), r.firstEarlyReminderDay(),
                    r.secondEarlyReminderDay());
        }
    }

    /** The reminders are optional: absent = unchanged; 0 = no reminder. */
    public record UpdateRequest(BigDecimal recipientChangeFee, @Size(max = TntInputLimits.SHORT_TEXT) String currency, Integer firstEarlyReminderDay,
                                Integer secondEarlyReminderDay, @Size(max = TntInputLimits.LONG_TEXT) String reason) { }

    private final ParcelRulesService service;

    public ParcelRulesController(ParcelRulesService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(resource = "platform-options", action = "parcel-rules-manage")
    @Operation(summary = "The parcel rules of the current tenant")
    public Mono<RulesView> get(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return service.current(admin.tenantId()).map(RulesView::of);
    }

    @PutMapping
    @RequirePermission(resource = "platform-options", action = "parcel-rules-manage")
    @Operation(summary = "Change the parcel rules; the reason is mandatory")
    public Mono<RulesView> update(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                  @Valid @RequestBody UpdateRequest body) {
        return service.update(admin.tenantId(), body.recipientChangeFee(), body.currency(),
                body.firstEarlyReminderDay(), body.secondEarlyReminderDay(), body.reason(), admin.userId())
                .map(RulesView::of);
    }

    @ExceptionHandler(ParcelRulesService.InvalidRulesException.class)
    public Mono<ProblemDetail> invalid(ParcelRulesService.InvalidRulesException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
