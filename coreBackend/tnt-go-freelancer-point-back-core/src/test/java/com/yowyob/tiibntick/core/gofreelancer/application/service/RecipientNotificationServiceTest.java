package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("What the recipient is told, by mode (D-314, D-315)")
class RecipientNotificationServiceTest {

    private final UUID tenant = UUID.randomUUID(), owner = UUID.randomUUID(), account = UUID.randomUUID(),
            deliveryId = UUID.randomUUID(), needId = UUID.randomUUID();

    private final PushNotificationPort notifications = mock(PushNotificationPort.class);
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final IDeliveryNeedRepository needs = mock(IDeliveryNeedRepository.class);
    private final DeliveryRepository deliveries = mock(DeliveryRepository.class);
    private final ParcelParties parties = mock(ParcelParties.class);
    private final HandoverCodeService handoverCodes = new HandoverCodeService(needs, deliveries, mock(DeliveryOtpService.class));
    private final HandoverCodeNotifier ownerNotifier = mock(HandoverCodeNotifier.class);
    private final ParcelCodeService parcelCodes = mock(ParcelCodeService.class);
    private final DeliveryOtpService otp = mock(DeliveryOtpService.class);
    private RecipientNotificationService service;

    @BeforeEach
    void setUp() {
        service = new RecipientNotificationService(notifications, users, needs, deliveries, parties, handoverCodes,
                ownerNotifier, parcelCodes, otp);
        ReflectionTestUtils.setField(service, "trackingBaseUrl", "");
        handoverCodes.setParties(parties);
        when(ownerNotifier.announce(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(notifications.notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(notifications.notifyUser(any(), any(), anyString(), anyString(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(notifications.sendInApp(any(), any(), anyString(), any())).thenReturn(Mono.empty());
        when(parcelCodes.sendDeliveryToRecipient(deliveryId)).thenReturn(Mono.empty());
        when(parties.recipientAccountOf(any())).thenReturn(Mono.empty());
        when(users.findByCoreUserId(any())).thenReturn(Mono.just(GofpUser.builder().coreUserId(owner)
                .firstName("Paul").lastName("Typed").build()));
    }

    private DeliveryNeed need(RecipientMode mode, String email, String phone) {
        return DeliveryNeed.builder().id(needId).userId(owner).senderFirstName("Paul").senderLastName("Typed")
                .recipientFirstName("Awa").recipientLastName("Mballa").recipientMode(mode).recipientEmail(email)
                .recipientPhone(phone).recipientLanguage("en").build();
    }

    @Test
    @DisplayName("ACCOUNT: the owner only gets the pickup code; the recipient is told on screen and by e-mail, and the delivery code goes into their parcel chat")
    void accountRecipient() {
        DeliveryNeed need = need(RecipientMode.ACCOUNT, null, null);
        need.setRecipientUserId(account);
        when(parties.recipientAccountOf(need)).thenReturn(Mono.just(account));
        when(users.findByCoreUserId(account)).thenReturn(Mono.just(GofpUser.builder().coreUserId(account)
                .email("marie@example.org").phone("+237699123456").build()));

        service.onElection(tenant, deliveryId, need, "TNT-1", "111111", "222222").block();

        verify(ownerNotifier).announce(eq(tenant), eq(owner), eq("TNT-1"), eq("111111"), isNull(), isNull());
        verify(notifications).notifyUser(eq(tenant), eq(account), eq("IMPORTANT"),
                eq(GofpNotificationTemplates.PARCEL_INCOMING), any(), eq("marie@example.org"), eq("+237699123456"), isNull());
        verify(parcelCodes).sendDeliveryToRecipient(deliveryId);
        verify(notifications).sendInApp(eq(tenant), eq(owner), eq(GofpNotificationTemplates.PARCEL_CODE_SENT), any());
        verify(notifications, never()).notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any());
        verify(notifications, org.mockito.Mockito.times(1)).notifyUser(any(), eq(account), anyString(), anyString(), any(),
                any(), any(), any());
    }

    @Test
    @DisplayName("EXTERNAL: the code goes in the message to the recipient's e-mail and phone, in their language; the owner does not get it")
    void externalRecipient() {
        DeliveryNeed need = need(RecipientMode.EXTERNAL, "awa@example.org", "+237699123456");

        service.onElection(tenant, deliveryId, need, "TNT-1", "111111", "222222").block();

        verify(ownerNotifier).announce(eq(tenant), eq(owner), eq("TNT-1"), eq("111111"), isNull(), isNull());
        ArgumentCaptor<Map<String, Object>> params = ArgumentCaptor.forClass(Map.class);
        verify(notifications).notifyAddress(eq(tenant), eq("SECRET"), eq(GofpNotificationTemplates.PARCEL_EXTERNAL_NOLINK),
                params.capture(), eq("awa@example.org"), eq("+237699123456"), eq("en"));
        assertThat(params.getValue()).containsEntry("deliveryCode", "222222").containsEntry("sender", "Paul Typed")
                .doesNotContainKey("trackUrl");
        verify(parcelCodes, never()).sendDeliveryToRecipient(any());
        verify(notifications).sendInApp(eq(tenant), eq(owner), eq(GofpNotificationTemplates.PARCEL_CODE_SENT), any());
    }

    @Test
    @DisplayName("EXTERNAL with a tracking page configured: the message carries the link")
    void externalWithTrackingLink() {
        ReflectionTestUtils.setField(service, "trackingBaseUrl", "https://go.example.org/suivi/");
        service.onElection(tenant, deliveryId, need(RecipientMode.EXTERNAL, "awa@example.org", null), "TNT-1", "1", "2").block();

        ArgumentCaptor<Map<String, Object>> params = ArgumentCaptor.forClass(Map.class);
        verify(notifications).notifyAddress(eq(tenant), eq("SECRET"), eq(GofpNotificationTemplates.PARCEL_EXTERNAL),
                params.capture(), eq("awa@example.org"), isNull(), eq("en"));
        assertThat(params.getValue()).containsEntry("trackUrl", "https://go.example.org/suivi/TNT-1");
    }

    @Test
    @DisplayName("EXTERNAL whose e-mail turns out to be an account: told as an account (D-315 Q6)")
    void externalThatIsAnAccount() {
        DeliveryNeed need = need(RecipientMode.EXTERNAL, "marie@example.org", null);
        when(parties.recipientAccountOf(need)).thenReturn(Mono.just(account));
        when(users.findByCoreUserId(account)).thenReturn(Mono.just(GofpUser.builder().coreUserId(account)
                .email("marie@example.org").build()));

        service.onElection(tenant, deliveryId, need, "TNT-1", "1", "2").block();

        verify(parcelCodes).sendDeliveryToRecipient(deliveryId);
        verify(notifications, never()).notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("the modes where the sender keeps the code tell nobody and give the owner both codes")
    void senderHeldModes() {
        for (RecipientMode mode : List.of(RecipientMode.SELF, RecipientMode.NO_CONTACT, RecipientMode.SURPRISE_DISCREET,
                RecipientMode.SURPRISE_SILENT)) {
            service.onElection(tenant, deliveryId, need(mode, "awa@example.org", "699123456"), "TNT-1", "111111", "222222").block();
            verify(ownerNotifier).announce(tenant, owner, "TNT-1", "111111", "222222", null);
            org.mockito.Mockito.clearInvocations(ownerNotifier);
        }
        verify(notifications, never()).notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any());
        verify(parcelCodes, never()).sendDeliveryToRecipient(any());
        verifyNoInteractions(deliveries);
    }

    @Test
    @DisplayName("an older need (no mode) with a contact that is not an account: the owner keeps the code and the recipient gets it too")
    void olderNeedWithContact() {
        DeliveryNeed need = need(null, null, "699123456");

        service.onElection(tenant, deliveryId, need, "TNT-1", "111111", "222222").block();

        verify(ownerNotifier).announce(eq(tenant), eq(owner), eq("TNT-1"), eq("111111"), eq("222222"), isNull());
        verify(notifications).notifyAddress(eq(tenant), eq("SECRET"), eq(GofpNotificationTemplates.PARCEL_EXTERNAL_NOLINK),
                any(), isNull(), eq("699123456"), eq("en"));
    }

    @Test
    @DisplayName("a failing channel never fails the election")
    void failureIsContained() {
        when(notifications.notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any()))
                .thenReturn(Mono.error(new IllegalStateException("kernel down")));
        service.onElection(tenant, deliveryId, need(RecipientMode.EXTERNAL, "awa@example.org", null), "TNT-1", "1", "2").block();
    }

    @Test
    @DisplayName("last leg: a surprise recipient reached by e-mail is told once, with the gift message; a silent one never")
    void lastLeg() {
        DeliveryNeed surprise = need(RecipientMode.SURPRISE_DISCREET, "awa@example.org", null);
        surprise.setGiftMessage("Joyeux anniversaire");
        when(needs.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));

        service.onLastLeg(tenant, surprise, "TNT-1").block();

        verify(notifications).notifyAddress(eq(tenant), eq("IMPORTANT"), eq(GofpNotificationTemplates.PARCEL_ARRIVING_GIFT),
                any(), eq("awa@example.org"), isNull(), eq("en"));
        assertThat(surprise.getArrivalNotifiedAt()).isNotNull();
        service.onLastLeg(tenant, surprise, "TNT-1").block();
        verify(notifications, org.mockito.Mockito.times(1)).notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any());

        service.onLastLeg(tenant, need(RecipientMode.SURPRISE_SILENT, "awa@example.org", "699123456"), "TNT-1").block();
        service.onLastLeg(tenant, need(RecipientMode.SELF, null, null), "TNT-1").block();
        verify(notifications, org.mockito.Mockito.times(1)).notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("a failed attempt tells the sender and, unless it is a surprise, the recipient; a delivery failed for good says it goes back")
    void attempts() {
        DeliveryNeed need = need(RecipientMode.EXTERNAL, "awa@example.org", null);
        service.onAttemptResult(tenant, need, "TNT-1", "DELIVERY_ATTEMPT_FAILED").block();
        verify(notifications).sendInApp(eq(tenant), eq(owner), eq(GofpNotificationTemplates.PARCEL_ATTEMPT_FAILED), any());
        verify(notifications).notifyAddress(eq(tenant), eq("IMPORTANT"), eq(GofpNotificationTemplates.PARCEL_ATTEMPT_FAILED),
                any(), eq("awa@example.org"), isNull(), eq("en"));

        service.onAttemptResult(tenant, need, "TNT-1", "FAILED").block();
        verify(notifications).sendInApp(eq(tenant), eq(owner), eq(GofpNotificationTemplates.PARCEL_RETURNED), any());

        service.onAttemptResult(tenant, need(RecipientMode.SURPRISE_DISCREET, "awa@example.org", null), "TNT-1", "FAILED").block();
        verify(notifications, org.mockito.Mockito.times(2)).notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any());

        service.onAttemptResult(tenant, need, "TNT-1", "IN_TRANSIT").block();
    }

    @Test
    @DisplayName("resend: only the owner, only where the recipient holds the code, and an account gets it in the parcel chat again")
    void resend() {
        DeliveryNeed need = need(RecipientMode.ACCOUNT, null, null);
        need.setRecipientUserId(account);
        Delivery delivery = new Delivery();
        delivery.setId(deliveryId);
        delivery.setDeliveryNeedId(needId);
        when(parties.ofAnyId(needId)).thenReturn(Mono.just(new ParcelParties.Context(delivery, need, owner, null, account,
                List.of())));
        when(deliveries.findByDeliveryNeedId(needId)).thenReturn(Mono.just(delivery));
        when(parties.recipientAccountOf(need)).thenReturn(Mono.just(account));

        service.resendDeliveryCode(needId, owner).block();
        verify(parcelCodes).sendDeliveryToRecipient(deliveryId);

        assertThatThrownBy(() -> service.resendDeliveryCode(needId, UUID.randomUUID()).block())
                .isInstanceOf(AccessDeniedException.class);

        DeliveryNeed mine = need(RecipientMode.SURPRISE_DISCREET, null, null);
        when(parties.ofAnyId(needId)).thenReturn(Mono.just(new ParcelParties.Context(delivery, mine, owner, null, null,
                List.of())));
        assertThatThrownBy(() -> service.resendDeliveryCode(needId, owner).block())
                .isInstanceOf(CodedStatusException.class)
                .extracting(e -> ((CodedStatusException) e).getCode()).isEqualTo(RecipientNotificationService.CODE_NOT_RESENDABLE);
    }

    @Test
    @DisplayName("reveal date of a discreet surprise: the recipient is told once with the gift message, then marked; a closed parcel is only marked")
    void reveal() {
        DeliveryNeed surprise = need(RecipientMode.SURPRISE_DISCREET, "awa@example.org", null);
        surprise.setGiftMessage("Joyeux anniversaire");
        when(needs.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));

        service.onReveal(tenant, surprise, "TNT-1", true).block();

        verify(notifications).notifyAddress(eq(tenant), eq("IMPORTANT"), eq(GofpNotificationTemplates.PARCEL_REVEAL),
                any(), eq("awa@example.org"), isNull(), eq("en"));
        assertThat(surprise.getRecipientInformedAt()).isNotNull();

        DeliveryNeed closed = need(RecipientMode.SURPRISE_DISCREET, "awa@example.org", null);
        service.onReveal(tenant, closed, "TNT-2", false).block();
        assertThat(closed.getRecipientInformedAt()).isNotNull();
        verify(notifications, org.mockito.Mockito.times(1)).notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("left at the relay: the sender is told, the recipient too unless it is a silent surprise, SELF or no contact; a reminder uses its own message")
    void heldAtRelay() {
        java.time.Instant until = java.time.Instant.parse("2026-12-30T10:00:00Z");
        DeliveryNeed external = need(RecipientMode.EXTERNAL, "awa@example.org", null);
        service.onHeldAtRelay(tenant, external, "TNT-1", "Relais Bastos", until, false).block();
        verify(notifications).sendInApp(eq(tenant), eq(owner), eq(GofpNotificationTemplates.PARCEL_HELD_AT_RELAY), any());
        verify(notifications).notifyAddress(eq(tenant), eq("IMPORTANT"), eq(GofpNotificationTemplates.PARCEL_HELD_AT_RELAY),
                any(), eq("awa@example.org"), isNull(), eq("en"));

        service.onHeldAtRelay(tenant, external, "TNT-1", "Relais Bastos", until, true).block();
        verify(notifications).sendInApp(eq(tenant), eq(owner), eq(GofpNotificationTemplates.PARCEL_STORAGE_REMINDER), any());

        for (RecipientMode mode : List.of(RecipientMode.SELF, RecipientMode.NO_CONTACT, RecipientMode.SURPRISE_SILENT)) {
            service.onHeldAtRelay(tenant, need(mode, "awa@example.org", "699123456"), "TNT-2", "R", until, false).block();
        }
        // D-348: a discreet surprise not yet revealed is silent too, at the relay and when the place changes
        DeliveryNeed hidden = need(RecipientMode.SURPRISE_DISCREET, "awa@example.org", null);
        service.onHeldAtRelay(tenant, hidden, "TNT-3", "R", until, false).block();
        service.onPlaceChanged(tenant, hidden, "TNT-3", "Relais Y").block();
        // external x2 (notice + reminder): two messages to an address, none for the silent modes nor the hidden surprise
        verify(notifications, org.mockito.Mockito.times(2)).notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any());
        // once revealed, the recipient is told like anybody else
        DeliveryNeed revealed = need(RecipientMode.SURPRISE_DISCREET, "awa@example.org", null);
        revealed.setRecipientInformedAt(java.time.Instant.now());
        service.onPlaceChanged(tenant, revealed, "TNT-3", "Relais Y").block();
        verify(notifications, org.mockito.Mockito.times(3)).notifyAddress(any(), anyString(), anyString(), any(), any(), any(), any());
    }
}
