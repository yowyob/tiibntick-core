package com.yowyob.tiibntick.core.billing.wallet.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One settlement of a monthly statement (D-369). */
public record StatementLine(UUID settlementId, String referenceType, UUID referenceId, BigDecimal amount,
                            BigDecimal commission, String currency, String method, String status, Instant at) {
}
