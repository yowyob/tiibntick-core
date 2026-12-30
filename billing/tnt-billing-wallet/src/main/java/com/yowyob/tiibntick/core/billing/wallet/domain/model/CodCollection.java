package com.yowyob.tiibntick.core.billing.wallet.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * The goods price a courier collects from the recipient on delivery for the sender (cash on delivery, D-373): declared
 * by the sender, collected by the courier at the delivery (a Kernel cash collection with one MERCHANT share, the
 * sender's wallet), remitted to the sender once the courier's cash is closed.
 */
public record CodCollection(UUID id, UUID tenantId, UUID deliveryId, UUID senderActorId, UUID courierActorId,
                            BigDecimal amount, String currency, Status status, UUID kernelCollectionId, UUID closureId,
                            Instant createdAt, Instant updatedAt) {

    /** DECLARED: announced by the sender; COLLECTED: the courier holds the cash; REMITTED: paid to the sender. */
    public enum Status {
        DECLARED, COLLECTED, REMITTED, CANCELLED;

        public boolean isFinal() {
            return this == REMITTED || this == CANCELLED;
        }
    }

    public CodCollection with(Status newStatus, UUID collectionId, Instant at) {
        return new CodCollection(id, tenantId, deliveryId, senderActorId, courierActorId, amount, currency, newStatus,
                collectionId != null ? collectionId : kernelCollectionId, closureId, createdAt, at);
    }

    public CodCollection withAmount(BigDecimal newAmount, UUID courier, Instant at) {
        return new CodCollection(id, tenantId, deliveryId, senderActorId, courier != null ? courier : courierActorId,
                newAmount, currency, status, kernelCollectionId, closureId, createdAt, at);
    }
}
