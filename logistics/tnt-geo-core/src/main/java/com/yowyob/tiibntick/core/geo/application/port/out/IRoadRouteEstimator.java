package com.yowyob.tiibntick.core.geo.application.port.out;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import reactor.core.publisher.Mono;

/**
 * Outbound port: the length and the duration of the real road between two points, as the routing service sees it
 * (Yowyob Location &amp; Maps, provided by the Link module, called with the signed-in user's token). Never an invented
 * road: the call fails when none can be drawn, so a price is never built on a guess (D-342).
 */
public interface IRoadRouteEstimator {

    /** Road length and travel time of one route. */
    record RouteEstimate(double distanceKm, long durationSeconds) {
    }

    /**
     * @param mode {@code PEDESTRIAN}, {@code BICYCLE}, {@code MOTORCYCLE} or {@code CAR}
     */
    Mono<RouteEstimate> estimate(GeoPoint from, GeoPoint to, String mode);
}
