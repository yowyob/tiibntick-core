package com.yowyob.tiibntick.core.dispute.application.service;

import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeSystemUseCase;
import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeNotificationPort;
import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeRepository;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeEventType;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputePriority;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeStatus;
import com.yowyob.tiibntick.core.dispute.domain.model.Dispute;
import com.yowyob.tiibntick.core.dispute.domain.model.DisputeEvent;
import com.yowyob.tiibntick.core.dispute.domain.model.DisputeSLAPolicy;
import net.javacrumbs.shedlock.core.LockAssert;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Audit 2026-12-25, LOG-010: the response-SLA alert is based on the response delay, saved, and sent once. */
@DisplayName("LOG-010 — alerte de délai de réponse des litiges")
class DisputeSLASchedulerTest {

    private Dispute dispute(LocalDateTime filedAt, String mediator, List<DisputeEvent> timeline) {
        Dispute d = mock(Dispute.class);
        when(d.getStatus()).thenReturn(DisputeStatus.OPEN);
        when(d.getAssignedMediatorId()).thenReturn(mediator);
        when(d.getFiledAt()).thenReturn(filedAt);
        when(d.getSlaPolicy()).thenReturn(DisputeSLAPolicy.forPriority(DisputePriority.NORMAL));
        when(d.getTimeline()).thenReturn(timeline);
        return d;
    }

    @Test
    void onlyAnUnansweredDisputePastItsResponseDelayAndNotAlertedYetNeedsTheAlert() {
        LocalDateTime now = LocalDateTime.now();
        assertThat(DisputeSLAScheduler.needsResponseAlert(dispute(now.minusDays(4), null, List.of()), now)).isTrue();
        assertThat(DisputeSLAScheduler.needsResponseAlert(dispute(now.minusMinutes(5), null, List.of()), now))
                .as("response delay not over").isFalse();
        assertThat(DisputeSLAScheduler.needsResponseAlert(dispute(now.minusDays(4), "mediator-1", List.of()), now))
                .as("a mediator answered").isFalse();
        DisputeEvent breached = mock(DisputeEvent.class);
        when(breached.getType()).thenReturn(DisputeEventType.SLA_BREACHED);
        assertThat(DisputeSLAScheduler.needsResponseAlert(dispute(now.minusDays(4), null, List.of(breached)), now))
                .as("already alerted").isFalse();
    }

    @Test
    void theBreachIsSavedBeforeTheNotificationSoItIsSentOnce() {
        LockAssert.TestHelper.makeAllAssertsPass(true);
        IDisputeRepository repo = mock(IDisputeRepository.class);
        IDisputeNotificationPort notifier = mock(IDisputeNotificationPort.class);
        Dispute late = dispute(LocalDateTime.now().minusDays(4), null, List.of());
        when(repo.findExpiredByStatusBefore(eq(DisputeStatus.OPEN), any())).thenReturn(Flux.just(late));
        when(repo.save(late)).thenReturn(Mono.just(late));
        when(notifier.notifySlaBreached(eq(late), any())).thenReturn(Mono.empty());

        new DisputeSLAScheduler(repo, mock(IDisputeSystemUseCase.class), notifier).checkResponseSlaBreaches();

        var order = inOrder(late, repo, notifier);
        order.verify(late).markSlaBreached(any());
        order.verify(repo).save(late);
        order.verify(notifier).notifySlaBreached(eq(late), eq("INITIAL_RESPONSE_SLA"));
    }
}
