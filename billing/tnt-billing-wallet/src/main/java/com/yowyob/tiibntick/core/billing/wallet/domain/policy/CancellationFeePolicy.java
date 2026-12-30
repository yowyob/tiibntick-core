package com.yowyob.tiibntick.core.billing.wallet.domain.policy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Fee of a cancellation by the sender after the pickup (D-373, pure domain): {@code percent % of the price}, rounded
 * half-up to the unit (XAF has no decimals), never more than what the courier is owed.
 */
public final class CancellationFeePolicy {

    private CancellationFeePolicy() {
    }

    public static BigDecimal fee(BigDecimal price, BigDecimal courierDue, BigDecimal percent) {
        Objects.requireNonNull(price, "price");
        if (price.signum() <= 0 || percent == null || percent.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal due = courierDue == null || courierDue.signum() < 0 ? BigDecimal.ZERO : courierDue;
        BigDecimal wanted = price.multiply(percent).divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP);
        return wanted.min(due.setScale(0, RoundingMode.DOWN));
    }
}
