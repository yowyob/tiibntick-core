package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Makes the realtime geofence watch a relay point, so its entries and exits reach Link. Idempotent. */
public interface IHubGeofencePort {

    Mono<Void> ensureZone(UUID tenantId, UUID hubId, String name, GeoPoint center);
}
