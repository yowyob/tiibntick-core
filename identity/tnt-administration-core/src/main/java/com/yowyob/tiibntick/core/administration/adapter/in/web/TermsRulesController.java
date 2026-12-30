package com.yowyob.tiibntick.core.administration.adapter.in.web;

import com.yowyob.tiibntick.core.administration.application.service.TermsRulesService;
import com.yowyob.tiibntick.core.administration.application.service.TermsRulesService.TermsView;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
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
 * Version of the terms of use that people must have accepted before a sensitive action (D-377). Same permission as the
 * person gate, {@code platform-options:account-gate-manage}: platform administrator only.
 */
@RestController
@RequestMapping("/api/v1/admin/terms")
@Tag(name = "Administration", description = "Version of the terms of use required before a sensitive action")
public class TermsRulesController {

    /** {@code version} null or empty = require nothing. */
    public record UpdateRequest(String version, String reason) { }

    private final TermsRulesService service;

    public TermsRulesController(TermsRulesService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(resource = "platform-options", action = "account-gate-manage")
    @Operation(summary = "The required version of the terms and how many people have accepted it")
    public Mono<TermsView> get(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return service.view(admin.tenantId());
    }

    @PutMapping
    @RequirePermission(resource = "platform-options", action = "account-gate-manage")
    @Operation(summary = "Publish the version people must accept; the reason is mandatory and the change is journaled")
    public Mono<TermsView> update(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                  @RequestBody UpdateRequest body) {
        return service.change(admin.tenantId(), body.version(), body.reason(), admin.userId());
    }

    @ExceptionHandler(TermsRulesService.InvalidTermsException.class)
    public Mono<ProblemDetail> invalid(TermsRulesService.InvalidTermsException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
