package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertSeverity;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertType;
import jakarta.validation.constraints.NotNull;

public record ReportNetworkAlertRequest(
        @NotNull AlertType type,
        @Size(max = TntInputLimits.LONG_TEXT) String description,
        @NotNull Double latitude,
        @NotNull Double longitude,
        AlertSeverity severity
) {
}
