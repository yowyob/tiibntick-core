package com.yowyob.tiibntick.core.billing.wallet.domain.policy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Share of the agency in the price of a delivery done by one of its couriers (D-367, pure domain): {@code percent %} of
 * the price, rounded half-up to the unit, never more than what is left once the platform levy is taken.
 */
public final class AgencySharePolicy {

    private AgencySharePolicy() {
    }

    public static BigDecimal share(BigDecimal price, BigDecimal platformLevy, BigDecimal percent) {
        Objects.requireNonNull(price, "price");
        if (price.signum() <= 0 || percent == null || percent.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal wanted = price.multiply(percent).divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP);
        BigDecimal left = price.subtract(platformLevy == null ? BigDecimal.ZERO : platformLevy);
        return wanted.min(left.max(BigDecimal.ZERO).setScale(0, RoundingMode.DOWN));
    }
}
