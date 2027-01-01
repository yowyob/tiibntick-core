package com.yowyob.tiibntick.core.delivery.application.port.out;

import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * D-418 — the journal of the states of a delivery: one entry each time the state changes, with what was true then. It
 * never fails the save it accompanies (a journal error is logged, the delivery is saved all the same).
 */
public interface DeliveryStatusJournal {

    /** One state taken by a delivery, and the context at that moment. */
    record Change(UUID id, UUID deliveryId, String fromStatus, String toStatus, Instant occurredAt,
                  UUID deliveryPersonId, Integer attemptCount, UUID relayHubId, String reason, boolean late,
                  Instant estimatedDeliveryTime, BigDecimal agreedAmount, String agreedCurrency) {}

    /** Writes an entry when {@code delivery}'s state differs from {@code previousStatus} (null: created now). */
    Mono<Void> afterSave(Delivery delivery, String previousStatus);

    /** The states of a delivery, oldest first. */
    Flux<Change> history(UUID deliveryId);
}
