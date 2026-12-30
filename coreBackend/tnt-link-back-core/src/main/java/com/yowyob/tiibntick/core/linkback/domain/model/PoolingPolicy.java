package com.yowyob.tiibntick.core.linkback.domain.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

/**
 * The cautious thresholds of parcel pooling (D-241): a detour of at most 2 km or 15 % of the courier's own route
 * (the smaller of the two), a suggestion valid for 30 minutes, nothing sensitive or of high value. A zone can change
 * the three numbers with a rule voted by its members.
 */
public record PoolingPolicy(double maxDetourKm, double maxDetourPercent, Duration validity, double minGiverSavingKm,
                            BigDecimal highValueAmount) {

    public static PoolingPolicy defaults(BigDecimal highValueAmount) {
        return new PoolingPolicy(2.0, 15.0, Duration.ofMinutes(30), 1.0, highValueAmount);
    }

    /** The policy with the numbers a zone voted for; the strictest wins when several zones overlap (done by the caller). */
    public PoolingPolicy with(Map<DaoRuleType, Double> parameters) {
        return new PoolingPolicy(
                parameters.getOrDefault(DaoRuleType.POOLING_MAX_DETOUR_KM, maxDetourKm),
                parameters.getOrDefault(DaoRuleType.POOLING_MAX_DETOUR_PERCENT, maxDetourPercent),
                parameters.containsKey(DaoRuleType.POOLING_VALIDITY_MINUTES)
                        ? Duration.ofMinutes(Math.round(parameters.get(DaoRuleType.POOLING_VALIDITY_MINUTES))) : validity,
                minGiverSavingKm, highValueAmount);
    }

    public boolean isHighValue(BigDecimal amount) {
        return amount != null && highValueAmount != null && amount.compareTo(highValueAmount) >= 0;
    }
}
