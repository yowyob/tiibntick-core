package com.yowyob.tiibntick.core.marketback.application.port.in.result;

import java.util.UUID;

/**
 * The price of an order is about to be held by the Kernel (D-372): the Kernel sent the client a code; the client sends
 * it back with {@code challengeToken} to hold the price. {@code codePreview} is only filled in test environments.
 */
public record EscrowChallengeResponse(
        UUID orderId,
        UUID intentId,
        long amountXaf,
        String currency,
        long platformShareXaf,
        long providerShareXaf,
        String challengeToken,
        Long expiresInSeconds,
        String codePreview
) {}
