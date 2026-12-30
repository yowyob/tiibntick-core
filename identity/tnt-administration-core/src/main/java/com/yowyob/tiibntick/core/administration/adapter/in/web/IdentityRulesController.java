package com.yowyob.tiibntick.core.administration.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.administration.application.service.IdentityRulesService;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityRules;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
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
 * The identity switches of the platform (D-262): who must have a verified identity to deliver, withdraw money or operate
 * a relay point. Permission {@code platform-options:identity-manage}, granted to no role: platform administrator only.
 */
@RestController
@RequestMapping("/api/v1/admin/identity-rules")
@Tag(name = "Administration", description = "Identity switches of the platform")
public class IdentityRulesController {

    public record RulesView(boolean requireIdentityForDelivery, Instant deliveryEffectiveAt,
                            boolean requireIdentityForWithdrawal, boolean requireIdentityForRelayOps) {
        static RulesView of(IdentityRules r) {
            return new RulesView(r.delivery(), r.deliveryEffectiveAt(), r.withdrawal(), r.relayOps());
        }
    }

    public record UpdateRequest(boolean requireIdentityForDelivery, Instant deliveryEffectiveAt,
                                boolean requireIdentityForWithdrawal, boolean requireIdentityForRelayOps, @Size(max = TntInputLimits.LONG_TEXT) String reason) { }

    private final IdentityRulesService service;

    public IdentityRulesController(IdentityRulesService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(resource = "platform-options", action = "identity-manage")
    @Operation(summary = "The identity switches of the current tenant")
    public Mono<RulesView> get(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return service.current(admin.tenantId()).map(RulesView::of);
    }

    @GetMapping("/preview")
    @RequirePermission(resource = "platform-options", action = "identity-manage")
    @Operation(summary = "How many people each rule would stop today (to read before switching it on)")
    public Mono<IdentityRulesService.Preview> preview(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return service.preview(admin.tenantId());
    }

    @PutMapping
    @RequirePermission(resource = "platform-options", action = "identity-manage")
    @Operation(summary = "Change the identity switches; the reason is mandatory, the start date (delivery) optional and in the future")
    public Mono<RulesView> update(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                  @Valid @RequestBody UpdateRequest body) {
        return service.update(admin.tenantId(), body.requireIdentityForDelivery(), body.deliveryEffectiveAt(),
                body.requireIdentityForWithdrawal(), body.requireIdentityForRelayOps(), body.reason(), admin.userId())
                .map(RulesView::of);
    }

    @ExceptionHandler(IdentityRulesService.InvalidRulesException.class)
    public Mono<ProblemDetail> invalid(IdentityRulesService.InvalidRulesException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
