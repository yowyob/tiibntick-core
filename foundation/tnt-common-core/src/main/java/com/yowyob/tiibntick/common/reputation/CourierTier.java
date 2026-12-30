package com.yowyob.tiibntick.common.reputation;

import java.time.Instant;
import java.time.ZoneOffset;

/**
 * The one definition of the courier experience badge (NEW / CONFIRMED / LOYAL) for all of TiiBnTick: the courier card
 * a sender sees in Go and the badges of a courier's node on the Link network both come from this rule, so a courier
 * never shows two different levels. Pure, no framework.
 */
public final class CourierTier {

    public static final String NEW = "NEW";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String LOYAL = "LOYAL";

    private CourierTier() {
    }

    /**
     * @param newBelow       below this many delivered parcels: {@link #NEW}
     * @param confirmedFrom  from this many: {@link #CONFIRMED}
     * @param loyalFrom      from this many <em>and</em> {@code loyalFromMonths} months of existence: {@link #LOYAL}
     */
    public record Thresholds(int newBelow, int confirmedFrom, int loyalFrom, int loyalFromMonths) {
        public static final Thresholds DEFAULTS = new Thresholds(5, 5, 50, 6);
    }

    /** The badge of a courier, or null when the thresholds leave a gap between NEW and CONFIRMED. */
    public static String badge(long delivered, Instant since, Thresholds t, Instant now) {
        if (delivered >= t.loyalFrom() && since != null
                && !since.atOffset(ZoneOffset.UTC).plusMonths(t.loyalFromMonths()).toInstant().isAfter(now)) {
            return LOYAL;
        }
        if (delivered >= t.confirmedFrom()) {
            return CONFIRMED;
        }
        if (delivered < t.newBelow()) {
            return NEW;
        }
        return null;
    }
}
