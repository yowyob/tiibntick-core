package com.yowyob.tiibntick.core.sales.adapter.in.web.dto.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;

/** Request to cancel an order. Author: MANFOUO Braun */
public record CancelOrderRequest(@Size(max = TntInputLimits.LONG_TEXT) String reason) {}
