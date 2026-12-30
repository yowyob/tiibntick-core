package com.yowyob.tiibntick.core.roles.adapter.in.web.admin;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.roles.adapter.in.web.admin.dto.GrantPlatformAdminRequest;
import com.yowyob.tiibntick.core.roles.adapter.in.web.admin.dto.PlatformAdminGrantResponse;
import com.yowyob.tiibntick.core.roles.application.port.in.ManagePlatformAdminsUseCase;
import com.yowyob.tiibntick.core.roles.application.service.PlatformAdminCallers;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * TiiBnTick platform administrators (TNT_ADMIN), held by the Core registry whatever the tenant of the login
 * (decisions D-159 to D-175, {@code docs/architecture/chantiers/registre-administrateurs-plateforme.md}).
 * Gated by {@code system:admin}, which only an administrator holds; the finer rule (the protected grant of a first
 * administrator cannot be revoked) is enforced by the service.
 *
 * @author MANFOUO Braun
 */
@RestController
@RequestMapping("/api/v1/admin/platform-admins")
@RequirePermission(resource = "system", action = "admin")
@Tag(name = "Platform Admins", description = "TNT_ADMIN registry: grant, revoke (first administrators are protected)")
public class PlatformAdminController {

    private final ManagePlatformAdminsUseCase admins;

    public PlatformAdminController(ManagePlatformAdminsUseCase admins) {
        this.admins = admins;
    }

    @GetMapping
    @Operation(summary = "List the TNT_ADMIN grants (active, or the whole history)")
    public Mono<List<PlatformAdminGrantResponse>> list(
            @RequestParam(name = "includeRevoked", defaultValue = "false") boolean includeRevoked) {
        return admins.list(includeRevoked).map(this::view).collectList();
    }

    @GetMapping("/{grantId}")
    @Operation(summary = "One TNT_ADMIN grant")
    public Mono<PlatformAdminGrantResponse> get(@PathVariable UUID grantId) {
        return admins.find(grantId).map(this::view);
    }

    @PostMapping
    @Operation(summary = "Grant TNT_ADMIN to a Kernel user (no membership of the platform tenant needed)")
    public Mono<ResponseEntity<PlatformAdminGrantResponse>> grant(@Valid @RequestBody GrantPlatformAdminRequest body) {
        return caller().flatMap(c -> admins.grant(c, body == null ? null : body.targetUserId(), body == null ? null : body.targetEmail()))
                .map(g -> ResponseEntity.status(HttpStatus.CREATED).body(view(g)));
    }

    @DeleteMapping("/{grantId}")
    @Operation(summary = "Revoke an ASSIGNED TNT_ADMIN grant (a first administrator's grant answers 409)")
    public Mono<PlatformAdminGrantResponse> revoke(@PathVariable UUID grantId,
                                                   @RequestParam(name = "reason", required = false) String reason) {
        return caller().flatMap(c -> admins.revoke(c, grantId, reason)).map(this::view);
    }

    private Mono<ManagePlatformAdminsUseCase.Caller> caller() {
        return PlatformAdminCallers.current(admins).switchIfEmpty(Mono.error(
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required")));
    }

    private PlatformAdminGrantResponse view(com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant g) {
        return PlatformAdminGrantResponse.of(g, admins.firstAdminUserIds());
    }
}
