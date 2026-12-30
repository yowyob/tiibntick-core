package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** What reputation and proximity alerts need to know about a delivery, read from the delivery module. */
public interface ILinkReputationDeliveryPort {

    /**
     * @param courierId   the courier's actor id (the key of their node), null when nobody carries the parcel
     * @param senderId    who to warn when the courier is near
     * @param destination where the parcel goes, null when the address has no coordinates
     * @param delivered   the delivery is complete
     */
    record DeliveryFacts(UUID deliveryId, UUID courierId, UUID senderId, GeoPoint destination, boolean delivered,
                         boolean courierHoldsParcel) { }

    Mono<DeliveryFacts> facts(UUID tenantId, UUID deliveryId);
}
