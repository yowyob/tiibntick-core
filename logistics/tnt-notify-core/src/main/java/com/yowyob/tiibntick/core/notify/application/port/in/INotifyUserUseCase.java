package com.yowyob.tiibntick.core.notify.application.port.in;

import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tells one person about something, over the right Kernel channels for how much it matters (see
 * {@link Kind}), instead of every caller choosing channels one by one. The six Kernel channels are used:
 * {@code IN_APP} (persistent inbox, read/unread), {@code WEBSOCKET} (live), {@code PUSH} (mobile),
 * {@code EMAIL}, {@code SMS} and {@code WHATSAPP}. The Kernel still applies the recipient's own channel
 * preferences, so a person who switched a channel off does not get it.
 */
public interface INotifyUserUseCase {

    /** How much the message matters; it decides the channels ({@code tnt.notify.channels.<KIND>} overrides). */
    enum Kind {
        /** Real time only, nothing worth keeping: a chat message, a live offer. Live channel, and a mobile push when the person is away. */
        LIVE,
        /** A status the person may read later: inbox and live. */
        INFO,
        /** Something to act on: inbox, live and mobile push (the push is skipped when the person is using the app). */
        IMPORTANT,
        /** Money, incident, delay: also e-mail, WhatsApp and, when WhatsApp does not go through, SMS. */
        CRITICAL,
        /**
         * A secret such as a handover code: every channel, WhatsApp and SMS both (a code must arrive). The mobile push carries a neutral text
         * ({@code pushTemplateKey}) that never contains the secret, so a locked screen shows nothing sensitive.
         */
        SECRET
    }

    /** Where the person can be reached beyond their account; either may be {@code null}. */
    record Contact(String email, String phone) {
        public static final Contact NONE = new Contact(null, null);
    }

    /**
     * @param application inbox application label (filter of the inbox), may be {@code null}
     * @param metadata    inbox metadata (type, link), may be {@code null}
     * @param pushTemplateKey text of the mobile push when it must differ from the other channels (a secret must
     *                    not appear on a lock screen), may be {@code null}
     */
    record UserNotification(String tenantId, String organizationId, UUID userId, String application,
                            String templateKey, Map<String, Object> params, Kind kind, Contact contact,
                            Map<String, String> metadata, String pushTemplateKey) {

        /** Without a dedicated push text: the push uses {@code templateKey}. */
        public UserNotification(String tenantId, String organizationId, UUID userId, String application,
                                String templateKey, Map<String, Object> params, Kind kind, Contact contact,
                                Map<String, String> metadata) {
            this(tenantId, organizationId, userId, application, templateKey, params, kind, contact, metadata, null);
        }
    }

    /**
     * A person with no account (the recipient of a parcel): only the channels that need an address are used —
     * e-mail, WhatsApp and SMS — according to the addresses given and to {@link Kind}.
     *
     * @param tenantId       tenant the message belongs to
     * @param organizationId organization scope, may be {@code null}
     */
    record AddressNotification(String tenantId, String organizationId, String templateKey,
                               Map<String, Object> params, Kind kind, Contact contact) {
    }

    /** Channels that accepted the message to an address; never fails the caller. */
    Mono<List<String>> notifyAddress(AddressNotification notification);

    /** Channels that accepted the message; a refused channel never fails the others nor the caller. */
    Mono<List<String>> notifyUser(UserNotification notification);
}
