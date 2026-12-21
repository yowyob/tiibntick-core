package com.yowyob.tiibntick.core.roles.domain.model;

/**
 * How a platform role was obtained (decisions D-159, D-215).
 *
 * @author MANFOUO Braun
 */
public enum PlatformGrantKind {
    /**
     * A first administrator: the account is in the deployment allow-list ({@code TNT_FIRST_ADMIN_USER_IDS}); the
     * grant is recorded at its first login and nobody else can revoke it while the account stays in the list.
     */
    FIRST_ADMIN,
    /** Granted by an active TNT_ADMIN. */
    ASSIGNED
}
