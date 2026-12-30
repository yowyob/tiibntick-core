package com.yowyob.tiibntick.core.delivery.domain.model.entity;

import java.time.Instant;
import java.util.UUID;

/**
 * The proof of a delivery kept by the Core (D-371): what the courier showed at the hand-over, where, who and when.
 * One per delivery, written when the delivery is closed, whichever product closes it. {@code frozen} is true while a
 * dispute about the parcel is open: a frozen proof is neither replaced nor purged.
 *
 * @param source who closed the delivery: {@code CORE} (direct call of the Core API, also Agency), {@code GO}
 *               (Go / Freelancer / Point relais backend)
 */
public record DeliveryProofRecord(
        UUID id,
        UUID tenantId,
        UUID deliveryId,
        UUID parcelId,
        String photoUrl,
        UUID photoFileId,
        String photoHash,
        String signatureUrl,
        UUID signatureFileId,
        String signatureHash,
        Double gpsLat,
        Double gpsLng,
        UUID authorId,
        String source,
        Instant capturedAt,
        boolean frozen,
        Instant frozenAt,
        UUID frozenDisputeId) {

    /** Whether the proof holds a photo or a signature (a position alone is not evidence of the hand-over). */
    public boolean hasEvidence() {
        return notBlank(photoUrl) || photoFileId != null || notBlank(photoHash)
                || notBlank(signatureUrl) || signatureFileId != null || notBlank(signatureHash);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
