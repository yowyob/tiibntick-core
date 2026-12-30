package com.yowyob.tiibntick.core.delivery.domain.exception;

import java.util.UUID;

/**
 * The administrator asks for a proof of delivery (photo or signature) to close a delivery and none was given (D-371).
 * Mapped to HTTP 422 with the code {@code PROOF_REQUIRED}.
 */
public class ProofRequiredException extends DeliveryDomainException {

    public static final String CODE = "PROOF_REQUIRED";

    public ProofRequiredException(UUID deliveryId) {
        super("A photo or a signature is required to close delivery " + deliveryId);
    }
}
