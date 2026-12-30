package com.yowyob.tiibntick.core.administration.adapter.in.web;

import com.yowyob.tiibntick.core.administration.application.service.MoneyRulesService;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.MoneyRules;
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
 * The money rules of the platform (D-361, D-367, D-369, D-373). Read: {@code escrow-admin:read}; change:
 * {@code escrow-admin:manage} (platform administrator only), with a reason, journaled.
 */
@RestController
@RequestMapping("/api/v1/admin/money-rules")
@Tag(name = "Administration", description = "Cash variance, remit deadline, agency share, cash on delivery, cancellation fee")
public class MoneyRulesController {

    public record RulesView(BigDecimal cashVarianceThreshold, int cashRemitDeadlineHours, BigDecimal agencySharePercent,
                            BigDecimal codMaxAmount, BigDecimal cancellationFeePercent, int unpaidReminderDays) {
        static RulesView of(MoneyRules r) {
            return new RulesView(r.cashVarianceThreshold(), r.cashRemitDeadlineHours(), r.agencySharePercent(),
                    r.codMaxAmount(), r.cancellationFeePercent(), r.unpaidReminderDays());
        }
    }

    public record UpdateRequest(BigDecimal cashVarianceThreshold, Integer cashRemitDeadlineHours,
                                BigDecimal agencySharePercent, BigDecimal codMaxAmount,
                                BigDecimal cancellationFeePercent, Integer unpaidReminderDays, String reason) { }

    private final MoneyRulesService service;

    public MoneyRulesController(MoneyRulesService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(resource = "escrow-admin", action = "read")
    @Operation(summary = "The money rules of the platform")
    public Mono<RulesView> get(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return service.current(admin.tenantId()).map(RulesView::of);
    }

    @PutMapping
    @RequirePermission(resource = "escrow-admin", action = "manage")
    @Operation(summary = "Change the money rules; every field and the reason are mandatory")
    public Mono<RulesView> update(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                  @RequestBody UpdateRequest body) {
        if (body.cashRemitDeadlineHours() == null || body.unpaidReminderDays() == null) {
            return Mono.error(new MoneyRulesService.InvalidRulesException("Every rule must be given"));
        }
        return service.update(admin.tenantId(), new MoneyRules(body.cashVarianceThreshold(),
                body.cashRemitDeadlineHours(), body.agencySharePercent(), body.codMaxAmount(),
                body.cancellationFeePercent(), body.unpaidReminderDays()), body.reason(), admin.userId())
                .map(RulesView::of);
    }

    @ExceptionHandler(MoneyRulesService.InvalidRulesException.class)
    public Mono<ProblemDetail> invalid(MoneyRulesService.InvalidRulesException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
