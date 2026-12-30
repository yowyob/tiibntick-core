package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

/** What pooling needs from the delivery module, and the one thing it asks of it (the hand-over). */
public interface IPoolingDeliveryPort {

    /**
     * A delivery whose courier carries the parcel now.
     *
     * @param courierId   the courier's actor id (the key of their node on the network)
     * @param destination where the parcel is going
     * @param sensitive   fragile, perishable, cold chain or identity check: never pooled
     * @param amount      the agreed price, the only measure of value the Core has for a parcel
     */
    record ActiveDelivery(UUID deliveryId, UUID courierId, GeoPoint destination, boolean sensitive, BigDecimal amount) { }

    /** Where a parcel is: the relay hub it waits at (null when it is not waiting at one). */
    record RelayState(UUID deliveryId, UUID relayHubId) { }

    Flux<ActiveDelivery> activeDeliveries(UUID tenantId);

    Mono<RelayState> relayState(UUID tenantId, UUID deliveryId);

    /** The parcel waiting at the hub leaves it in the hands of another courier (delivery module, row D6). */
    Mono<Void> handOver(UUID tenantId, UUID deliveryId, UUID hubId, GeoPoint hubPoint, UUID newCourierActorId);
}
