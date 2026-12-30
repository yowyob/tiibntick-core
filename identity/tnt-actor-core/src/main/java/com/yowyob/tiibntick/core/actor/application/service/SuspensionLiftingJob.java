package com.yowyob.tiibntick.core.actor.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Records the end of elapsed suspensions. The gate already lets such a person through; this keeps history and events true. */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "tnt.user.suspension-lifting.enabled", havingValue = "true", matchIfMissing = true)
public class SuspensionLiftingJob {

    private static final Logger log = LoggerFactory.getLogger(SuspensionLiftingJob.class);

    private final UserStandingService standing;

    public SuspensionLiftingJob(UserStandingService standing) {
        this.standing = standing;
    }

    @Scheduled(fixedDelayString = "${tnt.user.suspension-lifting.interval:PT1M}", initialDelayString = "PT30S")
    public void run() {
        standing.liftElapsedSuspensions(200)
                .doOnNext(n -> {
                    if (n > 0) {
                        log.info("{} elapsed suspension(s) recorded as lifted", n);
                    }
                })
                .subscribe(n -> { }, e -> log.warn("Suspension lifting failed: {}", e.getMessage()));
    }
}
