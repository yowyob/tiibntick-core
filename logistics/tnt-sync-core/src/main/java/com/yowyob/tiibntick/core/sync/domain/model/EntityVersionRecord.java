package com.yowyob.tiibntick.core.sync.domain.model;

import com.yowyob.tiibntick.core.sync.domain.model.enums.DeltaOperation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * One row of the change journal.
 *
 * @param scopeKeys  who may read the row ({@link com.yowyob.tiibntick.core.sync.domain.service.SyncScopeKeys}); {@code null}
 *                   = not computed: a stored row keeps its keys, a new row has none and is read by staff only
 * @param mergeScope the keys are added to the stored ones instead of replacing them (parcels, whose payload is incomplete,
 *                   and pushed operations)
 */
public record EntityVersionRecord(
        String tenantId,
        String aggregateType,
        String aggregateId,
        long version,
        DeltaOperation operation,
        String payloadJson,
        LocalDateTime updatedAt,
        String updatedByUserId,
        List<String> scopeKeys,
        boolean mergeScope
) {
    public EntityVersionRecord {
        Objects.requireNonNull(tenantId);
        Objects.requireNonNull(aggregateType);
        Objects.requireNonNull(aggregateId);
        Objects.requireNonNull(operation);
        Objects.requireNonNull(updatedAt);
        scopeKeys = scopeKeys == null ? null : List.copyOf(scopeKeys);
    }

    /** A row whose keys are not stated: see {@code scopeKeys}. */
    public EntityVersionRecord(String tenantId, String aggregateType, String aggregateId, long version,
                               DeltaOperation operation, String payloadJson, LocalDateTime updatedAt,
                               String updatedByUserId) {
        this(tenantId, aggregateType, aggregateId, version, operation, payloadJson, updatedAt, updatedByUserId,
                null, false);
    }

    public EntityVersionRecord withScope(List<String> keys, boolean merge) {
        return new EntityVersionRecord(tenantId, aggregateType, aggregateId, version, operation, payloadJson,
                updatedAt, updatedByUserId, keys, merge);
    }

    public DeltaRecord toDeltaRecord() {
        return new DeltaRecord(aggregateType, aggregateId, operation, payloadJson, updatedAt, version);
    }

    public String compositeKey() {
        return tenantId + ":" + aggregateType + ":" + aggregateId;
    }
}
