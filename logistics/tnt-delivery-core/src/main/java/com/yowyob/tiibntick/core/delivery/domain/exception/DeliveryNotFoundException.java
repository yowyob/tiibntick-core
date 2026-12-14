package com.yowyob.tiibntick.core.delivery.domain.exception;

import java.util.UUID;

/**
 * Thrown when a delivery cannot be found by its identifier or tracking code.
 *
 * @author MANFOUO Braun
 */
public class DeliveryNotFoundException extends DeliveryDomainException {

    public DeliveryNotFoundException(UUID id) {
        super("Delivery not found for id: " + id);
    }

    public DeliveryNotFoundException(String trackingCode) {
        super("Delivery not found for tracking code: " + trackingCode);
    }

    private DeliveryNotFoundException(String message, boolean verbatim) {
        super(message);
    }

    /**
     * A courier (delivery person) that does not exist. A dedicated message: the same exception used to be built with
     * a courier description as a "tracking code", which produced "Delivery not found for tracking code: DeliveryPerson
     * not found: …".
     */
    public static DeliveryNotFoundException ofDeliveryPerson(String message) {
        return new DeliveryNotFoundException(message, true);
    }
}
