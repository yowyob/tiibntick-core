package com.yowyob.tiibntick.core.gofreelancer.adapter.out.delivery;

import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryRecipientPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import java.util.UUID;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Whether a person is the recipient of a delivery, from the delivery need that created it: the recipient the sender
 * chose among the accounts (D-314). Lets the Core show the proof of delivery to its recipient (D-371).
 */
@Component
public class GofpDeliveryRecipientAdapter implements DeliveryRecipientPort {

    private final DeliveryRepository deliveries;
    private final IDeliveryNeedRepository needs;

    public GofpDeliveryRecipientAdapter(DeliveryRepository deliveries, IDeliveryNeedRepository needs) {
        this.deliveries = deliveries;
        this.needs = needs;
    }

    @Override
    public Mono<Boolean> isRecipient(UUID tenantId, UUID deliveryId, UUID userId) {
        return isRecipient(deliveryId, userId);
    }

    /** Same question without a tenant: the Go side reads its own tables. */
    public Mono<Boolean> isRecipient(UUID deliveryId, UUID userId) {
        if (deliveryId == null || userId == null) {
            return Mono.just(false);
        }
        return deliveries.findById(deliveryId)
                .flatMap(d -> d.getDeliveryNeedId() == null ? Mono.just(false)
                        : needs.findById(d.getDeliveryNeedId())
                                .map(n -> userId.equals(n.getRecipientUserId()))
                                .defaultIfEmpty(false))
                .defaultIfEmpty(false);
    }
}
