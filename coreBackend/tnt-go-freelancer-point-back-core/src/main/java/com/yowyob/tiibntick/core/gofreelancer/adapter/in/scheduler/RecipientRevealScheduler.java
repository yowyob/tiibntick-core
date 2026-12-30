package com.yowyob.tiibntick.core.gofreelancer.adapter.in.scheduler;

import com.yowyob.tiibntick.core.gofreelancer.application.service.RecipientRevealService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** Every 5 minutes (cron {@code tnt.gofp.recipient.reveal-cron}): reveals the discreet surprises whose date has come. One instance at a time. */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecipientRevealScheduler {

    private final RecipientRevealService reveals;

    @Scheduled(cron = "${tnt.gofp.recipient.reveal-cron:0 */5 * * * *}")
    @SchedulerLock(name = "gofp-recipient-reveal", lockAtMostFor = "PT4M", lockAtLeastFor = "PT10S")
    public void run() {
        // the scheduler thread waits for the work: the lock is held while it runs (GOFP-024)
        try {
            Long revealed = reveals.revealDue(Instant.now()).block(Duration.ofMinutes(3));
            if (revealed != null && revealed > 0) {
                log.info("Recipient reveal: {} surprise(s) revealed", revealed);
            }
        } catch (RuntimeException e) {
            log.error("Recipient reveal failed", e);
        }
    }
}
