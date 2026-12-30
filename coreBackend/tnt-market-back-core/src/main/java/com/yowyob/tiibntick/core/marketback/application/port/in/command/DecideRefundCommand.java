package com.yowyob.tiibntick.core.marketback.application.port.in.command;

import jakarta.validation.constraints.Size;

/**
 * The provider's answer to a refund request (D-372): {@code accept} gives the price back; a refusal opens a dispute of
 * the common module, which the administrator rules on. {@code note} is shown to the client.
 */
public record DecideRefundCommand(boolean accept, @Size(max = 500) String note) {}
