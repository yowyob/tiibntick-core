package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.Set;

public final class DaoRuleRequests {

    private DaoRuleRequests() {
    }

    public record SetEnforcement(@Size(max = TntInputLimits.MEDIUM_TEXT) @NotBlank String enforcement) {
    }

    /** A job to check against the rules of the zones around a point; every part but the point is optional. */
    public record Check(@NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
                        @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,
                        @Size(max = TntInputLimits.SHORT_TEXT) String vehicleType, Double weightKg, Instant at, Set<String> certifications) {
    }
}
