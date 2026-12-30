package com.yowyob.tiibntick.core.gofreelancer.adapter.in.scheduler;

import com.yowyob.tiibntick.core.gofreelancer.application.service.DestinationChangeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** Every minute (cron {@code tnt.gofp.destination-change.lapse-cron}): lets the requests the courier left unanswered lapse (D-342). */
@Slf4j
@Component
@RequiredArgsConstructor
public class DestinationChangeScheduler {

    private final DestinationChangeService changes;

    @Scheduled(cron = "${tnt.gofp.destination-change.lapse-cron:0 * * * * *}")
    @SchedulerLock(name = "gofp-destination-change-lapse", lockAtMostFor = "PT55S", lockAtLeastFor = "PT5S")
    public void run() {
        // audit 2026-12-25 (GOFP-024): the scheduler thread waits for the work, so that the lock is held while it runs and
        // not only for lockAtLeastFor (the call used to return at once and let two runs overlap)
        try {
            Long lapsed = changes.expireDue(Instant.now()).block(Duration.ofSeconds(50));
            if (lapsed != null && lapsed > 0) {
                log.info("Destination changes: {} request(s) lapsed", lapsed);
            }
        } catch (RuntimeException e) {
            log.error("Destination change lapse failed", e);
        }
    }
}
