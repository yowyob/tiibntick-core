package com.yowyob.tiibntick.core.administration.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.administration.application.service.HandoverRulesService;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.HandoverCodeRules;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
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
 * Limits on wrong handover codes (D-269): attempts before a block, block duration, alert threshold. Permission
 * {@code platform-options:handover-manage}, granted to no role: platform administrator only.
 */
@RestController
@RequestMapping("/api/v1/admin/handover-code-rules")
@Tag(name = "Administration", description = "Limits on wrong handover codes")
public class HandoverRulesController {

    public record RulesView(int maxAttempts, int blockMinutes, int alertThreshold) {
        static RulesView of(HandoverCodeRules r) {
            return new RulesView(r.maxAttempts(), r.blockMinutes(), r.alertThreshold());
        }
    }

    public record UpdateRequest(int maxAttempts, int blockMinutes, int alertThreshold, @Size(max = TntInputLimits.LONG_TEXT) String reason) { }

    private final HandoverRulesService service;

    public HandoverRulesController(HandoverRulesService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(resource = "platform-options", action = "handover-manage")
    @Operation(summary = "The handover-code limits of the current tenant")
    public Mono<RulesView> get(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return service.current(admin.tenantId()).map(RulesView::of);
    }

    @PutMapping
    @RequirePermission(resource = "platform-options", action = "handover-manage")
    @Operation(summary = "Change the handover-code limits; the reason is mandatory")
    public Mono<RulesView> update(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                  @Valid @RequestBody UpdateRequest body) {
        return service.update(admin.tenantId(), body.maxAttempts(), body.blockMinutes(), body.alertThreshold(),
                body.reason(), admin.userId()).map(RulesView::of);
    }

    @ExceptionHandler(HandoverRulesService.InvalidRulesException.class)
    public Mono<ProblemDetail> invalid(HandoverRulesService.InvalidRulesException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
