package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Proximity alerts to senders and relay-point presence. */
public interface ManageProximityUseCase {

    /** A courier carrying a parcel was seen here: warns the sender once at 500 m and once at 150 m from the address. */
    Mono<Void> onCourierPosition(UUID tenantId, UUID deliveryId, GeoPoint position);

    /** The realtime geofence saw a courier enter or leave a relay point. */
    Mono<Void> onHubCrossing(UUID tenantId, UUID hubId, UUID actorId, boolean entered);

    /** Couriers at the relay point now. */
    reactor.core.publisher.Flux<com.yowyob.tiibntick.core.linkback.application.port.out.HubPresenceRepository.Presence> presentAt(UUID tenantId, UUID hubId);
}
