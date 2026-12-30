package com.yowyob.tiibntick.core.auth.domain.model;

import java.math.BigDecimal;

/**
 * Operating rules of deliveries chosen by the platform administrator (wave 4: D-368, D-371, D-374).
 *
 * @param proofRequired        a delivery cannot be closed without a photo or a signature (D-371; default off)
 * @param matchingMaxNotified  at most this many couriers are notified of an offer, the best ranked first (D-374;
 *                             default 10)
 * @param compensationCap      ceiling of an indemnity, whatever the declared value (D-368; default 50 000)
 * @param identityThreshold    a declared value above this asks the sender for a verified identity (D-368; default
 *                             100 000)
 * @param currency             currency the two amounts are expressed in (default XAF; the declared value of a parcel
 *                             is read in the same currency)
 */
public record DeliveryOpsRules(boolean proofRequired, int matchingMaxNotified, BigDecimal compensationCap,
                               BigDecimal identityThreshold, String currency) {

    public static final int DEFAULT_MATCHING_MAX_NOTIFIED = 10;
    public static final int MAX_MATCHING_MAX_NOTIFIED = 200;
    public static final BigDecimal DEFAULT_COMPENSATION_CAP = new BigDecimal("50000");
    public static final BigDecimal DEFAULT_IDENTITY_THRESHOLD = new BigDecimal("100000");
    public static final String DEFAULT_CURRENCY = "XAF";

    public static DeliveryOpsRules defaults() {
        return new DeliveryOpsRules(false, DEFAULT_MATCHING_MAX_NOTIFIED, DEFAULT_COMPENSATION_CAP,
                DEFAULT_IDENTITY_THRESHOLD, DEFAULT_CURRENCY);
    }

    /** Whether a declared value is above the threshold that asks for a verified identity. */
    public boolean needsIdentity(BigDecimal declaredValue) {
        return declaredValue != null && identityThreshold != null && declaredValue.compareTo(identityThreshold) > 0;
    }

    /** The indemnity ceiling for a parcel: the smaller of its declared value (when given) and the platform cap. */
    public BigDecimal indemnityCeiling(BigDecimal declaredValue) {
        if (declaredValue == null || declaredValue.signum() <= 0) {
            return compensationCap;
        }
        return declaredValue.min(compensationCap);
    }
}
