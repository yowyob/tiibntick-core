package com.yowyob.tiibntick.core.billing.wallet.application.port.in.command;

import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementMethod;
import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementStatus;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * @param commissionRate platform commission as a fraction (0.05 = 5 %); 0 for none
 * @param commissionAmount the platform's share when it is already known exactly (a rounded share of an escrow): it is
 *                         recorded as is instead of being recomputed from a rounded rate (audit 2026-12-25, BIL-005);
 *                         {@code null} to compute it from the rate
 */
public record RecordSettlementCommand(
        UUID tenantId,
        String referenceType,
        UUID referenceId,
        UUID payerUserId,
        UUID payeeUserId,
        BigDecimal amount,
        String currency,
        SettlementMethod method,
        SettlementStatus status,
        String kernelReference,
        BigDecimal commissionRate,
        BigDecimal commissionAmount) {

    /** Without an exact share: the commission is computed from the rate. */
    public RecordSettlementCommand(UUID tenantId, String referenceType, UUID referenceId, UUID payerUserId,
                                   UUID payeeUserId, BigDecimal amount, String currency, SettlementMethod method,
                                   SettlementStatus status, String kernelReference, BigDecimal commissionRate) {
        this(tenantId, referenceType, referenceId, payerUserId, payeeUserId, amount, currency, method, status,
                kernelReference, commissionRate, null);
    }
}
