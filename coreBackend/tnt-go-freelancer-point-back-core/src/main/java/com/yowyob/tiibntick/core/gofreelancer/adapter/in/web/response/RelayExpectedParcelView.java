package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response;

import java.time.Instant;
import java.util.UUID;

/**
 * A parcel a relay point should receive: a delivery need that targets it and has not been deposited
 * there yet. Seen by the relay point owner only.
 * {@code recipientMode} and {@code recipientContact} tell the counter how the recipient is reached (D-314, §8): the
 * contact itself is never part of the view.
 */
public record RelayExpectedParcelView(
        UUID deliveryNeedId,
        UUID deliveryId,
        String title,
        String status,
        String recipientFirstName,
        String recipientLastName,
        Instant createdAt,
        String recipientMode,
        String recipientContact) {

    /** The recipient has a TiiBnTick account. */
    public static final String CONTACT_ACCOUNT = "ACCOUNT";
    /** An e-mail address or a phone number was given (never shown). */
    public static final String CONTACT_GIVEN = "CONTACT";
    /** Nobody can be reached by the platform: the counter must not expect a message to reach the recipient. */
    public static final String CONTACT_NONE = "NONE";
}
