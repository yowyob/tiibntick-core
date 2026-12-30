package com.yowyob.tiibntick.core.administration.adapter.in.web;

import com.yowyob.tiibntick.core.administration.application.service.MarketRulesService;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.MarketRules;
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
 * Market rules (D-372, D-383): the commission of the platform on a Market order and the days before a quote request
 * expires. Permission {@code market-commerce-admin:manage}, the one the Market administration already uses.
 */
@RestController
@RequestMapping("/api/v1/admin/market-rules")
@Tag(name = "Administration", description = "Commission of the platform on a Market order and quote expiry")
public class MarketRulesController {

    public record RulesView(BigDecimal commissionRate, int quoteExpiryDays) {
        static RulesView of(MarketRules r) {
            return new RulesView(r.commissionRate(), r.quoteExpiryDays());
        }
    }

    /** Absent = unchanged. */
    public record UpdateRequest(BigDecimal commissionRate, Integer quoteExpiryDays, String reason) { }

    private final MarketRulesService service;

    public MarketRulesController(MarketRulesService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(resource = "market-commerce-admin", action = "manage")
    @Operation(summary = "The Market rules of the current tenant")
    public Mono<RulesView> get(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return service.current(admin.tenantId()).map(RulesView::of);
    }

    @PutMapping
    @RequirePermission(resource = "market-commerce-admin", action = "manage")
    @Operation(summary = "Change the Market rules; the reason is mandatory")
    public Mono<RulesView> update(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                  @RequestBody UpdateRequest body) {
        return service.update(admin.tenantId(), body.commissionRate(), body.quoteExpiryDays(), body.reason(),
                admin.userId()).map(RulesView::of);
    }

    @ExceptionHandler(MarketRulesService.InvalidRulesException.class)
    public Mono<ProblemDetail> invalid(MarketRulesService.InvalidRulesException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
