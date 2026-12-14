package com.yowyob.tiibntick.core.notify.application.service;

import com.yowyob.tiibntick.core.notify.application.port.in.IInAppInboxUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.application.port.in.ISendNotificationUseCase;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationChannel;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserNotifierTest {

    private final ISendNotificationUseCase channels = mock(ISendNotificationUseCase.class);
    private final IInAppInboxUseCase inbox = mock(IInAppInboxUseCase.class);
    private final UUID user = UUID.randomUUID();

    private UserNotification of(Kind kind, Contact contact) {
        return new UserNotification("t", null, user, "tiibntick-go", "notify.x", Map.of(), kind, contact, Map.of());
    }

    private UserNotifier notifier(Map<String, List<String>> overrides) {
        when(inbox.sendLocalized(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(channels.send(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        return new UserNotifier(channels, inbox, overrides);
    }

    @Test
    void infoUsesTheInboxAndTheLiveChannelOnly() {
        StepVerifier.create(notifier(Map.of()).notifyUser(of(Kind.INFO, new Contact("a@b.c", "+237600000000"))))
                .assertNext(l -> assertThat(l).containsExactly("IN_APP", "WEBSOCKET")).verifyComplete();
        verify(channels, never()).send(any(), any(), any(), any(), any(), eq(NotificationChannel.EMAIL));
    }

    @Test
    void aSecretUsesEverySixChannelsWhenTheAddressesAreKnown() {
        StepVerifier.create(notifier(Map.of()).notifyUser(of(Kind.SECRET, new Contact("a@b.c", "+237600000000"))))
                .assertNext(l -> assertThat(l).containsExactlyInAnyOrder("IN_APP", "WEBSOCKET", "PUSH", "EMAIL", "SMS", "WHATSAPP"))
                .verifyComplete();
        verify(channels).send(any(), any(), any(), eq("a@b.c"), any(), eq(NotificationChannel.EMAIL));
        verify(channels).send(any(), any(), any(), eq("+237600000000"), any(), eq(NotificationChannel.SMS_LOCAL));
        verify(channels).send(any(), any(), any(), eq("+237600000000"), any(), eq(NotificationChannel.WHATSAPP));
    }

    @Test
    void aSecretIsPushedWithItsOwnNeutralTextNeverTheSecret() {
        var n = new UserNotification("t", null, user, "app", "notify.codes", Map.of("pickupCode", "123456"),
                Kind.SECRET, Contact.NONE, Map.of(), "notify.codes_ready");
        StepVerifier.create(notifier(Map.of()).notifyUser(n)).expectNextCount(1).verifyComplete();
        var model = org.mockito.ArgumentCaptor.forClass(com.yowyob.tiibntick.core.notify.domain.vo.NotificationModel.class);
        verify(channels).send(any(), any(), any(), any(), model.capture(), eq(NotificationChannel.PUSH_FCM));
        assertThat(model.getValue().templateKey()).isEqualTo("notify.codes_ready");
        assertThat(model.getValue().parameters()).isEmpty();
        assertThat(model.getValue().priority()).isEqualTo(com.yowyob.tiibntick.core.notify.domain.enums.NotificationPriority.HIGH);
    }

    @Test
    void anImportantPushIsSkippedWhileThePersonIsUsingTheApp() {
        when(inbox.sendLocalized(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(channels.send(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        var active = new UserNotifier(channels, inbox, Map.of(), (t, u) -> Mono.just(true));
        StepVerifier.create(active.notifyUser(of(Kind.IMPORTANT, Contact.NONE))).expectNextCount(1).verifyComplete();
        verify(channels, never()).send(any(), any(), any(), any(), any(), eq(NotificationChannel.PUSH_FCM));
    }

    @Test
    void aCriticalPushIsSentEvenWhileThePersonIsUsingTheApp() {
        when(inbox.sendLocalized(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(channels.send(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        var active = new UserNotifier(channels, inbox, Map.of(), (t, u) -> Mono.just(true));
        StepVerifier.create(active.notifyUser(of(Kind.CRITICAL, Contact.NONE))).expectNextCount(1).verifyComplete();
        verify(channels).send(any(), any(), any(), any(), any(), eq(NotificationChannel.PUSH_FCM));
    }

    @Test
    void anUnreadablePresenceMeansTheMessageIsStillPushed() {
        when(inbox.sendLocalized(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(channels.send(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        var unknown = new UserNotifier(channels, inbox, Map.of(),
                (t, u) -> Mono.error(new IllegalStateException("redis down")));
        StepVerifier.create(unknown.notifyUser(of(Kind.IMPORTANT, Contact.NONE))).expectNextCount(1).verifyComplete();
        verify(channels).send(any(), any(), any(), any(), any(), eq(NotificationChannel.PUSH_FCM));
    }

    @Test
    void criticalUsesWhatsAppAndSmsOnlyAsFallback() {
        var n = notifier(Map.of());
        StepVerifier.create(n.notifyUser(of(Kind.CRITICAL, new Contact("a@b.c", "+237600000000"))))
                .assertNext(l -> assertThat(l).contains("WHATSAPP").doesNotContain("SMS")).verifyComplete();
        verify(channels, never()).send(any(), any(), any(), any(), any(), eq(NotificationChannel.SMS_LOCAL));
    }

    @Test
    void criticalFallsBackToSmsWhenWhatsAppFails() {
        when(inbox.sendLocalized(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(channels.send(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(channels.send(any(), any(), any(), any(), any(), eq(NotificationChannel.WHATSAPP)))
                .thenReturn(Mono.error(new IllegalStateException("no whatsapp")));
        var n = new UserNotifier(channels, inbox, Map.of());
        StepVerifier.create(n.notifyUser(of(Kind.CRITICAL, new Contact(null, "+237600000000"))))
                .assertNext(l -> assertThat(l).contains("SMS").doesNotContain("WHATSAPP")).verifyComplete();
    }

    @Test
    void theSameMessageToTheSamePersonIsSentOnceWithinTheWindow() {
        var n = notifier(Map.of()).withDedupe(60);
        var msg = of(Kind.INFO, Contact.NONE);

        StepVerifier.create(n.notifyUser(msg)).assertNext(l -> assertThat(l).isNotEmpty()).verifyComplete();
        StepVerifier.create(n.notifyUser(msg)).assertNext(l -> assertThat(l).isEmpty()).verifyComplete();
        verify(inbox, org.mockito.Mockito.times(1)).sendLocalized(any(), any(), any(), any(), any(), any());
    }

    @Test
    void anotherParameterIsAnotherMessage() {
        RecentMessages r = new RecentMessages(60);
        assertThat(r.firstTime("a", 1_000)).isTrue();
        assertThat(r.firstTime("a", 2_000)).isFalse();
        assertThat(r.firstTime("b", 2_000)).isTrue();
        assertThat(r.firstTime("a", 61_001)).isTrue();
        assertThat(new RecentMessages(0).firstTime("a", 1)).isTrue();
        assertThat(new RecentMessages(0).firstTime("a", 2)).isTrue();
    }

    @Test
    void liveIsTheLiveChannelAndAPushWhenAway() {
        StepVerifier.create(notifier(Map.of()).notifyUser(of(Kind.LIVE, Contact.NONE)))
                .assertNext(l -> assertThat(l).containsExactlyInAnyOrder("WEBSOCKET", "PUSH")).verifyComplete();
    }

    @Test
    void aPersonWithoutAnAccountIsReachedByWhatsAppAndSmsOnly() {
        var n = notifier(Map.of());
        var a = new com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.AddressNotification(
                "t", null, "notify.recipient_code", Map.of("deliveryCode", "222222"), Kind.SECRET,
                new Contact(null, "+237611111111"));
        StepVerifier.create(n.notifyAddress(a))
                .assertNext(l -> assertThat(l).containsExactlyInAnyOrder("WHATSAPP", "SMS")).verifyComplete();
        verify(inbox, never()).sendLocalized(any(), any(), any(), any(), any(), any());
        verify(channels).send(any(), any(), eq(null), eq("+237611111111"), any(), eq(NotificationChannel.SMS_LOCAL));
    }

    @Test
    void channelsThatNeedAnAddressAreDroppedWithoutOne() {
        StepVerifier.create(notifier(Map.of()).notifyUser(of(Kind.CRITICAL, Contact.NONE)))
                .assertNext(l -> assertThat(l).containsExactly("IN_APP", "WEBSOCKET", "PUSH")).verifyComplete();
    }

    @Test
    void aFailingChannelDoesNotStopTheOthers() {
        when(inbox.sendLocalized(any(), any(), any(), any(), any(), any())).thenReturn(Mono.error(new IllegalStateException("down")));
        when(channels.send(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        StepVerifier.create(new UserNotifier(channels, inbox, Map.of()).notifyUser(of(Kind.IMPORTANT, Contact.NONE)))
                .assertNext(l -> assertThat(l).containsExactly("WEBSOCKET", "PUSH")).verifyComplete();
    }

    @Test
    void configurationOverridesTheDefaults() {
        StepVerifier.create(notifier(Map.of("SECRET", List.of("in_app", "email")))
                        .notifyUser(of(Kind.SECRET, new Contact("a@b.c", "+237"))))
                .assertNext(l -> assertThat(l).containsExactly("IN_APP", "EMAIL")).verifyComplete();
    }
}
