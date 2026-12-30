package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound port for push notification operations.
 */
public interface PushNotificationPort {

    Mono<Void> sendPushNotification(UUID userId, String title, String message);

    /**
     * Same, stored under the given tenant — the one the recipient reads their feed from. The
     * three-argument form falls back to the configured default tenant, which is not the tenant of
     * the user's token, so its notifications are invisible in the feed.
     */
    default Mono<Void> sendPushNotification(UUID tenantId, UUID userId, String title, String message) {
        return sendPushNotification(userId, title, message);
    }

    /**
     * A message written once per language in the catalog and rendered with {@code params} in the language of
     * the recipient's account (never a literal built by the caller). Nothing is sent when the key is unknown to
     * the catalog beyond the generic fallback the notification module applies.
     */
    Mono<Void> sendLocalized(UUID tenantId, UUID userId, String templateKey, java.util.Map<String, Object> params);

    /**
     * Same message but on screen only (in-app notification), never as a push: for content that must not appear
     * on a locked phone, such as the handover codes. Defaults to {@link #sendLocalized} for adapters without
     * a distinction.
     */
    default Mono<Void> sendInApp(UUID tenantId, UUID userId, String templateKey, java.util.Map<String, Object> params) {
        return sendLocalized(tenantId, userId, templateKey, params);
    }

    /**
     * One message over the right mix of the six Kernel channels for how much it matters
     * ({@code INFO, IMPORTANT, CRITICAL, SECRET}), reaching the person's e-mail and phone when {@code email} /
     * {@code phone} are given. {@code pushTemplateKey} replaces the text of the mobile push (a secret must not
     * show on a lock screen). Defaults to {@link #sendLocalized}.
     */
    default Mono<Void> notifyUser(UUID tenantId, UUID userId, String kind, String templateKey,
                                  java.util.Map<String, Object> params, String email, String phone,
                                  String pushTemplateKey) {
        return sendLocalized(tenantId, userId, templateKey, params);
    }

    /**
     * Same as the eight-argument form, with the inbox metadata of the message (type, event key, link, render
     * parameters) so that the in-app list can file and open it. Defaults to the form without metadata.
     */
    default Mono<Void> notifyUser(UUID tenantId, UUID userId, String kind, String templateKey,
                                  java.util.Map<String, Object> params, String email, String phone,
                                  String pushTemplateKey, java.util.Map<String, String> metadata) {
        return notifyUser(tenantId, userId, kind, templateKey, params, email, phone, pushTemplateKey);
    }

    /**
     * A person with no account (the recipient of a parcel), reached on the channels that need only an address:
     * e-mail, WhatsApp and SMS (WhatsApp first, SMS as its fallback for critical messages). Defaults to nothing.
     */
    default Mono<Void> notifyAddress(UUID tenantId, String kind, String templateKey,
                                     java.util.Map<String, Object> params, String email, String phone) {
        return Mono.empty();
    }

    /** Same, written in {@code language} ({@code fr}/{@code en}); {@code null} = the platform default. */
    default Mono<Void> notifyAddress(UUID tenantId, String kind, String templateKey,
                                     java.util.Map<String, Object> params, String email, String phone, String language) {
        return notifyAddress(tenantId, kind, templateKey, params, email, phone);
    }

    default Mono<Void> sendLocalized(UUID userId, String templateKey, java.util.Map<String, Object> params) {
        return sendLocalized(null, userId, templateKey, params);
    }
}
