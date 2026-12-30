package com.yowyob.tiibntick.core.linkback.domain.model;

/**
 * What makes a delivery count for a courier's reputation: the courier must have been where the parcel was handed over
 * (within {@code validationRadiusMeters} of the delivery address, with a recent position). A delivery confirmed from
 * somewhere else still counts as delivered for the delivery, but earns no reputation.
 */
public record ReputationPolicy(double validationRadiusMeters, long maxPositionAgeSeconds, double trustPerDelivery,
                               int pointsPerDelivery) {

    public static ReputationPolicy defaults() {
        return new ReputationPolicy(500.0, 1800, 0.2, 10);
    }

    public boolean isVerified(Double distanceMeters) {
        return distanceMeters != null && distanceMeters <= validationRadiusMeters;
    }

    /** Distance in metres between two points (haversine). */
    public static double distanceMeters(com.yowyob.tiibntick.core.geo.domain.model.GeoPoint a,
                                        com.yowyob.tiibntick.core.geo.domain.model.GeoPoint b) {
        return a.haversineDistanceTo(b) * 1000.0;
    }
}
