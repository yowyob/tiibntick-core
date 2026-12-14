package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.out.notification;

import com.yowyob.tiibntick.core.dispute.domain.model.Dispute;
import com.yowyob.tiibntick.core.dispute.support.DisputeFixtures;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A dispute tells its people through the notifier — and only the people it concerns. */
@SuppressWarnings("unchecked")
class DisputeNotificationAdapterTest {

    private final INotifyUserUseCase notifier = mock(INotifyUserUseCase.class);
    private final ObjectProvider<INotifyUserUseCase> provider = mock(ObjectProvider.class);
    private DisputeNotificationAdapter adapter;

    @BeforeEach
    void wire() {
        when(provider.getIfAvailable()).thenReturn(notifier);
        when(notifier.notifyUser(any())).thenReturn(Mono.just(List.of("IN_APP")));
        adapter = new DisputeNotificationAdapter(provider);
    }

    private List<UserNotification> sent(int times) {
        ArgumentCaptor<UserNotification> c = ArgumentCaptor.forClass(UserNotification.class);
        verify(notifier, times(times)).notifyUser(c.capture());
        return c.getAllValues();
    }

    @Test
    void theRespondentOfANewDisputeIsToldCritically() {
        Dispute d = DisputeFixtures.opened();

        StepVerifier.create(adapter.notifyDisputeOpened(d)).verifyComplete();

        UserNotification n = sent(1).get(0);
        assertThat(n.userId()).isEqualTo(UUID.fromString(d.getRespondentId()));
        assertThat(n.kind()).isEqualTo(Kind.CRITICAL);
        assertThat(n.templateKey()).isEqualTo(DisputeNotificationAdapter.OPENED);
        assertThat(n.params()).containsEntry("ref", d.getReference().getValue());
        assertThat(n.tenantId()).isEqualTo(d.getTenantId());
    }

    @Test
    void theMediatorIsToldImportantlyAndTheClaimantOnlyInformed() {
        Dispute d = DisputeFixtures.inMediation();

        StepVerifier.create(adapter.notifyMediatorAssigned(d)).verifyComplete();

        List<UserNotification> all = sent(2);
        assertThat(all).extracting(UserNotification::kind).containsExactlyInAnyOrder(Kind.IMPORTANT, Kind.INFO);
        assertThat(all).extracting(UserNotification::userId).containsExactlyInAnyOrder(
                UUID.fromString(DisputeFixtures.MEDIATOR), UUID.fromString(DisputeFixtures.CLAIMANT));
    }

    @Test
    void anUnreadableIdOrNoMediatorCostsNothing() {
        Dispute d = DisputeFixtures.opened(); // no mediator yet

        StepVerifier.create(adapter.notifySlaBreached(d, "RESPONSE")).verifyComplete();

        verify(notifier, never()).notifyUser(any());
    }

    @Test
    void withoutANotifierTheEventsAreOnlyLogged() {
        when(provider.getIfAvailable()).thenReturn(null);

        StepVerifier.create(adapter.notifyDisputeClosed(DisputeFixtures.opened())).verifyComplete();

        verify(notifier, never()).notifyUser(any());
    }

    @Test
    void aFailingNotifierNeverFailsTheDispute() {
        when(notifier.notifyUser(any())).thenReturn(Mono.error(new IllegalStateException("kernel down")));

        StepVerifier.create(adapter.notifyRulingIssued(DisputeFixtures.opened())).verifyComplete();
    }
}
