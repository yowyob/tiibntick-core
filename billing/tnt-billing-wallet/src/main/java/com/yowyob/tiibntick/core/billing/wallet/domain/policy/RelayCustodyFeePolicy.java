package com.yowyob.tiibntick.core.billing.wallet.domain.policy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

/**
 * Custody fee and late penalty of a parcel kept at a relay point (D-367, pure domain), computed at the retrieval:
 * <ul>
 *   <li>days kept = whole days started between the deposit and the retrieval (at least 1);</li>
 *   <li>custody fee = days beyond the grace period × the relay's price per day;</li>
 *   <li>penalty = days started beyond the end of the storage granted × the relay's penalty per day.</li>
 * </ul>
 * Amounts are rounded half-up to the unit (XAF has no decimals).
 */
public final class RelayCustodyFeePolicy {

    public record Outcome(int daysKept, int billableDays, BigDecimal custodyFee, int lateDays, BigDecimal penalty) {
        public BigDecimal total() {
            return custodyFee.add(penalty);
        }
    }

    private RelayCustodyFeePolicy() {
    }

    /**
     * @param storageExpiresAt end of the storage granted, {@code null} when none: then there is no penalty
     */
    public static Outcome compute(Instant depositedAt, Instant retrievedAt, Instant storageExpiresAt,
                                  BigDecimal pricePerDay, int graceDays, BigDecimal penaltyPerDay) {
        int kept = depositedAt == null ? 1 : Math.max(1, wholeDaysStarted(depositedAt, retrievedAt));
        int billable = Math.max(0, kept - Math.max(0, graceDays));
        BigDecimal custody = positive(pricePerDay).multiply(BigDecimal.valueOf(billable))
                .setScale(0, RoundingMode.HALF_UP);
        int late = storageExpiresAt == null ? 0 : wholeDaysStarted(storageExpiresAt, retrievedAt);
        BigDecimal penalty = positive(penaltyPerDay).multiply(BigDecimal.valueOf(late))
                .setScale(0, RoundingMode.HALF_UP);
        return new Outcome(kept, billable, custody, late, penalty);
    }

    /** Days started between two instants: 0 when {@code to} is not after {@code from}, else {@code ceil(hours / 24)}. */
    static int wholeDaysStarted(Instant from, Instant to) {
        if (from == null || to == null || !to.isAfter(from)) {
            return 0;
        }
        long seconds = Duration.between(from, to).getSeconds();
        return (int) ((seconds + 86_399) / 86_400);
    }

    private static BigDecimal positive(BigDecimal v) {
        return v == null || v.signum() < 0 ? BigDecimal.ZERO : v;
    }
}
