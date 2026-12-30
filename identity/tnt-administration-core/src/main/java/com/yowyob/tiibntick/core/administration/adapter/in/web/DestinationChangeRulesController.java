package com.yowyob.tiibntick.core.administration.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.administration.application.service.ParcelRulesService;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.DestinationChangeRules;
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
 * How the fee of a change of place after the pickup is computed (D-342): the price of the kilometres the detour adds,
 * multiplied by the state of the road. Permission {@code platform-options:parcel-rules-manage}, granted to no role:
 * platform administrator only.
 */
@RestController
@RequestMapping("/api/v1/admin/destination-change-rules")
@Tag(name = "Administration", description = "Fee of a change of address or relay point after the pickup")
public class DestinationChangeRulesController {

    public record RulesView(int referenceSpeedKmh, BigDecimal maxRoadFactor, BigDecimal minimumFee, int consentMinutes) {
        static RulesView of(DestinationChangeRules r) {
            return new RulesView(r.referenceSpeedKmh(), r.maxRoadFactor(), r.minimumFee(), r.consentMinutes());
        }
    }

    public record UpdateRequest(Integer referenceSpeedKmh, BigDecimal maxRoadFactor, BigDecimal minimumFee,
                                Integer consentMinutes, @Size(max = TntInputLimits.LONG_TEXT) String reason) { }

    private final ParcelRulesService service;

    public DestinationChangeRulesController(ParcelRulesService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(resource = "platform-options", action = "parcel-rules-manage")
    @Operation(summary = "How the fee of a change of place after the pickup is computed")
    public Mono<RulesView> get(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return service.currentDestination(admin.tenantId()).map(RulesView::of);
    }

    @PutMapping
    @RequirePermission(resource = "platform-options", action = "parcel-rules-manage")
    @Operation(summary = "Change those rules; every field and the reason are mandatory")
    public Mono<RulesView> update(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                  @Valid @RequestBody UpdateRequest body) {
        if (body.referenceSpeedKmh() == null || body.consentMinutes() == null) {
            return Mono.error(new ParcelRulesService.InvalidRulesException("Every rule must be given"));
        }
        return service.updateDestination(admin.tenantId(), new DestinationChangeRules(body.referenceSpeedKmh(),
                body.maxRoadFactor(), body.minimumFee(), body.consentMinutes()), body.reason(), admin.userId())
                .map(RulesView::of);
    }

    @ExceptionHandler(ParcelRulesService.InvalidRulesException.class)
    public Mono<ProblemDetail> invalid(ParcelRulesService.InvalidRulesException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
