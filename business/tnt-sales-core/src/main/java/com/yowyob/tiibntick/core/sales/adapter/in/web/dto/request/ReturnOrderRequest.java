package com.yowyob.tiibntick.core.sales.adapter.in.web.dto.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.sales.domain.model.ReturnReason;
import jakarta.validation.constraints.NotNull;

/** Request to return an order. Author: MANFOUO Braun */
public record ReturnOrderRequest(@NotNull ReturnReason reason, @Size(max = TntInputLimits.LONG_TEXT) String note) {}
