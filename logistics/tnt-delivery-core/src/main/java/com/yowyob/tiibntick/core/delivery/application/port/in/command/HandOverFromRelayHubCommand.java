package com.yowyob.tiibntick.core.delivery.application.port.in.command;

import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.GeoCoordinates;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Row D6 with a change of courier: the parcel waits at a relay hub and another courier takes it from there. The hub's
 * position is where the leaving courier's leg ends and the new one's begins (it prices the two legs at the prorata of
 * the distance, QO-11 / D-153).
 */
public record HandOverFromRelayHubCommand(
        @NotNull UUID tenantId,
        @NotNull UUID deliveryId,
        @NotNull UUID relayHubId,
        @NotNull UUID newDeliveryPersonId,
        @NotNull GeoCoordinates hubPoint
) {}
