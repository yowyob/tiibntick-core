package com.yowyob.tiibntick.core.roles.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * One grant of a platform role (TNT_ADMIN today) in the Core registry {@code tnt_platform_role_grants}
 * (decision D-159). The role holds whatever tenant the holder logs into; the history is never deleted.
 *
 * @param sourceTenantId the {@code tid} of the granter's token at grant time (audit only: since D-211 a tenant
 *                       gives no right and a mass revocation by tenant of origin no longer exists)
 * @author MANFOUO Braun
 */
public record PlatformRoleGrant(
        UUID id,
        String roleCode,
        UUID userId,
        PlatformGrantKind kind,
        UUID grantedBy,
        UUID sourceTenantId,
        Instant grantedAt,
        Instant revokedAt,
        UUID revokedBy,
        String revokeReason,
        UUID revokeBatchId) {

    public static final String TNT_ADMIN = "TNT_ADMIN";

    public static PlatformRoleGrant newGrant(UUID userId, PlatformGrantKind kind, UUID grantedBy,
                                             UUID sourceTenantId, Instant now) {
        return new PlatformRoleGrant(UUID.randomUUID(), TNT_ADMIN, userId, kind, grantedBy, sourceTenantId,
                now, null, null, null, null);
    }

    public boolean active() {
        return revokedAt == null;
    }

    /**
     * D-215: a first administrator's grant cannot be revoked by anyone else while the account stays in the
     * deployment allow-list; remove it from {@code TNT_FIRST_ADMIN_USER_IDS} and it becomes an ordinary grant.
     */
    public boolean isProtected(java.util.Set<UUID> firstAdminUserIds) {
        return active() && kind == PlatformGrantKind.FIRST_ADMIN
                && firstAdminUserIds != null && firstAdminUserIds.contains(userId);
    }
}
