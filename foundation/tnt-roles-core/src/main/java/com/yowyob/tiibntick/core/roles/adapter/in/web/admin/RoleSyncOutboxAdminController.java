package com.yowyob.tiibntick.core.roles.adapter.in.web.admin;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.api.ApiResponse;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.roles.adapter.in.web.admin.dto.RoleSyncOutboxEntryResponse;
import com.yowyob.tiibntick.core.roles.adapter.in.web.admin.dto.SupersedeDeadEntriesRequest;
import com.yowyob.tiibntick.core.roles.application.port.in.ManageRoleSyncOutboxUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Reading and closing the dead Kernel role-sync entries. Gated by {@code system:admin}, same
 * construction as {@link TntRoleAdminController}.
 *
 * <p>Answers the question the health indicator raises without answering: {@code /actuator/health}
 * reports {@code DEGRADED} and counts the dead entries per operation, but in production the
 * component details are hidden, so the only way to see <em>which</em> entries are dead was to
 * open the database. And once their work had been redone, the only way to make the service
 * healthy again was to delete the rows by hand — which throws away the evidence.
 */
@RestController
@RequestMapping("/api/v1/admin/role-sync-outbox")
@RequirePermission(resource = "system", action = "admin")
@Tag(name = "Role Sync Outbox Admin", description = "TNT_ADMIN-only reading and closing of dead role-sync entries")
public class RoleSyncOutboxAdminController {

    private final ManageRoleSyncOutboxUseCase useCase;

    public RoleSyncOutboxAdminController(ManageRoleSyncOutboxUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/dead")
    @Operation(summary = "List the oldest dead role-sync entries (bounded, payload omitted)")
    public Flux<RoleSyncOutboxEntryResponse> listDead(@RequestParam(defaultValue = "50") int limit) {
        return useCase.listDeadEntries(limit).map(RoleSyncOutboxEntryResponse::from);
    }

    @PostMapping("/dead/supersede")
    @Operation(summary = "Close dead entries whose work a later entry has done; the rows are kept")
    public Mono<ResponseEntity<ApiResponse<Map<String, Object>>>> supersede(
            @Valid @RequestBody SupersedeDeadEntriesRequest request) {
        return useCase.closeSupersededEntries(request.ids(), request.reason())
                .map(closed -> ResponseEntity.ok(ApiResponse.success(Map.of(
                        "requested", request.ids() == null ? 0 : request.ids().size(),
                        "closed", closed))));
    }
}
