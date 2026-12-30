package com.yowyob.tiibntick.core.incident.adapter.scheduler;
import com.yowyob.tiibntick.core.incident.domain.enums.IncidentStatus;
import com.yowyob.tiibntick.core.incident.domain.enums.IncidentSeverity;
import com.yowyob.tiibntick.core.incident.port.inbound.IEscalateIncidentUseCase;
import com.yowyob.tiibntick.core.incident.port.outbound.IIncidentRepository;
import com.yowyob.tiibntick.core.incident.application.command.EscalateIncidentCommand;
import com.yowyob.tiibntick.core.incident.domain.enums.ActorRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.time.Duration;
import java.util.List;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import java.util.UUID;
/**
 * Scheduled task (every 10 minutes) escalating incidents stagnant for 30+ minutes without resolution.
 *
 * <p>Part of the tnt-incident-core module - TiiBnTick Logistics Layer.
 *
 * @author MANFOUO Braun
 * @version 0.0.1
 * @since TiiBnTick Core 0.0.1
 */

@Slf4j
@Component
@RequiredArgsConstructor
public class IncidentAutoEscalationScheduler {
    private final IIncidentRepository incidentRepository;
    private final IEscalateIncidentUseCase escalateUseCase;
    private static final UUID SYSTEM_ACTOR = com.yowyob.tiibntick.common.tenant.PlatformTenant.systemActorId();

    /**
     * Scheduled every 10 minutes. Finds incidents that have been stuck in
     * AUTO_RESOLUTION_FAILED or PENDING_AGENCY_ASSIGNMENT for over 30 minutes
     * and severity >= MEDIUM, then escalates them to the platform administrator.
     */
    @Scheduled(fixedDelayString = "${tnt.incident.auto-escalation.delay-ms:600000}")
    @SchedulerLock(name = "incident-auto-escalate-stagnant", lockAtMostFor = "PT9M", lockAtLeastFor = "PT1M")
    public void autoEscalateStagnant() {
        LockAssert.assertLocked();
        log.debug("Auto-escalation scheduler running at {}", Instant.now());
        Instant threshold = Instant.now().minus(30, ChronoUnit.MINUTES);
        Flux<?> work = incidentRepository.findByStatusIn(
                List.of(IncidentStatus.AUTO_RESOLUTION_FAILED,
                        IncidentStatus.PENDING_AGENCY_ASSIGNMENT),
                null
        ).filter(inc -> inc.getReportedAt() != null && inc.getReportedAt().isBefore(threshold)
                && inc.getSeverity().isAtLeast(IncidentSeverity.MEDIUM))
        // an incident that fails is logged and skipped: it must not stop the others (audit 2026-12-25, REA-016)
        .flatMap(incident -> escalateUseCase.execute(EscalateIncidentCommand.builder()
                .incidentId(incident.getId())
                .escalatedByActorId(SYSTEM_ACTOR)
                .escalatedByRole(ActorRole.SYSTEM)
                .targetRole(ActorRole.ADMIN_TIIBNTICK)
                .reason("Auto-escalation: incident stagnant for 30+ minutes without resolution")
                .triggerDispute(false)
                .build())
                .doOnNext(inc -> log.warn("Auto-escalated stagnant incident {}", inc.getReferenceCode()))
                .onErrorResume(err -> {
                    log.error("Auto-escalation of incident {} failed: {}", incident.getId(), err.toString());
                    return Mono.empty();
                }), MAX_CONCURRENCY);
        runBounded(work);
    }

    static final int MAX_CONCURRENCY = 8;
    static final Duration MAX_RUN = Duration.ofMinutes(8);

    /** Waits for the end of the work while the lock is held, so the lock really covers the run. */
    private void runBounded(Flux<?> work) {
        try {
            ReactiveListenerSupport.awaitBounded(work.then(), MAX_RUN);
        } catch (RuntimeException e) {
            log.error("Auto-escalation run failed: {}", e.toString());
        }
    }
}
