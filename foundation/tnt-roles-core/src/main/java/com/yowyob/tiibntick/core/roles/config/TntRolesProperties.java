package com.yowyob.tiibntick.core.roles.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.UUID;

/**
 * Configuration properties for tnt-roles-core.
 * Bound from the {@code tnt.roles} prefix in application.yml.
 *
 * <p>Example YAML:
 * <pre>
 * tnt:
 *   roles:
 *     first-admin-user-ids: ${TNT_FIRST_ADMIN_USER_IDS:}   # comma-separated Kernel account ids
 *     provision-on-startup: true
 *     permission-cache-ttl-seconds: 300
 *     aop-enabled: true
 * </pre>
 *
 * @author MANFOUO Braun
 */
@ConfigurationProperties(prefix = "tnt.roles")
public class TntRolesProperties {

    /**
     * The first platform administrators (decision D-215): Kernel account ids ({@code GET /me}). An account in this
     * list becomes TNT_ADMIN at its first login and nobody else can revoke it while it stays listed. Empty = no
     * first administrator (an administrator can then only come from an existing registry grant).
     */
    private java.util.List<UUID> firstAdminUserIds = new java.util.ArrayList<>();

    /**
     * When true, {@link com.yowyob.tiibntick.core.roles.application.service.TntRoleInitializationService}
     * will seed TiiBnTick role definitions into the Kernel DB on startup.
     * Safe to enable in all environments (idempotent).
     */
    private boolean provisionOnStartup = true;

    /**
     * TTL in seconds for the Kernel's Redis permission cache.
     * Matches the {@code ReactivePermissionCache} configuration in the Kernel.
     * Default: 300 seconds (5 minutes).
     */
    private int permissionCacheTtlSeconds = 300;

    /**
     * TTL in seconds of the per-instance "is a platform administrator" cache (decision D-168). Every grant or
     * revocation also evicts it on all instances through {@code tnt.roles.permission-changed}.
     */
    private int platformAdminCacheTtlSeconds = 60;

    /**
     * When true, the {@link com.yowyob.tiibntick.core.roles.adapter.in.web.TntPermissionAspect}
     * AOP bean is registered, enabling {@code @RequirePermission} annotation enforcement.
     * Disable in test environments where AOP is not needed.
     */
    private boolean aopEnabled = true;

    /**
     * Controls how {@code ReactivePermissionResolver} resolves permissions —
     * see {@link PermissionResolutionMode}. Bound from {@code tnt.roles.permission.mode}.
     */
    private final Permission permission = new Permission();

    /** The unique tenant (decision D-216): where the role definitions are declared. Never a platform tenant. */
    public UUID getPlatformTenantId() { return com.yowyob.tiibntick.common.tenant.PlatformTenant.id(); }

    public java.util.List<UUID> getFirstAdminUserIds() { return firstAdminUserIds; }
    public void setFirstAdminUserIds(java.util.List<UUID> firstAdminUserIds) {
        this.firstAdminUserIds = firstAdminUserIds == null ? new java.util.ArrayList<>() : firstAdminUserIds;
    }

    /** The allow-list as a set (blank entries cannot exist: the binder rejects a non-UUID). */
    public java.util.Set<UUID> firstAdminUserIdSet() {
        return java.util.Set.copyOf(firstAdminUserIds);
    }

    public boolean isProvisionOnStartup() { return provisionOnStartup; }
    public void setProvisionOnStartup(boolean provisionOnStartup) { this.provisionOnStartup = provisionOnStartup; }

    public int getPermissionCacheTtlSeconds() { return permissionCacheTtlSeconds; }
    public void setPermissionCacheTtlSeconds(int permissionCacheTtlSeconds) {
        this.permissionCacheTtlSeconds = permissionCacheTtlSeconds;
    }

    public int getPlatformAdminCacheTtlSeconds() { return platformAdminCacheTtlSeconds; }
    public void setPlatformAdminCacheTtlSeconds(int platformAdminCacheTtlSeconds) {
        this.platformAdminCacheTtlSeconds = platformAdminCacheTtlSeconds;
    }

    public boolean isAopEnabled() { return aopEnabled; }
    public void setAopEnabled(boolean aopEnabled) { this.aopEnabled = aopEnabled; }

    public Permission getPermission() { return permission; }

    /**
     * Nested {@code tnt.roles.permission.*} properties.
     */
    public static class Permission {

        /**
         * LOCAL (default, no Kernel dependency), REMOTE (Kernel HTTP only), or HYBRID
         * (local first, Kernel fallback). See {@link PermissionResolutionMode}.
         */
        private PermissionResolutionMode mode = PermissionResolutionMode.LOCAL;

        public PermissionResolutionMode getMode() { return mode; }
        public void setMode(PermissionResolutionMode mode) { this.mode = mode; }
    }
}
