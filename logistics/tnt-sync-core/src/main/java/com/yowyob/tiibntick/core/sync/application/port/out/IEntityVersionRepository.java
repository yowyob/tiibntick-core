package com.yowyob.tiibntick.core.sync.application.port.out;

import com.yowyob.tiibntick.core.sync.domain.model.EntityVersionRecord;
import com.yowyob.tiibntick.core.sync.domain.model.SyncViewer;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Set;

public interface IEntityVersionRepository {
    Mono<Void> upsert(EntityVersionRecord record);
    Mono<EntityVersionRecord> findCurrent(String tenantId, String aggregateType, String aggregateId);

    /** The changes {@code viewer} may read, oldest first (decision D-362: the filter is in the query, so a page is a page). */
    Flux<EntityVersionRecord> findChangedSince(String tenantId, LocalDateTime since,
                                               Set<String> filterAggregates, int limit, SyncViewer viewer);

    Mono<Long> countChangedSince(String tenantId, LocalDateTime since, SyncViewer viewer);
    Flux<EntityVersionRecord> findAllCurrentByType(String tenantId, String aggregateType);

    /** Rows whose keys were never computed (before D-362), oldest first, for the one-off backfill. */
    Flux<EntityVersionRecord> findWithoutScope(int limit);

    /** Sets the keys of one row without touching its payload, version or date. */
    Mono<Void> updateScope(String tenantId, String aggregateType, String aggregateId, java.util.List<String> keys);
}
