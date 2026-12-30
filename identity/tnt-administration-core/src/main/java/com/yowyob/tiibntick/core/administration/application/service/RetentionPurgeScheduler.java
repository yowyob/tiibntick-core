package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** Daily pass of the retention rules (D-359), one instance at a time. */
@Component
public class RetentionPurgeScheduler {

    private static final Logger log = LoggerFactory.getLogger(RetentionPurgeScheduler.class);

    private final RetentionPurgeService purge;

    public RetentionPurgeScheduler(RetentionPurgeService purge) {
        this.purge = purge;
    }

    @Scheduled(cron = "${tnt.retention.cron:0 15 4 * * *}")
    @SchedulerLock(name = "retention-purge", lockAtMostFor = "PT30M", lockAtLeastFor = "PT2M")
    public void run() {
        LockAssert.assertLocked();
        try {
            ReactiveListenerSupport.awaitBounded(purge.purge(Instant.now()), Duration.ofMinutes(25));
        } catch (RuntimeException e) {
            log.error("Retention purge failed", e);
        }
    }
}
