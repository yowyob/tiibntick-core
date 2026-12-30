package com.yowyob.tiibntick.core.administration.adapter.in.web;

import com.yowyob.tiibntick.core.administration.application.service.DeliveryOpsRulesService;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules;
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
 * Delivery operating rules (wave 4): proof of delivery required to close, couriers notified per offer, indemnity ceiling,
 * declared value above which a verified identity is asked. Permission {@code platform-options:parcel-rules-manage},
 * granted to no role: platform administrator only.
 */
@RestController
@RequestMapping("/api/v1/admin/delivery-ops-rules")
@Tag(name = "Administration", description = "Proof of delivery, matching cap, indemnity ceiling, identity threshold")
public class DeliveryOpsRulesController {

    public record RulesView(boolean proofRequired, int matchingMaxNotified, BigDecimal compensationCap,
                            BigDecimal declaredValueIdentityThreshold, String currency) {
        static RulesView of(DeliveryOpsRules r) {
            return new RulesView(r.proofRequired(), r.matchingMaxNotified(), r.compensationCap(),
                    r.identityThreshold(), r.currency());
        }
    }

    public record UpdateRequest(Boolean proofRequired, Integer matchingMaxNotified, BigDecimal compensationCap,
                                BigDecimal declaredValueIdentityThreshold, String currency, String reason) { }

    private final DeliveryOpsRulesService service;

    public DeliveryOpsRulesController(DeliveryOpsRulesService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(resource = "platform-options", action = "parcel-rules-manage")
    @Operation(summary = "The delivery operating rules")
    public Mono<RulesView> get(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return service.current(admin.tenantId()).map(RulesView::of);
    }

    @PutMapping
    @RequirePermission(resource = "platform-options", action = "parcel-rules-manage")
    @Operation(summary = "Change those rules; every field and the reason are mandatory")
    public Mono<RulesView> update(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                  @RequestBody UpdateRequest body) {
        if (body.proofRequired() == null || body.matchingMaxNotified() == null || body.currency() == null) {
            return Mono.error(new DeliveryOpsRulesService.InvalidRulesException("Every rule must be given"));
        }
        return service.update(admin.tenantId(), new DeliveryOpsRules(body.proofRequired(), body.matchingMaxNotified(),
                body.compensationCap(), body.declaredValueIdentityThreshold(), body.currency()), body.reason(),
                admin.userId()).map(RulesView::of);
    }

    @ExceptionHandler(DeliveryOpsRulesService.InvalidRulesException.class)
    public Mono<ProblemDetail> invalid(DeliveryOpsRulesService.InvalidRulesException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
