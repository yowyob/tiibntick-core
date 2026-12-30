package com.yowyob.tiibntick.core.administration.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.administration.application.service.AccountGateModeService;
import com.yowyob.tiibntick.core.administration.application.service.AccountGateModeService.GateView;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.config.TntUserGateProperties.Mode;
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
 * Mode of the person gate (D-313): OFF touches nothing, OBSERVE records people and logs what would be refused, ENFORCE
 * refuses banned, suspended and (for writes) restricted people. Permission {@code platform-options:account-gate-manage},
 * granted to no role: platform administrator only. A change takes effect on this instance at once and on the others
 * within 15 seconds.
 */
@RestController
@RequestMapping("/api/v1/admin/account-gate")
@Tag(name = "Administration", description = "Mode of the person gate")
public class AccountGateController {

    public record UpdateRequest(Mode mode, @Size(max = TntInputLimits.LONG_TEXT) String reason) { }

    private final AccountGateModeService service;

    public AccountGateController(AccountGateModeService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(resource = "platform-options", action = "account-gate-manage")
    @Operation(summary = "The mode of the person gate, where it comes from and the refusals counted by this instance")
    public Mono<GateView> get() {
        return service.view();
    }

    @PutMapping
    @RequirePermission(resource = "platform-options", action = "account-gate-manage")
    @Operation(summary = "Change the mode of the person gate; the reason is mandatory and the change is journaled")
    public Mono<GateView> update(@Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                 @Valid @RequestBody UpdateRequest body) {
        return service.change(body.mode(), body.reason(), admin.userId());
    }

    @ExceptionHandler(AccountGateModeService.InvalidGateChangeException.class)
    public Mono<ProblemDetail> invalid(AccountGateModeService.InvalidGateChangeException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
