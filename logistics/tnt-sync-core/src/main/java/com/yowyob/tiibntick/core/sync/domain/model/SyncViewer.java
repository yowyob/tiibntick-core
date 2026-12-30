package com.yowyob.tiibntick.core.sync.domain.model;

import java.util.Set;

/**
 * What a caller is allowed to pull in a delta (decision D-362, audit LOG-018): the scope keys the caller holds
 * ({@link com.yowyob.tiibntick.core.sync.domain.service.SyncScopeKeys}) and the aggregate types the caller may read
 * for the whole tenant (platform staff).
 *
 * @param keys             keys matched against the {@code scope_keys} of the journal rows
 * @param tenantWideTypes  aggregate types readable without a matching key (tenant-wide staff)
 * @param unrestricted     every row of the tenant (platform administrator)
 */
public record SyncViewer(Set<String> keys, Set<String> tenantWideTypes, boolean unrestricted) {

    public SyncViewer {
        keys = keys == null ? Set.of() : Set.copyOf(keys);
        tenantWideTypes = tenantWideTypes == null ? Set.of() : Set.copyOf(tenantWideTypes);
    }

    /** Nothing but the public rows. */
    public static SyncViewer nobody() {
        return new SyncViewer(Set.of(com.yowyob.tiibntick.core.sync.domain.service.SyncScopeKeys.PUBLIC),
                Set.of(), false);
    }

    /** Every row of the tenant: for server-side use only (never built from a request). */
    public static SyncViewer everything() {
        return new SyncViewer(Set.of(), Set.of(), true);
    }
}
