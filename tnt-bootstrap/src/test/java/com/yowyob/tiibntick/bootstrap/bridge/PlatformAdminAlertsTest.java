package com.yowyob.tiibntick.bootstrap.bridge;

import com.yowyob.tiibntick.core.actor.application.port.in.IResolveActorIdentityUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.IInAppInboxUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.ISendNotificationUseCase;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationChannel;
import com.yowyob.tiibntick.core.notify.domain.vo.NotificationModel;
import com.yowyob.tiibntick.core.roles.application.port.out.IPlatformAdminAlertPort.Context;
import com.yowyob.tiibntick.core.roles.domain.model.PlatformGrantKind;
import com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Decision D-172 and the maintainer directives of 2026-11-27 and 2026-12-13. The Kernel refuses an e-mail with no
 * address (proved 2026-12-12), so an e-mail is only sent to an address the Core really has; the in-app message goes to
 * the owner and to the beneficiary; nothing ever blocks the grant.
 */
class PlatformAdminAlertsTest {

    final UUID owner = UUID.randomUUID();
    final UUID alice = UUID.randomUUID();
    final ISendNotificationUseCase mail = mock(ISendNotificationUseCase.class);
    final IInAppInboxUseCase inbox = mock(IInAppInboxUseCase.class);
    final IResolveActorIdentityUseCase identity = mock(IResolveActorIdentityUseCase.class);

    @SuppressWarnings("unchecked")
    static <T> ObjectProvider<T> provider(T bean) {
        ObjectProvider<T> p = mock(ObjectProvider.class);
        when(p.getIfAvailable()).thenReturn(bean);
        return p;
    }

    PlatformAdminAlerts alerts() {
        when(mail.send(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(inbox.sendLocalized(any(), any(), any(), anyMap(), any(), anyMap())).thenReturn(Mono.empty());
        return new PlatformAdminAlerts(provider(mail), provider(inbox), provider(identity));
    }

    PlatformRoleGrant grant() {
        return PlatformRoleGrant.newGrant(alice, PlatformGrantKind.ASSIGNED, owner, UUID.randomUUID(), Instant.now());
    }

    @Test
    void theBeneficiaryIsMailedAtTheTypedAddressAndTheOwnerAtItsOwnMailbox() {
        when(identity.resolveCurrentMailbox()).thenReturn(Mono.just("owner@gmail.com"));
        PlatformRoleGrant g = grant();

        StepVerifier.create(alerts().granted(g, java.util.List.of(owner), new Context(owner, "alice@example.com"))).verifyComplete();

        ArgumentCaptor<NotificationModel> model = ArgumentCaptor.forClass(NotificationModel.class);
        verify(mail).send(any(), isNull(), eq(alice.toString()), eq("alice@example.com"), model.capture(),
                eq(NotificationChannel.EMAIL));
        verify(mail).send(any(), isNull(), eq(owner.toString()), eq("owner@gmail.com"), any(), eq(NotificationChannel.EMAIL));
        assertThat(model.getValue().templateKey()).isEqualTo(PlatformAdminAlerts.GRANTED);
        assertThat(model.getValue().targetLanguage()).as("each account's own language is resolved by notify").isNull();
    }

    @Test
    void neverAnEmailWithoutAnAddress_theKernelRefusesIt() {
        // the former behaviour: both e-mails sent by account id alone, all refused by the Kernel
        StepVerifier.create(alerts().granted(grant(), java.util.List.of(owner))).verifyComplete();

        verify(mail, never()).send(any(), any(), any(), any(), any(), any());
    }

    @Test
    void theInAppMessageGoesToTheOwnerAndToTheBeneficiaryWithoutAnyAddress() {
        PlatformRoleGrant g = grant();

        StepVerifier.create(alerts().granted(g, java.util.List.of(owner), Context.none())).verifyComplete();

        Map<String, String> metadata = Map.of("grantId", g.id().toString(), "event", PlatformAdminAlerts.GRANTED);
        verify(inbox).sendLocalized(eq(owner), eq(PlatformAdminAlerts.INBOX_APPLICATION), eq(PlatformAdminAlerts.GRANTED),
                eq(PlatformAdminAlerts.params(g)), isNull(), eq(metadata));
        verify(inbox).sendLocalized(eq(alice), eq(PlatformAdminAlerts.INBOX_APPLICATION), eq(PlatformAdminAlerts.GRANTED),
                eq(PlatformAdminAlerts.params(g)), isNull(), eq(metadata));
    }

    @Test
    void theOwnersMailboxIsOnlyReadWhenTheOwnerMakesTheRequest() {
        StepVerifier.create(alerts().granted(grant(), java.util.List.of(owner), new Context(UUID.randomUUID(), null))).verifyComplete();

        verify(identity, never()).resolveCurrentMailbox();
        verify(mail, never()).send(any(), any(), any(), any(), any(), any());
    }

    @Test
    void theOwnerGrantingItselfGetsOneMailAndOneMessage() {
        when(identity.resolveCurrentMailbox()).thenReturn(Mono.just("owner@gmail.com"));
        PlatformRoleGrant own = PlatformRoleGrant.newGrant(owner, PlatformGrantKind.FIRST_ADMIN, owner, UUID.randomUUID(), Instant.now());

        StepVerifier.create(alerts().granted(own, java.util.List.of(owner), Context.of(owner))).verifyComplete();

        verify(mail, times(1)).send(any(), any(), eq(owner.toString()), eq("owner@gmail.com"), any(), any());
        verify(inbox, times(1)).sendLocalized(any(), any(), any(), anyMap(), any(), anyMap());
    }

    @Test
    void anAddressTypedForTheOwnerWinsOverTheOneReadFromTheAccount() {
        PlatformRoleGrant own = PlatformRoleGrant.newGrant(owner, PlatformGrantKind.ASSIGNED, owner, UUID.randomUUID(), Instant.now());

        StepVerifier.create(alerts().granted(own, java.util.List.of(owner), new Context(owner, "typed@example.com"))).verifyComplete();

        verify(identity, never()).resolveCurrentMailbox();
        verify(mail, times(1)).send(any(), any(), eq(owner.toString()), eq("typed@example.com"), any(), any());
    }

    @Test
    void anUnreadableOwnerMailboxLeavesTheInAppMessage() {
        when(identity.resolveCurrentMailbox()).thenReturn(Mono.error(new IllegalStateException("kernel 503")));

        StepVerifier.create(alerts().granted(grant(), java.util.List.of(owner), Context.of(owner))).verifyComplete();

        verify(mail, never()).send(any(), any(), any(), any(), any(), any());
        verify(inbox).sendLocalized(eq(owner), any(), eq(PlatformAdminAlerts.GRANTED), anyMap(), isNull(), anyMap());
    }

    @Test
    void failuresNeverPropagateAndTheInboxIsStillTriedAfterAMailFailure() {
        when(mail.send(any(), any(), any(), any(), any(), any())).thenReturn(Mono.error(new IllegalStateException("kernel")));
        when(inbox.sendLocalized(any(), any(), any(), anyMap(), any(), anyMap()))
                .thenReturn(Mono.error(new IllegalStateException("kernel")));
        when(identity.resolveCurrentMailbox()).thenReturn(Mono.empty());
        PlatformAdminAlerts failing = new PlatformAdminAlerts(provider(mail), provider(inbox), provider(identity));

        StepVerifier.create(failing.revoked(grant(), java.util.List.of(owner), new Context(owner, "alice@example.com"))).verifyComplete();

        verify(mail).send(any(), any(), eq(alice.toString()), eq("alice@example.com"), any(), any());
        verify(inbox).sendLocalized(eq(owner), any(), eq(PlatformAdminAlerts.REVOKED), anyMap(), isNull(), anyMap());
        verify(inbox).sendLocalized(eq(alice), any(), eq(PlatformAdminAlerts.REVOKED), anyMap(), isNull(), anyMap());
    }

    @Test
    void withoutAnyFirstAdministratorOnlyTheBeneficiaryIsAlerted() {
        StepVerifier.create(alerts().granted(grant(), java.util.List.of(), new Context(null, "alice@example.com"))).verifyComplete();

        verify(mail, times(1)).send(any(), any(), eq(alice.toString()), eq("alice@example.com"), any(), any());
        verify(inbox, times(1)).sendLocalized(eq(alice), any(), any(), anyMap(), any(), anyMap());
        verify(inbox, never()).sendLocalized(eq(owner), any(), any(), anyMap(), any(), anyMap());
    }

    // ── with the multi-channel notifier (2026-12-14): one critical message per person, no duplicate legacy sends ──

    @Test
    void withTheNotifierEachPersonGetsOneCriticalMessageAndNothingIsSentTwice() {
        var notifier = mock(com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.class);
        when(notifier.notifyUser(any())).thenReturn(Mono.just(java.util.List.of("IN_APP")));
        when(identity.resolveCurrentMailbox()).thenReturn(Mono.just("owner@gmail.com"));
        PlatformAdminAlerts a = alerts();
        a.setNotifier(notifier);
        PlatformRoleGrant g = grant();

        StepVerifier.create(a.granted(g, java.util.List.of(owner), new Context(owner, "alice@example.com"))).verifyComplete();

        ArgumentCaptor<com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification> c =
                ArgumentCaptor.forClass(
                        com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification.class);
        verify(notifier, times(2)).notifyUser(c.capture());
        assertThat(c.getAllValues()).extracting(n -> n.userId()).containsExactlyInAnyOrder(owner, alice);
        assertThat(c.getAllValues()).allSatisfy(n -> {
            assertThat(n.kind()).isEqualTo(
                    com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind.CRITICAL);
            assertThat(n.templateKey()).isEqualTo(PlatformAdminAlerts.GRANTED);
        });
        assertThat(c.getAllValues().stream().filter(n -> n.userId().equals(alice)).findFirst().orElseThrow()
                .contact().email()).isEqualTo("alice@example.com");
        verify(mail, never()).send(any(), any(), any(), any(), any(), any());
        verify(inbox, never()).sendLocalized(any(), any(), any(), anyMap(), any(), anyMap());
    }

    @Test
    void aFailingNotifierNeverBlocksTheGrant() {
        var notifier = mock(com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.class);
        when(notifier.notifyUser(any())).thenReturn(Mono.error(new IllegalStateException("kernel down")));
        PlatformAdminAlerts a = alerts();
        a.setNotifier(notifier);

        StepVerifier.create(a.revoked(grant(), java.util.List.of(owner), Context.none())).verifyComplete();
    }
}
