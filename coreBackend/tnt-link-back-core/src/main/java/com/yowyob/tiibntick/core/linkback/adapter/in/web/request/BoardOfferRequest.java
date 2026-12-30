package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record BoardOfferRequest(@NotNull @DecimalMin("1") BigDecimal amount, @Size(max = 500) String note) {
}
