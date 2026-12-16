package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeQueryUseCase;
import com.yowyob.tiibntick.core.dispute.domain.model.DisputeId;
import com.yowyob.tiibntick.core.roles.domain.model.TntPermission;
import reactor.core.publisher.Mono;

/**
 * Which tenant a dispute request runs in, for every dispute controller.
 *
 * <p>A dispute belongs to the tenant of the delivery it is about, and its parties (claimant, respondent) must find it
 * whatever the tenant of their token: a Go client or courier has no tenant to know. So a participant, and a platform
 * administrator, reach a dispute by its own identity; a tenant's manager ({@code dispute:resolve}) stays in the tenant
 * of their token and can never reach another tenant's dispute. What a participant may then do on it is decided by
 * the party / permission rule of the action itself, never by this class.
 */
final class DisputeTenantScope {

    private DisputeTenantScope() {
    }

    static boolean isPrivileged(TntUserIdentity user) {
        return user.hasPermission("dispute", "resolve");
    }

    /** A TiiBnTick platform administrator: every tenant. */
    static boolean isPlatformAdmin(TntUserIdentity user) {
        return user.permissions().contains(TntPermission.TNT_PLATFORM_ADMIN);
    }

    /**
     * The tenant a read is limited to, {@code null} for no limit: a tenant's manager stays in their tenant, a platform
     * administrator reads every tenant, a participant is limited by who they are, not by a tenant.
     */
    static String readScope(TntUserIdentity user) {
        if (isPlatformAdmin(user)) {
            return null;
        }
        if (isPrivileged(user) || user.actorId() == null) {
            return user.tenantId().toString();
        }
        return null;
    }

    /** Same for the disputes against an organisation: its members (who are limited by the organisation) see any tenant. */
    static String orgScope(TntUserIdentity user) {
        if (isPlatformAdmin(user)) {
            return null;
        }
        return isPrivileged(user) ? user.tenantId().toString() : null;
    }

    /**
     * The tenant a command on an existing dispute runs in: the caller's own for a tenant's manager, the dispute's own
     * (found by its identity) for a participant or a platform administrator. Without a way to look the dispute up, or
     * when it does not exist, the caller's own.
     */
    static Mono<String> commandTenant(TntUserIdentity user, IDisputeQueryUseCase queries, String disputeId) {
        String own = user.tenantId().toString();
        if (queries == null || (isPrivileged(user) && !isPlatformAdmin(user))) {
            return Mono.just(own);
        }
        return queries.findTenantId(DisputeId.of(disputeId)).defaultIfEmpty(own);
    }
}
