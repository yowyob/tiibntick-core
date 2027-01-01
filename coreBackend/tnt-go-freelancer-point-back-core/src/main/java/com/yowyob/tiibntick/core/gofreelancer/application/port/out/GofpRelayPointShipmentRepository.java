package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointShipment;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Outbound port (D-415): the shipments taken at the counter of each relay point. */
public interface GofpRelayPointShipmentRepository {

    Mono<GofpRelayPointShipment> save(GofpRelayPointShipment shipment);

    /** The announcements taken at this relay point, most recent first. */
    Flux<GofpRelayPointShipment> findByRelayPointId(UUID relayPointId);

    /** D-422: among these announcements, those taken at a counter (of any relay point). */
    Flux<UUID> announcementIdsLinkedAmong(java.util.Collection<UUID> announcementIds);

    /** D-422: among these delivery needs, those taken at a counter (of any relay point). */
    Flux<UUID> needIdsLinkedAmong(java.util.Collection<UUID> needIds);

    /** Whether this announcement was taken at this relay point. */
    Mono<Boolean> existsAt(UUID relayPointId, UUID announcementId);
}
