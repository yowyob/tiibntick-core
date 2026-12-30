package com.yowyob.tiibntick.core.marketback.application.port.in.command;

import jakarta.validation.constraints.NotBlank;

/** The client's confirmation of the Kernel code that holds the price of his order (D-372). */
public record HoldEscrowCommand(@NotBlank String challengeToken, @NotBlank String code) {}
