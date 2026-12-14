package com.yowyob.tiibntick.core.billing.wallet.application.port.out;

import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Outbound port: tells the people of a delivery that its escrow changed state. Owned by the wallet module,
 * implemented by a higher layer (which knows how to reach people); optional — without an implementation the
 * escrow works the same and nobody is notified. The implementation never fails the caller.
 */
public interface IEscrowNotificationPort {

    /** What happened to the escrow of a delivery. */
    enum Event {
        /** The payer's money is secured: the courier can deliver. */
        HELD,
        /** The courier is paid. */
        RELEASED,
        /** The payer got the money back. */
        REFUNDED,
        /** The money is frozen by an incident or a dispute. */
        FROZEN
    }

    Mono<Void> notify(Event event, UUID tenantId, UUID deliveryId, UUID payerUserId, UUID courierUserId,
                      BigDecimal amount, String currency);
}
