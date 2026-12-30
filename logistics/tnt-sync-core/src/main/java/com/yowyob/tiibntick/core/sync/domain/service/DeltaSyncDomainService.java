package com.yowyob.tiibntick.core.sync.domain.service;

import com.yowyob.tiibntick.core.sync.application.port.out.IEntityVersionRepository;
import com.yowyob.tiibntick.core.sync.domain.model.DeltaRecord;
import com.yowyob.tiibntick.core.sync.domain.model.SyncDelta;
import com.yowyob.tiibntick.core.sync.domain.model.SyncViewer;
import com.yowyob.tiibntick.core.sync.domain.model.SyncToken;
import com.yowyob.tiibntick.core.sync.domain.exception.SyncTokenExpiredException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.time.Duration;
import com.yowyob.tiibntick.core.sync.domain.model.EntityVersionRecord;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public class DeltaSyncDomainService {

    private static final Logger log = LoggerFactory.getLogger(DeltaSyncDomainService.class);

    private static final Duration MAX_TOKEN_AGE = Duration.ofDays(7);
    private static final int DEFAULT_MAX_RECORDS = 500;

    private final IEntityVersionRepository entityVersionRepository;
    private final int maxRecordsPerDelta;

    public DeltaSyncDomainService(IEntityVersionRepository entityVersionRepository) {
        this(entityVersionRepository, DEFAULT_MAX_RECORDS);
    }

    public DeltaSyncDomainService(IEntityVersionRepository entityVersionRepository, int maxRecordsPerDelta) {
        this.entityVersionRepository = entityVersionRepository;
        this.maxRecordsPerDelta = maxRecordsPerDelta;
    }

    /**
     * Computes all entity changes since the given sync token for the specified tenant and user.
     * Optionally filters by aggregate types (e.g. only "MISSION", "PACKAGE").
     *
     * @param sinceToken       the client's last sync position
     * @param tenantId         the tenant context
     * @param filterAggregates optional set of aggregate types to include (null = all)
     * @param viewer           what the caller may read: only the rows in its scope are returned (D-362)
     * @return Mono with the computed delta
     */
    public Mono<SyncDelta> computeDelta(SyncToken sinceToken, String tenantId, Set<String> filterAggregates,
                                        SyncViewer viewer) {
        // Le token initial (bootstrap) est toujours valide, même si sa date est ancienne
        if (!sinceToken.isInitial() && sinceToken.isStale(MAX_TOKEN_AGE)) {
            return Mono.error(new SyncTokenExpiredException(sinceToken.value()));
        }

        LocalDateTime since = sinceToken.lastSyncAt();
        LocalDateTime now = LocalDateTime.now();

        log.debug("Computing delta for tenant={}, user={}, since={}", tenantId, sinceToken.userId(), since);

        // one record more than the page is read to know whether the page is complete
        Mono<List<EntityVersionRecord>> recordsMono = entityVersionRepository
                .findChangedSince(tenantId, since, filterAggregates, maxRecordsPerDelta + 1, viewer)
                .collectList();

        return recordsMono.map(found -> {
            boolean hasMore = found.size() > maxRecordsPerDelta;
            List<EntityVersionRecord> page = hasMore ? found.subList(0, maxRecordsPerDelta) : found;
            List<DeltaRecord> records = page.stream().map(EntityVersionRecord::toDeltaRecord).toList();

            // A complete page ends "now". A cut page ends at its last record, so that the next pull starts there and
            // nothing after it is skipped; the boundary record itself is sent again (the client applies by version).
            LocalDateTime tokenAt = hasMore
                    ? page.get(page.size() - 1).updatedAt().minusNanos(1_000)
                    : now;
            SyncToken newToken = SyncToken.next(sinceToken.userId(), tenantId, sinceToken.deviceId(), tokenAt);

            SyncDelta delta = new SyncDelta(
                    tenantId, sinceToken.userId(),
                    sinceToken, records,
                    java.util.Collections.emptyList(),
                    newToken, now, hasMore);

            log.debug("Delta computed: {} records (hasMore={}) for tenant={}", records.size(), hasMore, tenantId);
            return delta;
        });
    }

    /**
     * Computes a full reset delta (all current entity state) for a device doing its first sync.
     * Used when sinceToken is initial or when the client's local DB is empty.
     *
     * @param tenantId         the tenant context
     * @param userId           the user identifier
     * @param deviceId         the device identifier
     * @param filterAggregates optional set of aggregate types to include
     * @return Mono with the full bootstrap delta
     */
    public Mono<SyncDelta> computeBootstrapDelta(String tenantId, String userId, String deviceId,
                                                  Set<String> filterAggregates, SyncViewer viewer) {
        SyncToken initialToken = SyncToken.initial(userId, tenantId, deviceId);
        return computeDelta(initialToken, tenantId, filterAggregates, viewer);
    }

    /**
     * Returns the count of entity changes since the token (for monitoring / pre-flight).
     */
    public Mono<Long> countPendingChanges(SyncToken sinceToken, String tenantId, SyncViewer viewer) {
        return entityVersionRepository
                .countChangedSince(tenantId, sinceToken.lastSyncAt(), viewer)
                .doOnNext(count -> log.debug("Pending changes for tenant={}: {}", tenantId, count));
    }
}
