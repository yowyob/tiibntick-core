package com.yowyob.tiibntick.core.delivery.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * HTTP request body for a delivery person's response to an announcement.
 *
 * @author MANFOUO Braun
 */
public record RespondToAnnouncementRequest(
        @NotNull UUID deliveryPersonId,
        @NotNull Instant estimatedArrivalTime,
        @Size(max = TntInputLimits.LONG_TEXT) String note,
        @DecimalMin("1") BigDecimal proposedPrice,
        @Size(max = TntInputLimits.SHORT_TEXT) String proposedCurrency
) {
    public RespondToAnnouncementRequest(
            UUID deliveryPersonId,
            Instant estimatedArrivalTime,
            String note) {
        this(deliveryPersonId, estimatedArrivalTime, note, null, null);
    }
}
