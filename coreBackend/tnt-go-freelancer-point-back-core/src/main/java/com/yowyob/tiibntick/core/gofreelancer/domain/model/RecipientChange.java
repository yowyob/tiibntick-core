package com.yowyob.tiibntick.core.gofreelancer.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * One immutable line of the recipient-change journal (D-315 Q7): who changed what, when, in which phase, what it cost.
 * Snapshots carry masked contacts only.
 *
 * @param phase          {@code BEFORE_PICKUP} (free) or {@code AFTER_PICKUP} (a fee is added to the delivery price)
 * @param kind           {@code CONTACT} (contacts, account or mode)
 * @param feeStatus      {@code NONE} or {@code DUE} (settled by an administrator's decision, not by the Kernel escrow)
 * @param courierConsent {@code NOT_NEEDED} for a change of person or contacts
 */
public record RecipientChange(UUID id, UUID deliveryNeedId, UUID deliveryId, UUID changedBy, Instant changedAt,
                              String phase, String kind, String beforeSnapshot, String afterSnapshot,
                              BigDecimal feeAmount, String feeCurrency, String feeStatus, String courierConsent,
                              String note) {

    public static final String BEFORE_PICKUP = "BEFORE_PICKUP";
    public static final String AFTER_PICKUP = "AFTER_PICKUP";
}
