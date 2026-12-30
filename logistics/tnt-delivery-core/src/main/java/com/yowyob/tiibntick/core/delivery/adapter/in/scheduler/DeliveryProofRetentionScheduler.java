package com.yowyob.tiibntick.core.delivery.adapter.in.scheduler;

import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import com.yowyob.tiibntick.core.delivery.application.service.CoreDeliveryProofService;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Daily purge of the proofs of delivery kept for more than 7 years (D-359 for the duration, D-371 for the freeze): a
 * proof frozen by an open dispute is never deleted. One instance at a time (ShedLock).
 */
@Component
public class DeliveryProofRetentionScheduler {

    private static final Logger log = LoggerFactory.getLogger(DeliveryProofRetentionScheduler.class);

    private final CoreDeliveryProofService proofs;
    private final long retentionDays;

    public DeliveryProofRetentionScheduler(CoreDeliveryProofService proofs,
                                           @Value("${tnt.delivery.proof.retention-days:2555}") long retentionDays) {
        this.proofs = proofs;
        this.retentionDays = retentionDays;
    }

    @Scheduled(cron = "${tnt.delivery.proof.retention-cron:0 30 3 * * *}")
    @SchedulerLock(name = "delivery-proof-retention", lockAtMostFor = "PT30M", lockAtLeastFor = "PT2M")
    public void run() {
        LockAssert.assertLocked();
        purge(Instant.now());
    }

    /** One purge pass; the proofs captured more than the retention ago and not frozen are deleted. */
    long purge(Instant now) {
        try {
            Long deleted = ReactiveListenerSupport.awaitBounded(
                    proofs.purgeCapturedBefore(now.minus(retentionDays, ChronoUnit.DAYS)), Duration.ofMinutes(25));
            if (deleted != null && deleted > 0) {
                log.info("Delivery proof retention: {} proof(s) older than {} days deleted", deleted, retentionDays);
            }
            return deleted == null ? 0 : deleted;
        } catch (RuntimeException e) {
            log.error("Delivery proof retention failed", e);
            return 0;
        }
    }
}
