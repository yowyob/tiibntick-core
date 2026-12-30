package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record ProposeDaoProposalRequest(
        @Size(max = TntInputLimits.MEDIUM_TEXT) @NotBlank String title,
        @Size(max = TntInputLimits.LONG_TEXT) String description,
        @NotNull Instant votingDeadline,
        /** Optional rule put to the vote: ALLOWED_VEHICLE_TYPES, MAX_WEIGHT_KG, ALLOWED_HOURS or REQUIRED_CERTIFICATION. */
        @Size(max = TntInputLimits.SHORT_TEXT) String ruleType,
        @Size(max = TntInputLimits.MEDIUM_TEXT) String ruleValue
) {
}
