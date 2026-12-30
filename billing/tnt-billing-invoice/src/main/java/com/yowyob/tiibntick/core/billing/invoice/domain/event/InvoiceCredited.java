package com.yowyob.tiibntick.core.billing.invoice.domain.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Domain event: a paid invoice has been credited by a credit note (audit 2026-12-25, BIL-007, D-358).
 *
 * @author MANFOUO Braun
 */
public record InvoiceCredited(
        UUID invoiceId,
        String creditNoteNumber,
        BigDecimal amount,
        String currency,
        String reason,
        Instant occurredAt,
        UUID tenantId
) {
}
