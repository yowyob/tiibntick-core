package com.yowyob.tiibntick.core.delivery.application.port.out;

import com.yowyob.tiibntick.core.delivery.domain.model.entity.DeliveryProofRecord;
import java.time.Instant;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** Persistence of the proofs of delivery kept by the Core (D-371). */
public interface DeliveryProofRepository {

    /** Writes the proof; a delivery already holding one keeps it (the first closure wins). Returns the stored row. */
    Mono<DeliveryProofRecord> saveOnce(DeliveryProofRecord record);

    Mono<DeliveryProofRecord> findByDeliveryId(UUID deliveryId);

    /** Freezes the proofs of the parcel for a dispute; returns the number of rows frozen. */
    Mono<Long> freezeByParcel(UUID parcelId, UUID disputeId, Instant at);

    /** Releases the proofs frozen for a dispute (its outcome is known); returns the number of rows released. */
    Mono<Long> unfreezeByDispute(UUID disputeId);

    /** Whether a frozen proof still points at this stored file. */
    Mono<Boolean> isFileHeld(UUID fileId);

    /** Deletes the proofs captured before the instant, never a frozen one; returns the number deleted. */
    Mono<Long> deleteCapturedBefore(Instant before);
}
