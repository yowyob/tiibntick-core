package com.yowyob.tiibntick.core.billing.invoice.application.port.in.command;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Command to mark an invoice as paid after receiving a payment confirmation.
 *
 * @author MANFOUO Braun
 */
public record MarkInvoicePaidCommand(
        UUID tenantId,
        UUID invoiceId,
        String paymentRef,
        /** What was paid, when the caller knows it: it must be the net amount of the invoice (BIL-021). */
        BigDecimal amountPaid
) {
    public MarkInvoicePaidCommand(UUID tenantId, UUID invoiceId, String paymentRef) {
        this(tenantId, invoiceId, paymentRef, null);
    }
}
