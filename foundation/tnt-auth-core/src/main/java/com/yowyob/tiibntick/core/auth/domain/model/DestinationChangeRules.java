package com.yowyob.tiibntick.core.auth.domain.model;

import java.math.BigDecimal;

/**
 * How the fee of a change of place after the pickup is computed and answered (D-342): the price of the kilometres added
 * by the detour, multiplied by the state of the road, never below a minimum once there is a detour.
 *
 * @param referenceSpeedKmh the speed (km/h) at which a road is "free": the state of the road is the duration the routing
 *                          service gives divided by the duration at this speed (default 30)
 * @param maxRoadFactor     ceiling of that coefficient (default 2.0; it is never below 1)
 * @param minimumFee        fee when the detour adds kilometres, whatever their price (default 200, in the grid currency)
 * @param consentMinutes    how long the courier has to answer before the request lapses (default 30)
 */
public record DestinationChangeRules(int referenceSpeedKmh, BigDecimal maxRoadFactor, BigDecimal minimumFee,
                                     int consentMinutes) {

    public static final DestinationChangeRules DEFAULT =
            new DestinationChangeRules(30, new BigDecimal("2.0"), new BigDecimal("200"), 30);

    public static DestinationChangeRules defaults() {
        return DEFAULT;
    }
}
