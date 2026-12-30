package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.model.RoadLink;
import reactor.core.publisher.Mono;

/** The routing service (Yowyob Location & Maps): the real road between two points. */
public interface IRoadRoutePort {

    /** Never an invented road: fails with {@code RoadRouteUnavailableException} when none could be drawn. */
    Mono<RoadLink> route(GeoPoint from, GeoPoint to, String mode);
}
