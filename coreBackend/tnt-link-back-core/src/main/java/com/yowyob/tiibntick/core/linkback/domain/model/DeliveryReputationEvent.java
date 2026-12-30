package com.yowyob.tiibntick.core.linkback.domain.model;

import java.time.Instant;
import java.util.UUID;

/** One delivered parcel as the reputation saw it. {@code zoneId} is the DAO zone of the delivery address, if any. */
public record DeliveryReputationEvent(UUID deliveryId, UUID tenantId, UUID nodeId, UUID zoneId, boolean verified,
                                      Double distanceMeters, int points, Instant occurredAt) {
}
