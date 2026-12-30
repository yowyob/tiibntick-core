package com.yowyob.tiibntick.core.incident.adapter.scheduler;

import com.yowyob.tiibntick.core.incident.application.command.EscalateIncidentCommand;
import com.yowyob.tiibntick.core.incident.domain.enums.IncidentSeverity;
import com.yowyob.tiibntick.core.incident.domain.model.Incident;
import com.yowyob.tiibntick.core.incident.port.inbound.IEscalateIncidentUseCase;
import com.yowyob.tiibntick.core.incident.port.outbound.IIncidentRepository;
import net.javacrumbs.shedlock.core.LockAssert;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Audit 2026-12-25, REA-016: one failing incident does not stop the escalation of the others. */
@DisplayName("REA-016 — escalade automatique des incidents")
class IncidentAutoEscalationSchedulerTest {

    private Incident stagnant() {
        return Incident.builder().id(UUID.randomUUID()).severity(IncidentSeverity.HIGH)
                .reportedAt(Instant.now().minusSeconds(3600)).build();
    }

    @Test
    void aFailingIncidentIsSkippedAndTheOthersAreEscalated() {
        LockAssert.TestHelper.makeAllAssertsPass(true);
        IIncidentRepository repo = mock(IIncidentRepository.class);
        IEscalateIncidentUseCase escalate = mock(IEscalateIncidentUseCase.class);
        Incident bad = stagnant(), good1 = stagnant(), good2 = stagnant();
        when(repo.findByStatusIn(any(), any())).thenReturn(Flux.just(bad, good1, good2));
        when(escalate.execute(any())).thenAnswer(inv -> {
            EscalateIncidentCommand c = inv.getArgument(0);
            return c.getIncidentId().equals(bad.getId()) ? Mono.error(new IllegalStateException("boom")) : Mono.just(good1);
        });

        new IncidentAutoEscalationScheduler(repo, escalate).autoEscalateStagnant();

        verify(escalate, times(3)).execute(any());
    }
}
