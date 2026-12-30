package com.yowyob.tiibntick.core.gofreelancer.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * The sender asks to send the parcel somewhere else (D-342): another address, or another relay point. The elected
 * courier accepts or refuses before {@code expiresAt}. The fee is computed once, when the request is made, and never
 * changes afterwards: what the sender saw is what is due if the courier accepts.
 *
 * @param kind      {@code ADDRESS} or {@code RELAY_TARGET}
 * @param phase     {@code BEFORE_PICKUP} (free) or {@code AFTER_PICKUP} (detour fee)
 * @param extraKm   kilometres the detour adds, {@code null} before the pickup
 * @param roadFactor state of the road (1 = free), {@code null} before the pickup
 * @param status    {@code PENDING}, {@code ACCEPTED}, {@code REFUSED}, {@code EXPIRED} or {@code CANCELLED}
 */
public record DestinationChangeRequest(UUID id, UUID deliveryNeedId, UUID deliveryId, UUID requestedBy,
                                       UUID courierUserId, Instant requestedAt, String kind, UUID newAddressId,
                                       UUID newRelayPointId, String placeLabel, String phase, BigDecimal extraKm,
                                       BigDecimal roadFactor, BigDecimal feeAmount, String feeCurrency,
                                       String breakdown, String status, Instant expiresAt, Instant decidedAt) {

    public static final String ADDRESS = "ADDRESS";
    public static final String RELAY_TARGET = "RELAY_TARGET";
    public static final String PENDING = "PENDING";
    public static final String ACCEPTED = "ACCEPTED";
    public static final String REFUSED = "REFUSED";
    public static final String EXPIRED = "EXPIRED";
    public static final String CANCELLED = "CANCELLED";

    public boolean pending() {
        return PENDING.equals(status);
    }
}
