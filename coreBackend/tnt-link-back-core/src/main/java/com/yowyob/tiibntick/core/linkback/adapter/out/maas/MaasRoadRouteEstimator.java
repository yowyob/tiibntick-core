package com.yowyob.tiibntick.core.linkback.adapter.out.maas;

import com.yowyob.tiibntick.core.geo.application.port.out.IRoadRouteEstimator;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.IRoadRoutePort;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Road length and duration for the other products (Go, POINT…), from the same MAAS route as the Link road (D-342). */
@Component
public class MaasRoadRouteEstimator implements IRoadRouteEstimator {

    private final IRoadRoutePort roads;

    public MaasRoadRouteEstimator(IRoadRoutePort roads) {
        this.roads = roads;
    }

    @Override
    public Mono<RouteEstimate> estimate(GeoPoint from, GeoPoint to, String mode) {
        return roads.route(from, to, mode)
                .map(link -> new RouteEstimate(link.distanceMeters() / 1000.0, link.durationSeconds()));
    }
}
