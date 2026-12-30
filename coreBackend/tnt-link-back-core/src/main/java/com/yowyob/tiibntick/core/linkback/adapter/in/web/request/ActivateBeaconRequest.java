package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ActivateBeaconRequest(
        @Size(max = TntInputLimits.LONG_TEXT) String message,
        @NotNull @Positive Double radiusKm,
        @NotNull @Positive Integer durationMinutes
) {
}
