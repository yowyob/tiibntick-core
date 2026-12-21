package com.yowyob.tiibntick.core.roles.adapter.in.web.admin.dto;

import com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * One TNT_ADMIN grant as exposed by {@code /api/v1/admin/platform-admins} (decisions D-159 to D-175, D-215).
 * {@code protectedGrant} tells the administration platform not to offer a revocation (D-215).
 *
 * @author MANFOUO Braun
 */
public record PlatformAdminGrantResponse(
        UUID id, String roleCode, UUID userId, String grantKind, UUID grantedBy, UUID sourceTenantId,
        boolean protectedGrant, boolean active, Instant grantedAt, Instant revokedAt, UUID revokedBy,
        String revokeReason) {

    public static PlatformAdminGrantResponse of(PlatformRoleGrant g, Set<UUID> firstAdminUserIds) {
        return new PlatformAdminGrantResponse(g.id(), g.roleCode(), g.userId(), g.kind().name(), g.grantedBy(),
                g.sourceTenantId(), g.isProtected(firstAdminUserIds), g.active(), g.grantedAt(), g.revokedAt(),
                g.revokedBy(), g.revokeReason());
    }
}
