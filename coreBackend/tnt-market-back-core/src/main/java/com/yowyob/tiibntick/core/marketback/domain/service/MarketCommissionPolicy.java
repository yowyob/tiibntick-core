package com.yowyob.tiibntick.core.marketback.domain.service;

import com.yowyob.tiibntick.core.marketback.domain.model.DiscountFunding;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * How the price paid for a Market order is shared between the platform and the provider (D-372, D-360), pure domain.
 *
 * <p>The commission is {@code rate} of the price <b>before</b> any discount ({@code listPrice}), rounded half-up to the
 * unit (XAF has no decimals). Who bears a discount decides the rest:
 * <ul>
 *   <li>none, or a provider's campaign: the platform keeps its whole commission and the provider receives what is
 *       left of the price paid — the discount is at the provider's expense;</li>
 *   <li>a platform campaign: the discount is taken from the platform's commission (it is never paid by the provider
 *       beyond that: the Kernel does not credit money out of nothing), so the platform receives
 *       {@code max(0, commission − discount)}.</li>
 * </ul>
 * Whatever the case the provider keeps at least one unit and the platform never receives more than the price minus
 * that unit, so an escrow never has an empty share.
 */
public final class MarketCommissionPolicy {

    private static final int RATE_SCALE = 12;

    /** @param platform the platform's share (units), @param provider the provider's share, @param escrowRate platform/price at {@value #RATE_SCALE} decimals, for the escrow split */
    public record Split(long platform, long provider, BigDecimal escrowRate) {
    }

    private MarketCommissionPolicy() {
    }

    public static Split split(long listPrice, long paid, BigDecimal rate, DiscountFunding fundedBy) {
        if (paid <= 0) {
            throw new IllegalArgumentException("An escrowed price must be positive: " + paid);
        }
        if (listPrice < paid) {
            throw new IllegalArgumentException("The price before discount (" + listPrice + ") is below the price paid (" + paid + ")");
        }
        if (rate == null || rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("A commission rate is between 0 and 1: " + rate);
        }
        long commission = BigDecimal.valueOf(listPrice).multiply(rate).setScale(0, RoundingMode.HALF_UP).longValueExact();
        long discount = listPrice - paid;
        long platform = fundedBy == DiscountFunding.PLATFORM ? Math.max(0, commission - discount) : commission;
        platform = Math.min(platform, paid - 1);
        long provider = paid - platform;
        BigDecimal escrowRate = BigDecimal.valueOf(platform).divide(BigDecimal.valueOf(paid), RATE_SCALE, RoundingMode.HALF_UP);
        return new Split(platform, provider, escrowRate);
    }
}
