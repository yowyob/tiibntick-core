package com.yowyob.tiibntick.core.billing.report.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.billing.report.application.service.PlatformIndicatorsService;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

/** Indicators of the platform (D-384): permission {@code report:read}, the caller's own tenant. */
@RestController
@RequestMapping("/api/v1/admin/indicators")
@Tag(name = "Administration", description = "Indicators of the platform over a period")
public class PlatformIndicatorsController {

    private final PlatformIndicatorsService indicators;

    public PlatformIndicatorsController(PlatformIndicatorsService indicators) {
        this.indicators = indicators;
    }

    @GetMapping
    @RequirePermission(resource = "report", action = "read")
    @Operation(summary = "Volume, failure rate, punctuality, revenue, open debts, unpaid settlements, open money cases")
    public Mono<PlatformIndicatorsService.Indicators> get(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) UUID organizationId) {
        return indicators.compute(user.tenantId(), from, to, organizationId);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Mono<ProblemDetail> invalid(IllegalArgumentException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
