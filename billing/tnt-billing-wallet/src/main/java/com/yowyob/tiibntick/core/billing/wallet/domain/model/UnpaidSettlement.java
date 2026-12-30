package com.yowyob.tiibntick.core.billing.wallet.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** A settlement recorded UNPAID: what is due, to whom, since when, how many times it was raised (D-367, D-369). */
public record UnpaidSettlement(UUID id, UUID tenantId, String referenceType, UUID referenceId, UUID payerUserId,
                               UUID payeeUserId, BigDecimal amount, String currency, Instant createdAt,
                               int reminderCount, Instant lastRemindedAt) {
}
