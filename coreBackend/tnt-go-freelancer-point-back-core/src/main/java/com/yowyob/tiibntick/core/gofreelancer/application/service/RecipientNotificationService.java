package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientMode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tells the recipient of a parcel what the sender's mode allows (D-314, D-315): at the election of the courier, when
 * the courier sets out on the last leg, and when the sender asks for the code again. Everything a mode forbids is
 * simply not sent: a surprise stays quiet, the modes where the sender keeps everything tell nobody. A message that
 * cannot be delivered never fails the election; the owner is told when nobody could be reached.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecipientNotificationService {

    public static final String NOT_YOUR_PARCEL = "NOT_YOUR_PARCEL";
    public static final String NO_ONE_TO_TELL = "NO_ONE_TO_TELL";
    public static final String CODE_NOT_RESENDABLE = "CODE_NOT_RESENDABLE";

    private final PushNotificationPort notifications;
    private final GofpUserRepository users;
    private final IDeliveryNeedRepository needs;
    private final DeliveryRepository deliveries;
    private final ParcelParties parties;
    private final HandoverCodeService handoverCodes;
    private final HandoverCodeNotifier ownerNotifier;
    private final ParcelCodeService parcelCodes;
    private final DeliveryOtpService otp;

    /** Base of the public tracking page ({@code …/suivi/}); blank = messages without a link. */
    @Value("${tnt.gofp.recipient.tracking-base-url:}")
    private String trackingBaseUrl = "";

    /**
     * The codes were just created: the owner gets what he may read, the recipient gets what is theirs.
     *
     * @param pickupCode   the plain pickup code (never {@code null} here)
     * @param deliveryCode the plain delivery code
     */
    public Mono<Void> onElection(UUID tenantId, UUID deliveryId, DeliveryNeed need, String trackingCode,
                                 String pickupCode, String deliveryCode) {
        return handoverCodes.recipientHoldsDeliveryCode(need).flatMap(recipientHolds -> {
            Mono<Void> owner = ownerNotifier.announce(tenantId, need.getUserId(), trackingCode, pickupCode,
                    recipientHolds ? null : deliveryCode, null);
            Mono<Void> recipient = tellRecipient(tenantId, deliveryId, need, trackingCode, deliveryCode);
            return owner.then(recipient);
        }).onErrorResume(e -> {
            log.warn("RECIPIENT_NOTIFICATION_FAILED need={} delivery={}: {}", need.getId(), deliveryId, e.toString());
            return Mono.empty();
        });
    }

    private Mono<Void> tellRecipient(UUID tenantId, UUID deliveryId, DeliveryNeed need, String trackingCode,
                                     String deliveryCode) {
        RecipientMode mode = need.mode();
        if (mode != RecipientMode.ACCOUNT && mode != RecipientMode.EXTERNAL) {
            return Mono.empty();
        }
        // a Mono<Void> is always empty: the branch is chosen on the optional account, never with switchIfEmpty after it
        return senderName(need).flatMap(sender -> parties.recipientAccountOf(need)
                .map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty())
                .flatMap(account -> account.isPresent()
                        ? tellAccount(tenantId, deliveryId, need, trackingCode, sender, account.get())
                        : tellAddress(tenantId, need, trackingCode, sender, deliveryCode)));
    }

    private Mono<Void> tellAccount(UUID tenantId, UUID deliveryId, DeliveryNeed need, String trackingCode, String sender,
                                   UUID accountId) {
        Map<String, Object> params = Map.of("ref", ref(trackingCode), "sender", sender);
        return contactsOf(accountId).flatMap(c -> notifications.notifyUser(tenantId, accountId, "IMPORTANT",
                        GofpNotificationTemplates.PARCEL_INCOMING, params, c[0], c[1], null))
                .onErrorResume(e -> logAndGo("account message", need, e))
                .then(parcelCodes.sendDeliveryToRecipient(deliveryId)
                        .onErrorResume(e -> {
                            log.warn("RECIPIENT_NOTIFICATION_STEP_FAILED step=code in the parcel chat need={}: {}",
                                    need.getId(), e.toString());
                            return Mono.empty();
                        })
                        .then())
                .then(codeSentToSender(tenantId, need, trackingCode, "TiiBnTick"));
    }

    private Mono<Void> tellAddress(UUID tenantId, DeliveryNeed need, String trackingCode, String sender,
                                   String deliveryCode) {
        String email = need.getRecipientEmail();
        String phone = need.getRecipientPhone();
        boolean hasEmail = email != null && !email.isBlank();
        boolean hasPhone = phone != null && !phone.isBlank();
        if (!hasEmail && !hasPhone) {
            return notifications.sendInApp(tenantId, need.getUserId(), GofpNotificationTemplates.PARCEL_RECIPIENT_UNREACHED,
                    Map.of("ref", ref(trackingCode), "recipient", recipientLabel(need)))
                    .onErrorResume(e -> logAndGo("unreached notice", need, e));
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("ref", ref(trackingCode));
        params.put("sender", sender);
        params.put("deliveryCode", deliveryCode);
        boolean link = trackingBaseUrl != null && !trackingBaseUrl.isBlank() && trackingCode != null && !trackingCode.isBlank();
        if (link) {
            params.put("trackUrl", trackingBaseUrl.strip() + trackingCode.strip());
        }
        String channels = (hasEmail ? "e-mail" : "") + (hasEmail && hasPhone ? " + " : "") + (hasPhone ? "SMS" : "");
        return notifications.notifyAddress(tenantId, "SECRET",
                        link ? GofpNotificationTemplates.PARCEL_EXTERNAL : GofpNotificationTemplates.PARCEL_EXTERNAL_NOLINK,
                        params, hasEmail ? email.strip() : null, hasPhone ? phone.strip() : null, need.getRecipientLanguage())
                .onErrorResume(e -> logAndGo("message to the address", need, e))
                .then(codeSentToSender(tenantId, need, trackingCode, channels));
    }

    private Mono<Void> codeSentToSender(UUID tenantId, DeliveryNeed need, String trackingCode, String channels) {
        return notifications.sendInApp(tenantId, need.getUserId(), GofpNotificationTemplates.PARCEL_CODE_SENT,
                        Map.of("ref", ref(trackingCode), "recipient", recipientLabel(need), "channels", channels))
                .onErrorResume(e -> logAndGo("code-sent notice", need, e));
    }

    /**
     * The courier sets out on the last leg: a surprise recipient who can be reached is told the courier is coming,
     * with the gift message; any other recipient reached by a contact is told too. Once only per need.
     */
    public Mono<Void> onLastLeg(UUID tenantId, DeliveryNeed need, String trackingCode) {
        RecipientMode mode = need.mode();
        if (need.getArrivalNotifiedAt() != null || mode == RecipientMode.SELF || mode == RecipientMode.NO_CONTACT
                || mode == RecipientMode.SURPRISE_SILENT) {
            return Mono.empty();
        }
        String gift = mode == RecipientMode.SURPRISE_DISCREET && need.getGiftMessage() != null ? need.getGiftMessage() : "";
        Map<String, Object> params = Map.of("ref", ref(trackingCode), "giftMessage", gift);
        String key = gift.isEmpty() ? GofpNotificationTemplates.PARCEL_ARRIVING
                : GofpNotificationTemplates.PARCEL_ARRIVING_GIFT;
        Mono<Void> told = parties.recipientAccountOf(need)
                .flatMap(accountId -> contactsOf(accountId)
                        .flatMap(c -> notifications.notifyUser(tenantId, accountId, "IMPORTANT", key, params,
                                c[0], c[1], null))
                        .thenReturn(true))
                .switchIfEmpty(Mono.defer(() -> {
                    boolean contact = notBlank(need.getRecipientEmail()) || notBlank(need.getRecipientPhone());
                    if (!contact) {
                        return Mono.just(false);
                    }
                    return notifications.notifyAddress(tenantId, "IMPORTANT", key, params,
                                    notBlank(need.getRecipientEmail()) ? need.getRecipientEmail().strip() : null,
                                    notBlank(need.getRecipientPhone()) ? need.getRecipientPhone().strip() : null,
                                    need.getRecipientLanguage())
                            .thenReturn(true);
                }))
                .onErrorResume(e -> {
                    logAndGo("arrival message", need, e);
                    return Mono.just(false);
                })
                .flatMap(sent -> {
                    if (!sent) {
                        return Mono.empty();
                    }
                    need.setArrivalNotifiedAt(Instant.now());
                    need.markNotNew();
                    return needs.save(need).then();
                });
        return told;
    }

    /**
     * A hand-over attempt failed (the delivery is waiting for another try) or the delivery failed for good (it goes
     * back to the sender): the sender is told, and the recipient too unless it is a surprise.
     */
    public Mono<Void> onAttemptResult(UUID tenantId, DeliveryNeed need, String trackingCode, String status) {
        boolean failedForGood = "FAILED".equals(status);
        if (!failedForGood && !"DELIVERY_ATTEMPT_FAILED".equals(status)) {
            return Mono.empty();
        }
        String key = failedForGood ? GofpNotificationTemplates.PARCEL_RETURNED : GofpNotificationTemplates.PARCEL_ATTEMPT_FAILED;
        Map<String, Object> params = Map.of("ref", ref(trackingCode));
        Mono<Void> sender = notifications.sendInApp(tenantId, need.getUserId(), key, params)
                .onErrorResume(e -> logAndGo("sender attempt notice", need, e));
        RecipientMode mode = need.mode();
        if (mode == RecipientMode.SELF || mode == RecipientMode.NO_CONTACT || mode.isSurprise()) {
            return sender;
        }
        Mono<Void> recipient = parties.recipientAccountOf(need)
                .flatMap(accountId -> notifications.sendInApp(tenantId, accountId, key, params).thenReturn(true))
                .switchIfEmpty(Mono.defer(() -> {
                    boolean contact = notBlank(need.getRecipientEmail()) || notBlank(need.getRecipientPhone());
                    return !contact ? Mono.just(false)
                            : notifications.notifyAddress(tenantId, "IMPORTANT", key, params,
                                    notBlank(need.getRecipientEmail()) ? need.getRecipientEmail().strip() : null,
                                    notBlank(need.getRecipientPhone()) ? need.getRecipientPhone().strip() : null,
                                    need.getRecipientLanguage()).thenReturn(true);
                }))
                .onErrorResume(e -> {
                    logAndGo("recipient attempt notice", need, e);
                    return Mono.just(false);
                })
                .then();
        return sender.then(recipient);
    }

    /**
     * The reveal date of a discreet surprise has come (D-314): the recipient is told a parcel is meant for them, with
     * the gift message, and not again. A parcel already delivered, cancelled or failed is only marked.
     */
    public Mono<Void> onReveal(UUID tenantId, DeliveryNeed need, String trackingCode, boolean parcelStillOpen) {
        need.setRecipientInformedAt(Instant.now());
        need.markNotNew();
        Mono<Void> save = needs.save(need).then();
        if (!parcelStillOpen || need.mode() != RecipientMode.SURPRISE_DISCREET) {
            return save;
        }
        Map<String, Object> params = Map.of("ref", ref(trackingCode),
                "giftMessage", need.getGiftMessage() == null ? "" : need.getGiftMessage());
        Mono<Void> told = parties.recipientAccountOf(need)
                .flatMap(accountId -> contactsOf(accountId)
                        .flatMap(c -> notifications.notifyUser(tenantId, accountId, "IMPORTANT",
                                GofpNotificationTemplates.PARCEL_REVEAL, params, c[0], c[1], null))
                        .thenReturn(true))
                .switchIfEmpty(Mono.defer(() -> !notBlank(need.getRecipientEmail()) && !notBlank(need.getRecipientPhone())
                        ? Mono.just(false)
                        : notifications.notifyAddress(tenantId, "IMPORTANT", GofpNotificationTemplates.PARCEL_REVEAL, params,
                                notBlank(need.getRecipientEmail()) ? need.getRecipientEmail().strip() : null,
                                notBlank(need.getRecipientPhone()) ? need.getRecipientPhone().strip() : null,
                                need.getRecipientLanguage()).thenReturn(true)))
                .onErrorResume(e -> {
                    logAndGo("reveal message", need, e);
                    return Mono.just(false);
                })
                .then();
        return told.then(save);
    }

    /** Who a parcel was meant for before a change: kept to tell them it is no longer theirs. */
    public record Audience(RecipientMode mode, UUID accountUserId, String email, String phone, String language) { }

    /** The person (or address) the parcel is currently meant for, read before the need changes. */
    public Mono<Audience> audienceOf(DeliveryNeed need) {
        return parties.recipientAccountOf(need).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty())
                .map(account -> new Audience(need.mode(), account.orElse(null), need.getRecipientEmail(),
                        need.getRecipientPhone(), need.getRecipientLanguage()));
    }

    /**
     * The sender changed the recipient (D-315 Q7): the former recipient is told the parcel is no longer theirs
     * (never in a surprise or when nobody was told), the new one is told as at the election, with the new code.
     */
    public Mono<Void> onRecipientChanged(UUID tenantId, UUID deliveryId, Audience former, DeliveryNeed need,
                                         String trackingCode, String newDeliveryCode) {
        Mono<Void> oldOne = tellReplaced(tenantId, former, trackingCode);
        Mono<Void> newOne = newDeliveryCode == null || deliveryId == null ? Mono.empty()
                : tellRecipient(tenantId, deliveryId, need, trackingCode, newDeliveryCode);
        return oldOne.then(newOne).onErrorResume(e -> logAndGo("recipient change", need, e));
    }

    private Mono<Void> tellReplaced(UUID tenantId, Audience former, String trackingCode) {
        if (former == null || former.mode() == null || former.mode() == RecipientMode.SELF
                || former.mode() == RecipientMode.NO_CONTACT || former.mode().isSurprise()) {
            return Mono.empty();
        }
        Map<String, Object> params = Map.of("ref", ref(trackingCode));
        if (former.accountUserId() != null) {
            return contactsOf(former.accountUserId())
                    .flatMap(c -> notifications.notifyUser(tenantId, former.accountUserId(), "IMPORTANT",
                            GofpNotificationTemplates.PARCEL_RECIPIENT_REPLACED, params, c[0], c[1], null))
                    .onErrorResume(e -> {
                        log.warn("RECIPIENT_NOTIFICATION_STEP_FAILED step=former account notice: {}", e.toString());
                        return Mono.empty();
                    });
        }
        if (!notBlank(former.email()) && !notBlank(former.phone())) {
            return Mono.empty();
        }
        return notifications.notifyAddress(tenantId, "IMPORTANT", GofpNotificationTemplates.PARCEL_RECIPIENT_REPLACED,
                        params, notBlank(former.email()) ? former.email().strip() : null,
                        notBlank(former.phone()) ? former.phone().strip() : null, former.language())
                .onErrorResume(e -> {
                    log.warn("RECIPIENT_NOTIFICATION_STEP_FAILED step=former address notice: {}", e.toString());
                    return Mono.empty();
                });
    }

    /**
     * The parcel waits at the destination relay (D-315 Q5): the sender is told, and the recipient too, unless nobody
     * was meant to be told (SELF, no contact, silent surprise, discreet surprise not yet revealed — D-348).
     *
     * @param reminder {@code true} for a reminder, {@code false} for the first notice
     */
    public Mono<Void> onHeldAtRelay(UUID tenantId, DeliveryNeed need, String trackingCode, String relayName, Instant until,
                                    boolean reminder) {
        String key = reminder ? GofpNotificationTemplates.PARCEL_STORAGE_REMINDER : GofpNotificationTemplates.PARCEL_HELD_AT_RELAY;
        Map<String, Object> params = Map.of("ref", ref(trackingCode),
                "relay", relayName == null || relayName.isBlank() ? "de destination" : relayName,
                "until", until == null ? "" : until.atZone(java.time.ZoneOffset.UTC).toLocalDate().toString());
        return tellSenderAndRecipient(tenantId, need, key, params);
    }

    /**
     * The parcel now goes to another place (D-342): the sender and the recipient are told, the recipient unless nobody
     * was meant to be told (SELF, no contact, silent surprise).
     */
    public Mono<Void> onPlaceChanged(UUID tenantId, DeliveryNeed need, String trackingCode, String place) {
        return tellSenderAndRecipient(tenantId, need, GofpNotificationTemplates.PARCEL_PLACE_CHANGED,
                Map.of("ref", ref(trackingCode), "place", place == null ? "" : place));
    }

    private Mono<Void> tellSenderAndRecipient(UUID tenantId, DeliveryNeed need, String key, Map<String, Object> params) {
        Mono<Void> sender = notifications.sendInApp(tenantId, need.getUserId(), key, params)
                .onErrorResume(e -> logAndGo("sender notice " + key, need, e));
        RecipientMode mode = need.mode();
        // D-348: a discreet surprise stays silent for the recipient until the reveal message has gone out
        boolean surpriseNotRevealed = mode == RecipientMode.SURPRISE_DISCREET && need.getRecipientInformedAt() == null;
        if (mode == RecipientMode.SELF || mode == RecipientMode.NO_CONTACT || mode == RecipientMode.SURPRISE_SILENT
                || surpriseNotRevealed) {
            return sender;
        }
        Mono<Void> recipient = parties.recipientAccountOf(need)
                .flatMap(accountId -> contactsOf(accountId)
                        .flatMap(c -> notifications.notifyUser(tenantId, accountId, "IMPORTANT", key, params, c[0], c[1], null))
                        .thenReturn(true))
                .switchIfEmpty(Mono.defer(() -> !notBlank(need.getRecipientEmail()) && !notBlank(need.getRecipientPhone())
                        ? Mono.just(false)
                        : notifications.notifyAddress(tenantId, "IMPORTANT", key, params,
                                notBlank(need.getRecipientEmail()) ? need.getRecipientEmail().strip() : null,
                                notBlank(need.getRecipientPhone()) ? need.getRecipientPhone().strip() : null,
                                need.getRecipientLanguage()).thenReturn(true)))
                .onErrorResume(e -> {
                    logAndGo("recipient notice " + key, need, e);
                    return Mono.just(false);
                })
                .then();
        return sender.then(recipient);
    }

    /** The owner asks for the delivery code to be sent again to the recipient, without ever reading it. */
    public Mono<Void> resendDeliveryCode(UUID anyParcelId, UUID callerUserId) {
        return resendLimit.check(callerUserId).then(Mono.defer(() -> resendDeliveryCodeNow(anyParcelId, callerUserId)));
    }

    /** D-349: 30 re-sends a minute per user. */
    private final PerUserRateLimiter resendLimit = new PerUserRateLimiter(30);

    private Mono<Void> resendDeliveryCodeNow(UUID anyParcelId, UUID callerUserId) {
        return parties.ofAnyId(anyParcelId).map(ParcelParties.Context::need)
                .flatMap(need -> callerUserId != null && callerUserId.equals(need.getUserId())
                        ? Mono.just(need)
                        : Mono.<DeliveryNeed>error(new AccessDeniedException("This delivery need belongs to another user")))
                .flatMap(need -> deliveries.findByDeliveryNeedId(need.getId())
                        .switchIfEmpty(Mono.error(() -> new CodedStatusException(HttpStatus.CONFLICT,
                                HandoverCodeService.NO_COURIER_YET, "No courier has been elected for this delivery need yet")))
                        .flatMap(delivery -> {
                            RecipientMode mode = need.mode();
                            if (mode.senderHoldsDeliveryCode() || !HandoverCodeService.deliveryStillOpen(delivery)) {
                                return Mono.<Void>error(new CodedStatusException(HttpStatus.CONFLICT, CODE_NOT_RESENDABLE,
                                        "Le code de livraison n'est pas envoyé à un destinataire dans ce cas"));
                            }
                            return parties.recipientAccountOf(need).flatMap(accountId ->
                                            parcelCodes.sendDeliveryToRecipient(delivery.getId()).then(Mono.just(true)))
                                    .switchIfEmpty(Mono.defer(() -> {
                                        if (!notBlank(need.getRecipientEmail()) && !notBlank(need.getRecipientPhone())) {
                                            return Mono.<Boolean>error(new CodedStatusException(HttpStatus.CONFLICT,
                                                    NO_ONE_TO_TELL, "Aucun contact du destinataire : donnez-lui le code vous-même"));
                                        }
                                        return otp.readHandoverCodes(delivery, false, true)
                                                .flatMap(c -> senderName(need).flatMap(sender -> tellAddress(
                                                        TenantContextHolder.marketTenant(),
                                                        need, delivery.getTrackingCode(), sender, c.deliveryCode())))
                                                .thenReturn(true);
                                    })).then();
                        }));
    }

    /** E-mail and phone of an account ({@code null}s when its row is unknown): one lookup, one message. */
    private Mono<String[]> contactsOf(UUID accountId) {
        return users.findByCoreUserId(accountId)
                .map(u -> new String[] {u.getEmail(), u.getPhone()})
                .defaultIfEmpty(new String[] {null, null});
    }

    private Mono<String> senderName(DeliveryNeed need) {
        String typed = ((need.getSenderFirstName() == null ? "" : need.getSenderFirstName()) + " "
                + (need.getSenderLastName() == null ? "" : need.getSenderLastName())).strip();
        if (!typed.isEmpty()) {
            return Mono.just(typed);
        }
        return users.findByCoreUserId(need.getUserId())
                .map(u -> ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                        + (u.getLastName() == null ? "" : u.getLastName())).strip())
                .filter(n -> !n.isEmpty())
                .defaultIfEmpty("TiiBnTick");
    }

    private static String recipientLabel(DeliveryNeed need) {
        String name = ((need.getRecipientFirstName() == null ? "" : need.getRecipientFirstName()) + " "
                + (need.getRecipientLastName() == null ? "" : need.getRecipientLastName())).strip();
        return name.isEmpty() ? "le destinataire" : name;
    }

    private static String ref(String trackingCode) {
        return trackingCode != null && !trackingCode.isBlank() ? " " + trackingCode : "";
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static Mono<Void> logAndGo(String what, DeliveryNeed need, Throwable e) {
        log.warn("RECIPIENT_NOTIFICATION_STEP_FAILED step={} need={}: {}", what, need.getId(), e.toString());
        return Mono.empty();
    }
}
