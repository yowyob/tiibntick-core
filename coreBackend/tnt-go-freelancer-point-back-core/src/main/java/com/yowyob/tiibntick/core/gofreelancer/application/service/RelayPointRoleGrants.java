package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.roles.application.port.in.AssignTntRoleUseCase;
import com.yowyob.tiibntick.core.roles.application.port.in.RevokeTntRoleUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Grants and revokes the TiiBnTick roles of a relay point, <b>best-effort</b>: like the CLIENT and FREELANCER roles at
 * profile creation, a failure (the Kernel being unreachable, an unknown role) is logged and never prevents the profile,
 * the point or the team member from being saved. POINT itself decides from the team table (see
 * {@code RelayPointAccessGuard}), so a missed grant is repaired by the next reconciliation without locking anyone out.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RelayPointRoleGrants {

    private final AssignTntRoleUseCase assign;
    private final RevokeTntRoleUseCase revoke;

    /** The assignment id of the granted (or already held) role; empty when the grant failed. */
    public Mono<UUID> grant(UUID tenantId, UUID userId, String roleCode, UUID scopeId) {
        if (tenantId == null || userId == null || scopeId == null) {
            log.warn("{} not granted to {}: tenant, user or scope missing", roleCode, userId);
            return Mono.empty();
        }
        return assign.assignRole(tenantId, userId, roleCode, scopeId)
                .map(result -> result.assignmentId())
                .onErrorResume(err -> {
                    log.warn("{} role assignment failed for {} (scope {}) — best-effort, continuing: {}",
                            roleCode, userId, scopeId, err.getMessage());
                    return Mono.empty();
                });
    }

    public Mono<Void> revoke(UUID tenantId, UUID assignmentId) {
        if (tenantId == null || assignmentId == null) {
            return Mono.empty();
        }
        return revoke.revokeAssignment(tenantId, assignmentId)
                .onErrorResume(err -> {
                    log.warn("Role assignment {} not revoked — best-effort, continuing: {}", assignmentId, err.getMessage());
                    return Mono.empty();
                });
    }
}
