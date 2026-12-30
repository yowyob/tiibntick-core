package com.yowyob.tiibntick.core.dispute.application.service;

import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeSystemUseCase;
import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeNotificationPort;
import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeRepository;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeEventType;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeStatus;
import com.yowyob.tiibntick.core.dispute.domain.model.Dispute;
import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Scheduled service that enforces SLA timelines across all active disputes.
 *
 * <p>Runs periodically to:
 * <ul>
 *   <li>Detect disputes whose global resolution deadline has passed → auto-close as EXPIRED</li>
 *   <li>Detect disputes in AWAITING_EVIDENCE that have timed out → auto-close as EXPIRED</li>
 *   <li>Emit SLA breach notifications to the dispute management team</li>
 * </ul>
 *
 * @author MANFOUO Braun
 */
@Component
public class DisputeSLAScheduler {

    private static final Logger log = LoggerFactory.getLogger(DisputeSLAScheduler.class);

    private final IDisputeRepository repository;
    private final IDisputeSystemUseCase commandUseCase;
    private final IDisputeNotificationPort notificationPort;

    public DisputeSLAScheduler(
            final IDisputeRepository repository,
            final IDisputeSystemUseCase commandUseCase,
            final IDisputeNotificationPort notificationPort) {
        this.repository = Objects.requireNonNull(repository);
        this.commandUseCase = Objects.requireNonNull(commandUseCase);
        this.notificationPort = Objects.requireNonNull(notificationPort);
    }

    /**
     * Runs every hour to detect and process globally expired disputes.
     * A dispute is expired when its resolution deadline has passed without any closure.
     */
    @Scheduled(cron = "0 0 * * * *")
    @SchedulerLock(name = "dispute-process-expired", lockAtMostFor = "PT55M", lockAtLeastFor = "PT1M")
    public void processExpiredDisputes() {
        LockAssert.assertLocked();
        log.info("Running SLA expiry check at {}", LocalDateTime.now());
        final LocalDateTime now = LocalDateTime.now();

        runBounded(repository.findExpiredByStatusBefore(DisputeStatus.OPEN, now)
                .mergeWith(repository.findExpiredByStatusBefore(DisputeStatus.UNDER_INVESTIGATION, now))
                .mergeWith(repository.findExpiredByStatusBefore(DisputeStatus.AWAITING_EVIDENCE, now))
                // row LT11: a dispute in mediation or later does not expire (lot L4)
                .flatMap(d -> expireDispute(d).onErrorResume(e -> {
                    log.error("Expiry of dispute {} failed: {}", d.getId(), e.toString());
                    return Mono.empty();
                }), 8)
                .then());
    }

    /** Waits for the work while the lock is held, so the lock really covers the run (audit 2026-12-25, LOG-010). */
    private void runBounded(final Mono<Void> work) {
        try {
            com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport.awaitBounded(work, java.time.Duration.ofMinutes(20));
        } catch (RuntimeException e) {
            log.error("SLA scheduler run failed: {}", e.toString());
        }
    }

    /** A dispute still waiting for a mediator once its response delay is over, not alerted yet. */
    static boolean needsResponseAlert(final Dispute dispute, final LocalDateTime now) {
        return dispute.getStatus() == DisputeStatus.OPEN
                && dispute.getAssignedMediatorId() == null
                && dispute.getSlaPolicy().isResponseBreached(dispute.getFiledAt(), now)
                && dispute.getTimeline().stream().noneMatch(e -> e.getType() == DisputeEventType.SLA_BREACHED);
    }

    /**
     * Runs every 30 minutes to detect response SLA breaches (no mediator assigned).
     * Issues an alert but does not close the dispute automatically.
     */
    @Scheduled(cron = "0 0/30 * * * *")
    @SchedulerLock(name = "dispute-check-response-sla-breaches", lockAtMostFor = "PT25M", lockAtLeastFor = "PT30S")
    public void checkResponseSlaBreaches() {
        LockAssert.assertLocked();
        log.debug("Checking response SLA breaches at {}", LocalDateTime.now());
        final LocalDateTime now = LocalDateTime.now();

        // the response delay (filed + sla_response_hours) is not the resolution deadline the query filters on: read
        // every open dispute and test the response delay itself; the breach is saved, so the alert is sent once
        runBounded(repository.findExpiredByStatusBefore(DisputeStatus.OPEN, now.plusYears(100))
                .filter(d -> needsResponseAlert(d, now))
                .flatMap(dispute -> {
                    dispute.markSlaBreached("Initial response SLA breached — no mediator assigned within deadline");
                    return repository.save(dispute)
                            .then(Mono.defer(() -> notificationPort.notifySlaBreached(dispute, "INITIAL_RESPONSE_SLA")))
                            .onErrorResume(e -> {
                                log.warn("SLA breach handling failed for dispute {}: {}", dispute.getId(), e.getMessage());
                                return Mono.empty();
                            });
                }, 8)
                .then());
    }

    private Mono<Dispute> expireDispute(final Dispute dispute) {
        log.warn("Expiring dispute id={} ref={} status={}", dispute.getId(), dispute.getReference(), dispute.getStatus());

        // row LT11 through the system entry point (lot L4): closeDispute(EXPIRED) is refused since C10, and its
        // @RequirePermission failed without a user session
        return commandUseCase.expire(dispute.getId(), dispute.getTenantId())
                .doOnSuccess(d -> {
                    if (d != null) {
                        log.info("Dispute {} expired and closed successfully", d.getId());
                    }
                })
                .onErrorResume(e -> {
                    log.error("Failed to expire dispute {}: {}", dispute.getId(), e.getMessage());
                    return Mono.empty();
                });
    }
}
