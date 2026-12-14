package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.AdminAccountService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.client.ClientStatus;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Status of a client for the platform administrators. These three routes used to answer 200 without changing
 * anything; they now change the status of the client and of its user mirror, and are journaled.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/admin/tnt-go-freelancer/clients")
@RequiredArgsConstructor
@RequirePermission(resource = "gofp-admin", action = "manage")
public class AdminClientController {

    private final AdminAccountService accounts;

    @PutMapping("/{id}/suspend")
    public Mono<ResponseEntity<Void>> suspendClient(@PathVariable UUID id, @RequestParam(required = false) String loginUrl,
                                                    @RequestParam(required = false) String reason,
                                                    @Parameter(hidden = true) @CurrentUser(required = false) TntSecurityContext ctx) {
        return change(id, ClientStatus.SUSPENDED, reason, ctx);
    }

    @PutMapping("/{id}/revoke")
    public Mono<ResponseEntity<Void>> revokeClient(@PathVariable UUID id, @RequestParam(required = false) String loginUrl,
                                                   @RequestParam(required = false) String reason,
                                                   @Parameter(hidden = true) @CurrentUser(required = false) TntSecurityContext ctx) {
        return change(id, ClientStatus.REVOKED, reason, ctx);
    }

    @PutMapping("/{id}/activate")
    public Mono<ResponseEntity<Void>> activateClient(@PathVariable UUID id, @RequestParam(required = false) String loginUrl,
                                                     @RequestParam(required = false) String reason,
                                                     @Parameter(hidden = true) @CurrentUser(required = false) TntSecurityContext ctx) {
        return change(id, ClientStatus.ACTIVE, reason, ctx);
    }

    private Mono<ResponseEntity<Void>> change(UUID id, ClientStatus status, String reason, TntSecurityContext ctx) {
        log.info("Admin {} sets client {} to {}", ctx == null ? null : ctx.userId(), id, status);
        return accounts.setClientStatus(id, status, ctx == null ? null : ctx.userId(), reason)
                .thenReturn(ResponseEntity.ok().<Void>build());
    }
}
