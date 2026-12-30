package com.yowyob.tiibntick.core.delivery.application.port.in.command;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * Command to mark a delivery as successfully completed.
 *
 * <p>{@code photoHash}/{@code gpsLat}/{@code gpsLng} are optional: when all three are
 * present, the completion triggers a blockchain anchoring call via
 * {@code DeliveryProofAnchorPort}. When absent, the delivery still completes normally —
 * no proof is anchored (better than anchoring fabricated data).
 *
 * <p>D-371: whatever the product that closes the delivery, the photo / signature references and fingerprints, the
 * position of the courier at the hand-over and the author are also kept by the Core ({@code tnt_delivery_proofs}).
 * {@code source} says who closed it ({@code CORE} by default, {@code GO} for the Go / Freelancer / Point relais
 * backend); {@code photoFileId} / {@code signatureFileId} are the ids of the files in the media storage.
 *
 * @author MANFOUO Braun
 */
public record CompleteDeliveryCommand(
        @NotNull UUID tenantId,
        @NotNull UUID deliveryId,
        @NotNull UUID deliveryPersonId,
        String proofPhotoUrl,
        String photoHash,
        String signatureHash,
        Double gpsLat,
        Double gpsLng,
        java.util.UUID photoFileId,
        String signatureUrl,
        java.util.UUID signatureFileId,
        String source
) {

    /** Without the references of the files and the source of the closure (calls made before D-371). */
    public CompleteDeliveryCommand(UUID tenantId, UUID deliveryId, UUID deliveryPersonId, String proofPhotoUrl,
                                   String photoHash, String signatureHash, Double gpsLat, Double gpsLng) {
        this(tenantId, deliveryId, deliveryPersonId, proofPhotoUrl, photoHash, signatureHash, gpsLat, gpsLng,
                null, null, null, null);
    }

    /** Whether the command carries a photo or a signature (a position alone is not proof of the hand-over). */
    public boolean hasEvidence() {
        return notBlank(proofPhotoUrl) || photoFileId != null || notBlank(photoHash)
                || notBlank(signatureUrl) || signatureFileId != null || notBlank(signatureHash);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
