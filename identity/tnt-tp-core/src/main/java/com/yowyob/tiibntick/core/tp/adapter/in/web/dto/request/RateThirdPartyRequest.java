package com.yowyob.tiibntick.core.tp.adapter.in.web.dto.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.*;

import java.util.UUID;

/**
 * HTTP request body for rating a third party.
 *
 * @author MANFOUO Braun
 */
public record RateThirdPartyRequest(
        @NotNull UUID raterActorId,
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String missionId,
        @Min(1) @Max(5) double score,
        @Size(max = TntInputLimits.LONG_TEXT) String comment
) {}
