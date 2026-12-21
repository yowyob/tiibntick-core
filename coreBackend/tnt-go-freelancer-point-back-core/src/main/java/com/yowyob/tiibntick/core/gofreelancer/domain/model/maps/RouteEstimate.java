package com.yowyob.tiibntick.core.gofreelancer.domain.model.maps;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * The best route between waypoints. {@code geometry} is a GeoJSON {@code LineString} ([longitude, latitude] pairs),
 * the shape the frontends' map component already draws.
 */
public record RouteEstimate(double distanceMeters, long durationSeconds, JsonNode geometry) {
    public double distanceKm() {
        return distanceMeters / 1000.0;
    }

    public double durationMinutes() {
        return durationSeconds / 60.0;
    }
}
