package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateDaoZoneRequest(
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String name,
        @Size(max = TntInputLimits.LONG_TEXT) String description,
        @NotNull Double centerLatitude,
        @NotNull Double centerLongitude,
        @NotNull @DecimalMin("0.01") Double radiusKm
) {
}
