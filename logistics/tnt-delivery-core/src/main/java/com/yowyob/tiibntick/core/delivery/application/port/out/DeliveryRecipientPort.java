package com.yowyob.tiibntick.core.delivery.application.port.out;

import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Whether a person is the recipient of a delivery. The Core delivery only holds the recipient's name and phone; the
 * product layer that knows the recipient's account (Go) implements this port. Absent, nobody is a recipient here.
 */
public interface DeliveryRecipientPort {
    Mono<Boolean> isRecipient(UUID tenantId, UUID deliveryId, UUID userId);
}
