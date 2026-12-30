package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record BidOnBoardEntryRequest(
        @NotNull Instant estimatedArrivalTime,
        @Size(max = TntInputLimits.LONG_TEXT) String note
) {
}
