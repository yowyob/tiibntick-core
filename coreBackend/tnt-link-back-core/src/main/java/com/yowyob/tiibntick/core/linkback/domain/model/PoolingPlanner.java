package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;

import java.util.Optional;

/**
 * Is a relay point a good place for a courier to hand a parcel to another one? Pure geometry (straight-line
 * distances), no I/O.
 *
 * <p>Courier A carries the parcel from {@code giver} to {@code parcelDestination}. Courier B is on a delivery of their
 * own from {@code taker} to {@code takerDestination}. With the hub H:
 * <ul>
 *   <li>A stops at H instead of going on: A saves {@code |A→dest| − |A→H|};</li>
 *   <li>B goes through H and the parcel's destination before their own: B's detour is
 *       {@code |B→H| + |H→dest| + |dest→B's end| − |B→B's end|};</li>
 *   <li>the transfer is worth it when B's detour is within the policy and the total distance really goes down.</li>
 * </ul>
 */
public final class PoolingPlanner {

    private PoolingPlanner() {
    }

    public record Plan(double giverToHubKm, double hubToDestinationKm, double giverSavedKm, double takerDetourKm,
                       double allowedDetourKm, double netSavedKm) {
    }

    /** Distance in kilometres between two points: straight line for the first selection, the road for the check. */
    @FunctionalInterface
    public interface Distance {
        double km(GeoPoint from, GeoPoint to);
    }

    public static final Distance STRAIGHT_LINE = GeoPoint::haversineDistanceTo;

    public static Optional<Plan> evaluate(PoolingPolicy policy, GeoPoint giver, GeoPoint parcelDestination,
                                          GeoPoint taker, GeoPoint takerDestination, GeoPoint hub) {
        return evaluate(policy, giver, parcelDestination, taker, takerDestination, hub, STRAIGHT_LINE);
    }

    /** The six distances the plan needs, so a caller can fetch them (by road) before evaluating. */
    public static java.util.List<GeoPoint[]> legs(GeoPoint giver, GeoPoint parcelDestination, GeoPoint taker,
                                                  GeoPoint takerDestination, GeoPoint hub) {
        return java.util.List.of(new GeoPoint[] {giver, parcelDestination}, new GeoPoint[] {giver, hub},
                new GeoPoint[] {hub, parcelDestination}, new GeoPoint[] {taker, takerDestination},
                new GeoPoint[] {taker, hub}, new GeoPoint[] {parcelDestination, takerDestination});
    }

    public static Optional<Plan> evaluate(PoolingPolicy policy, GeoPoint giver, GeoPoint parcelDestination,
                                          GeoPoint taker, GeoPoint takerDestination, GeoPoint hub, Distance distance) {
        double giverDirect = distance.km(giver, parcelDestination);
        double giverToHub = distance.km(giver, hub);
        double hubToDestination = distance.km(hub, parcelDestination);
        double giverSaved = giverDirect - giverToHub;
        if (giverSaved < policy.minGiverSavingKm()) {
            return Optional.empty();
        }
        double takerDirect = distance.km(taker, takerDestination);
        double takerVia = distance.km(taker, hub) + hubToDestination
                + distance.km(parcelDestination, takerDestination);
        double detour = Math.max(0, takerVia - takerDirect);
        double allowed = Math.min(policy.maxDetourKm(), takerDirect * policy.maxDetourPercent() / 100.0);
        if (detour > allowed) {
            return Optional.empty();
        }
        double net = giverSaved - detour;
        if (net <= 0) {
            return Optional.empty();
        }
        return Optional.of(new Plan(round(giverToHub), round(hubToDestination), round(giverSaved), round(detour),
                round(allowed), round(net)));
    }

    private static double round(double km) {
        return Math.round(km * 1000.0) / 1000.0;
    }
}
