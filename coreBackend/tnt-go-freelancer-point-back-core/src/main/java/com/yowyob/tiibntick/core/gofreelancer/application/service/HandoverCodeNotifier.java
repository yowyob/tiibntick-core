package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IMailboxPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/**
 * Sends the two handover codes of a delivery to the person who owns the request, the moment they are created
 * (at the election of the courier), over every Kernel channel: the in-app inbox, the live channel, the mobile
 * push (with a neutral text, never the codes), e-mail, SMS and WhatsApp. E-mail, SMS and WhatsApp go to the
 * caller's own mailbox (recovery address first) and phone (see {@link IMailboxPort}); the Kernel gives no way to
 * read another person's address. The Kernel applies each person's own channel preferences.
 *
 * <p>Best effort: a failure never undoes the election, and every channel is independent.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HandoverCodeNotifier {

    /** The push text: tells that codes exist, never what they are. */
    static final String CODES_READY = com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates.HANDOVER_CODES_READY;

    private final PushNotificationPort notifications;
    private final IMailboxPort mailbox;

    /**
     * @param tenantId    tenant whose feed the owner reads
     * @param ownerUserId account of the owner of the request
     * @param trackingCode public tracking code, may be {@code null}
     */
    public Mono<Void> announce(UUID tenantId, UUID ownerUserId, String trackingCode,
                               String pickupCode, String deliveryCode) {
        return announce(tenantId, ownerUserId, trackingCode, pickupCode, deliveryCode, null);
    }

    /**
     * Same, and the delivery code alone goes to the parcel's recipient by WhatsApp and SMS when the request names
     * their phone: the recipient has no account, and is the one who must give the code to the courier.
     */
    public Mono<Void> announce(UUID tenantId, UUID ownerUserId, String trackingCode,
                               String pickupCode, String deliveryCode, String recipientPhone) {
        if (ownerUserId == null || pickupCode == null) {
            return Mono.empty();
        }
        // D-314: without a delivery code the owner is only given the pickup code (the recipient holds the other)
        boolean ownerSeesBoth = deliveryCode != null;
        String ref = trackingCode != null && !trackingCode.isBlank() ? " " + trackingCode : "";
        Map<String, Object> params = ownerSeesBoth
                ? Map.of("ref", ref, "pickupCode", pickupCode, "deliveryCode", deliveryCode)
                : Map.of("ref", ref, "pickupCode", pickupCode);
        Mono<Void> toRecipient = deliveryCode == null || recipientPhone == null || recipientPhone.isBlank() ? Mono.empty()
                : notifications.notifyAddress(tenantId, "SECRET", GofpNotificationTemplates.HANDOVER_RECIPIENT_CODE,
                        Map.of("ref", ref, "deliveryCode", deliveryCode), null, recipientPhone.trim())
                .onErrorResume(e -> {
                    log.warn("Delivery code not sent to the recipient: {}", e.getMessage());
                    return Mono.empty();
                });
        Mono<Void> toOwner = mailbox.currentContact()
                .map(c -> new String[] {c[0], c[1]})
                .defaultIfEmpty(new String[] {null, null})
                .onErrorReturn(new String[] {null, null})
                .flatMap(c -> notifications.notifyUser(tenantId, ownerUserId, "SECRET",
                        ownerSeesBoth ? GofpNotificationTemplates.HANDOVER_CODES : GofpNotificationTemplates.HANDOVER_PICKUP_CODE,
                        params, c[0], c[1], CODES_READY))
                .onErrorResume(e -> {
                    log.warn("Handover codes not announced to {}: {}", ownerUserId, e.getMessage());
                    return Mono.empty();
                });
        return Mono.when(toOwner, toRecipient);
    }
}
