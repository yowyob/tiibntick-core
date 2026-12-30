package com.yowyob.tiibntick.core.auth.domain.model;

import java.math.BigDecimal;

/**
 * Market rules chosen by the administrator of a tenant (D-372, D-383).
 *
 * @param commissionRate  the platform's share of the price of a Market order, held back when the client confirms the
 *                        reception (a fraction: 0.10 = 10 %, default 10 %); it is computed on the price before any
 *                        discount, so a provider's promotion never lowers it
 * @param quoteExpiryDays how long a quote request stays open before it expires by itself (default 7 days)
 */
public record MarketRules(BigDecimal commissionRate, int quoteExpiryDays) {

    public static final MarketRules DEFAULT = new MarketRules(new BigDecimal("0.1000"), 7);

    public static MarketRules defaults() {
        return DEFAULT;
    }
}
