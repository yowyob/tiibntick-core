package com.yowyob.tiibntick.core.delivery.application.port.in.command;

import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.DeliveryAddress;

import java.util.UUID;

/** The sender changed where the parcel goes, the courier agreed (D-342). */
public record RedirectDeliveryCommand(UUID tenantId, UUID deliveryId, DeliveryAddress newDeliveryAddress) {
}
