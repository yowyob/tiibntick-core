package com.yowyob.tiibntick.core.linkback.adapter.out.delivery;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryLifecycleUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.HandOverFromRelayHubCommand;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.GeoCoordinates;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.IPoolingDeliveryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** The delivery module seen by pooling: nothing is copied, everything is read and written through its own use cases. */
@Component
@RequiredArgsConstructor
public class DeliveryModulePoolingAdapter implements IPoolingDeliveryPort {

    private final DeliveryQueryUseCase deliveries;
    private final DeliveryLifecycleUseCase lifecycle;

    @Override
    public Flux<ActiveDelivery> activeDeliveries(UUID tenantId) {
        // A courier id may be the delivery person's own id or the actor id: ask once per courier for the actor id.
        Map<UUID, Mono<UUID>> actors = new ConcurrentHashMap<>();
        return Flux.concat(deliveries.findDeliveriesByStatus(tenantId, DeliveryStatus.PICKED_UP),
                        deliveries.findDeliveriesByStatus(tenantId, DeliveryStatus.IN_TRANSIT))
                .filter(d -> d.getDeliveryPersonId() != null && d.getDeliveryAddress() != null
                        && d.getDeliveryAddress().coordinates() != null)
                .concatMap(d -> actors.computeIfAbsent(d.getDeliveryPersonId(),
                                id -> deliveries.resolveActorIdForDeliveryPerson(tenantId, id).defaultIfEmpty(id).cache())
                        .map(actor -> toActive(d, actor)));
    }

    private static ActiveDelivery toActive(Delivery d, UUID courierActorId) {
        GeoCoordinates c = d.getDeliveryAddress().coordinates();
        var spec = d.getParcel() == null ? null : d.getParcel().getSpecification();
        boolean sensitive = spec == null || spec.fragile() || spec.perishable() || d.isRequiresRefrigeration()
                || d.isRequiresIDCheck();
        return new ActiveDelivery(d.getId(), courierActorId, GeoPoint.of(c.latitude(), c.longitude()), sensitive,
                d.getAgreedAmount());
    }

    @Override
    public Mono<RelayState> relayState(UUID tenantId, UUID deliveryId) {
        return deliveries.findDeliveryById(tenantId, deliveryId)
                .map(d -> new RelayState(d.getId(), d.getStatus() == DeliveryStatus.AT_RELAY_HUB ? d.getRelayHubId() : null));
    }

    @Override
    public Mono<Void> handOver(UUID tenantId, UUID deliveryId, UUID hubId, GeoPoint hubPoint, UUID newCourierActorId) {
        return lifecycle.handOverFromRelayHub(new HandOverFromRelayHubCommand(tenantId, deliveryId, hubId,
                newCourierActorId, new GeoCoordinates(hubPoint.latitude(), hubPoint.longitude()))).then();
    }
}
