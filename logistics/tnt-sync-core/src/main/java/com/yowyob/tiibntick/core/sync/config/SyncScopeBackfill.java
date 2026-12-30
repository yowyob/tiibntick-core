package com.yowyob.tiibntick.core.sync.config;

import com.yowyob.tiibntick.core.sync.application.port.out.IEntityVersionRepository;
import com.yowyob.tiibntick.core.sync.domain.service.SyncScopeKeys;
import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

/**
 * Gives their scope keys to the journal rows indexed before the delta was filtered (decision D-362, audit LOG-018).
 * Until a row has keys, only tenant-wide staff read it; the job drains the rows without keys by pages and then costs
 * one indexed probe. A row whose payload yields nothing gets an empty set (staff only), so the job always ends.
 */
@Component
public class SyncScopeBackfill {

    private static final Logger log = LoggerFactory.getLogger(SyncScopeBackfill.class);
    private static final int PAGE = 200;
    private static final int MAX_PAGES_PER_RUN = 100;

    private final IEntityVersionRepository repository;

    public SyncScopeBackfill(IEntityVersionRepository repository) {
        this.repository = repository;
    }

    @Scheduled(initialDelayString = "${tnt.sync.scope-backfill-initial-delay:60000}",
            fixedDelayString = "${tnt.sync.scope-backfill-interval:900000}")
    @SchedulerLock(name = "sync-scope-backfill", lockAtMostFor = "PT30M", lockAtLeastFor = "PT10S")
    public void run() {
        LockAssert.assertLocked();
        drain(0).subscribe(total -> {
            if (total > 0) {
                log.info("Sync scope backfill: {} journal rows given their scope keys", total);
            }
        }, ex -> log.error("Sync scope backfill failed: {}", ex.getMessage()));
    }

    /** One page, then the next while a full page was found; returns the number of rows updated. */
    Mono<Long> drain(int page) {
        if (page >= MAX_PAGES_PER_RUN) {
            return Mono.just(0L);
        }
        return repository.findWithoutScope(PAGE)
                .concatMap(row -> {
                    List<String> keys = SyncScopeKeys.keysForPayload(row.aggregateType(), row.payloadJson(),
                            row.updatedByUserId());
                    return repository.updateScope(row.tenantId(), row.aggregateType(), row.aggregateId(), keys)
                            .thenReturn(1L);
                })
                .reduce(0L, Long::sum)
                .flatMap(done -> done < PAGE ? Mono.just(done)
                        : drain(page + 1).map(rest -> done + rest))
                .timeout(Duration.ofMinutes(10));
    }
}
