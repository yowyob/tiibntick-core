package com.yowyob.tiibntick.core.notify.infrastructure.adapter.incident;

import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.application.port.in.ISendNotificationUseCase;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class IncidentNotificationPortAdapterTest {

    private final ISendNotificationUseCase legacy = mock(ISendNotificationUseCase.class);
    private final INotifyUserUseCase notifier = mock(INotifyUserUseCase.class);
    private final IncidentNotificationPortAdapter adapter =
            new IncidentNotificationPortAdapter(legacy, new NotifyProperties());

    private UserNotification sentOnce() {
        ArgumentCaptor<UserNotification> c = ArgumentCaptor.forClass(UserNotification.class);
        verify(notifier).notifyUser(c.capture());
        return c.getValue();
    }

    @Test
    void aHighPriorityIncidentIsCriticalAndLandsInTheInbox() {
        adapter.setNotifier(notifier);
        when(notifier.notifyUser(any())).thenReturn(Mono.just(List.of("IN_APP")));
        UUID actor = UUID.randomUUID();
        UUID incident = UUID.randomUUID();

        StepVerifier.create(adapter.notifyActor(actor, "t", "b", "INCIDENT_ESCALATED", incident)).verifyComplete();

        UserNotification n = sentOnce();
        assertThat(n.kind()).isEqualTo(Kind.CRITICAL);
        assertThat(n.userId()).isEqualTo(actor);
        assertThat(n.templateKey()).isEqualTo("incident.notification.incident.escalated");
        assertThat(n.params()).containsEntry("incidentId", incident.toString());
        verifyNoInteractions(legacy);
    }

    @Test
    void anOrdinaryIncidentMessageIsImportantNotCritical() {
        adapter.setNotifier(notifier);
        when(notifier.notifyUser(any())).thenReturn(Mono.just(List.of("IN_APP")));

        StepVerifier.create(adapter.notifyActor(UUID.randomUUID(), "t", "b", "INCIDENT_UPDATED", UUID.randomUUID()))
                .verifyComplete();

        assertThat(sentOnce().kind()).isEqualTo(Kind.IMPORTANT);
    }

    @Test
    void aFailingNotifierNeverFailsTheIncident() {
        adapter.setNotifier(notifier);
        when(notifier.notifyUser(any())).thenReturn(Mono.error(new IllegalStateException("kernel down")));

        StepVerifier.create(adapter.notifyActor(UUID.randomUUID(), "t", "b", "INCIDENT_CREATED", UUID.randomUUID()))
                .verifyComplete();
    }

    @Test
    void withoutANotifierTheLegacyChannelsAreUsed() {
        when(legacy.send(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());

        StepVerifier.create(adapter.notifyActor(UUID.randomUUID(), "t", "b", "INCIDENT_UPDATED", UUID.randomUUID()))
                .verifyComplete();

        verify(legacy).send(any(), any(), any(), any(), any(), any());
    }
}
