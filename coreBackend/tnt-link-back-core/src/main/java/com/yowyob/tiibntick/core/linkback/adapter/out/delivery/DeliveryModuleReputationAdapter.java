package com.yowyob.tiibntick.core.linkback.adapter.out.delivery;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkReputationDeliveryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DeliveryModuleReputationAdapter implements ILinkReputationDeliveryPort {

    private final DeliveryQueryUseCase deliveries;

    @Override
    public Mono<DeliveryFacts> facts(UUID tenantId, UUID deliveryId) {
        return deliveries.findDeliveryById(tenantId, deliveryId).flatMap(d -> {
            GeoPoint destination = d.getDeliveryAddress() == null || d.getDeliveryAddress().coordinates() == null ? null
                    : GeoPoint.of(d.getDeliveryAddress().coordinates().latitude(), d.getDeliveryAddress().coordinates().longitude());
            Mono<UUID> courier = d.getDeliveryPersonId() == null ? Mono.empty()
                    // a courier whose actor is not known (no row, or a row without actor) is rated under his delivery-person
                    // id: the lookup answers with an error, not with an empty result, and an error here would send every
                    // event of the delivery to the dead-letter topic
                    : deliveries.resolveActorIdForDeliveryPerson(tenantId, d.getDeliveryPersonId())
                            .onErrorResume(DeliveryNotFoundException.class, e -> Mono.empty())
                            .defaultIfEmpty(d.getDeliveryPersonId());
            return courier.map(Optional2::of).defaultIfEmpty(Optional2.empty())
                    .map(c -> new DeliveryFacts(d.getId(), c.value, d.getSenderId(), destination,
                            d.getStatus() == DeliveryStatus.DELIVERED, holds(d)));
        });
    }

    private static boolean holds(Delivery d) {
        return d.getStatus() == DeliveryStatus.IN_TRANSIT || d.getStatus() == DeliveryStatus.OUT_FOR_DELIVERY
                || d.getStatus() == DeliveryStatus.PICKED_UP;
    }

    /** A nullable id that can travel through a Mono. */
    private record Optional2(UUID value) {
        static Optional2 of(UUID v) { return new Optional2(v); }
        static Optional2 empty() { return new Optional2(null); }
    }
}
