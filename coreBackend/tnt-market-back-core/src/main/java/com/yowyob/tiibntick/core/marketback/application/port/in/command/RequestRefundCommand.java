package com.yowyob.tiibntick.core.marketback.application.port.in.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The client asks for the refund of an order, before the delivery (D-372). */
public record RequestRefundCommand(@NotBlank @Size(max = 500) String reason) {}
