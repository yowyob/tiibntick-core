package com.yowyob.tiibntick.core.sync.adapter.in.rest;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.sync.domain.model.SyncViewer;
import com.yowyob.tiibntick.core.sync.domain.service.SyncScopeKeys;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Builds what a caller may pull from the token alone (decision D-362, audit LOG-018): never from a header or a body.
 *
 * <ul>
 *   <li>the caller's own keys: the person ({@code sub}, and the Kernel actor id some payloads carry), the organization and
 *       the agency of the token, the permission gates;</li>
 *   <li>staff: a holder of {@code dispute:resolve} / {@code incident:manage} is staff for disputes / incidents — of the
 *       whole tenant when the token has no organization and no agency (support, mediator), of its organization and agency
 *       otherwise; the platform administrator and the support agent read the deliveries and parcels of the tenant;
 *       the platform administrator reads everything.</li>
 * </ul>
 */
public final class SyncViewerFactory {

    private SyncViewerFactory() {
    }

    public static SyncViewer from(TntSecurityContext ctx) {
        if (ctx == null || ctx.userId() == null) {
            return SyncViewer.nobody();
        }
        boolean admin = ctx.hasRole("TNT_ADMIN") || ctx.hasPermission("tnt:platform", "admin")
                || ctx.permissions().contains("ROLE_TNT_ADMIN");
        if (admin) {
            return SyncViewer.everything();
        }
        Set<String> keys = new HashSet<>();
        Set<String> wide = new HashSet<>();
        keys.add(SyncScopeKeys.PUBLIC);
        keys.add(SyncScopeKeys.party(ctx.userId()));
        if (ctx.kernelActorId() != null) {
            keys.add(SyncScopeKeys.party(ctx.kernelActorId()));
        }
        UUID org = ctx.organizationId();
        UUID agency = ctx.agencyId();
        if (org != null) {
            keys.add(SyncScopeKeys.member("o", org));
        }
        if (agency != null) {
            keys.add(SyncScopeKeys.member("a", agency));
        }
        if (ctx.hasPermission("announcement", "respond")) {
            keys.add(SyncScopeKeys.permission(SyncScopeKeys.PERM_ANNOUNCEMENT_RESPOND));
        }
        staffOf(SyncScopeKeys.DISPUTE, ctx.hasPermission("dispute", "resolve"), org, agency, keys, wide);
        staffOf(SyncScopeKeys.INCIDENT, ctx.hasPermission("incident", "manage"), org, agency, keys, wide);
        if (ctx.hasRole("SUPPORT_AGENT")) {
            wide.add("DELIVERY");
            wide.add("PARCEL");
        }
        return new SyncViewer(keys, wide, false);
    }

    private static void staffOf(String type, boolean staff, UUID org, UUID agency, Set<String> keys,
                                Set<String> wide) {
        if (!staff) {
            return;
        }
        if (org == null && agency == null) {
            wide.add(type);
            return;
        }
        if (org != null) {
            keys.add(SyncScopeKeys.staff(type, "o", org));
        }
        if (agency != null) {
            keys.add(SyncScopeKeys.staff(type, "a", agency));
        }
    }
}
