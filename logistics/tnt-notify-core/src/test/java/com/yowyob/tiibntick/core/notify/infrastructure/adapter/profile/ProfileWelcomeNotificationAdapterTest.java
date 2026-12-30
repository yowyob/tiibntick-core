package com.yowyob.tiibntick.core.notify.infrastructure.adapter.profile;

import com.yowyob.tiibntick.core.actor.application.port.out.IProfileWelcomePort.Kind;
import com.yowyob.tiibntick.core.actor.application.port.out.IProfileWelcomePort.Welcome;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProfileWelcomeNotificationAdapterTest {

    private final INotifyUserUseCase notifier = mock(INotifyUserUseCase.class);
    private final ProfileWelcomeNotificationAdapter adapter =
            new ProfileWelcomeNotificationAdapter(notifier, new NotifyProperties());
    private final UUID tenant = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();

    private UserNotification sentOnce() {
        ArgumentCaptor<UserNotification> captor = ArgumentCaptor.forClass(UserNotification.class);
        verify(notifier).notifyUser(captor.capture());
        return captor.getValue();
    }

    @Test
    void sendsOneInfoMessageCarryingTheAddressForTheCreatedProfile() {
        when(notifier.notifyUser(any())).thenReturn(Mono.just(List.of("IN_APP", "WEBSOCKET", "EMAIL")));
        StepVerifier.create(adapter.welcome(new Welcome(tenant, actor, Kind.FREELANCER, "Jo", "jo@x.cm")))
                .verifyComplete();

        UserNotification n = sentOnce();
        assertThat(n.userId()).isEqualTo(actor);
        assertThat(n.tenantId()).isEqualTo(tenant.toString());
        assertThat(n.templateKey()).isEqualTo("notify.profile.created.freelancer");
        assertThat(n.kind()).isEqualTo(INotifyUserUseCase.Kind.INFO);
        assertThat(n.params()).containsEntry("name", "Jo");
        assertThat(n.contact().email()).isEqualTo("jo@x.cm");
        assertThat(n.contact().phone()).isNull();
    }

    @Test
    void withoutAnAddressNoEmailIsAskedFor() {
        when(notifier.notifyUser(any())).thenReturn(Mono.just(List.of("IN_APP", "WEBSOCKET")));
        StepVerifier.create(adapter.welcome(new Welcome(tenant, actor, Kind.CLIENT, null, " "))).verifyComplete();
        UserNotification n = sentOnce();
        assertThat(n.contact().email()).isNull();
        assertThat(n.params()).containsEntry("name", "");
    }

    @Test
    void aFailingSendingSystemNeverFailsTheProfileCreation() {
        when(notifier.notifyUser(any())).thenReturn(Mono.error(new IllegalStateException("kernel down")));
        StepVerifier.create(adapter.welcome(new Welcome(tenant, actor, Kind.DELIVERER, "Jo", "jo@x.cm")))
                .verifyComplete();
    }
}
