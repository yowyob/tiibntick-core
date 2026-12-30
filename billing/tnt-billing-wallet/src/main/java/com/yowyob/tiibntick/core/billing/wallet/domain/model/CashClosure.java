package com.yowyob.tiibntick.core.billing.wallet.domain.model;

import com.yowyob.tiibntick.core.billing.wallet.domain.policy.CashVariancePolicy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * The closing of the cash of a courier (D-361): what he should hand over (the amounts to remit of the cash collections
 * and the cash-on-delivery amounts he collected and not yet closed) against what he handed over.
 * {@code variance = expected − remitted}; {@code debtId} is set when the gap is a shortage beyond the threshold.
 */
public record CashClosure(UUID id, UUID tenantId, UUID courierActorId, UUID closedBy, BigDecimal expected,
                          BigDecimal remitted, BigDecimal variance, String currency, CashVariancePolicy.Kind kind,
                          Status status, int linesCount, UUID debtId, String note, Instant createdAt) {

    /** NOTED: nothing to follow; CASE_OPENED: a money case was opened (and a debt for a shortage). */
    public enum Status { NOTED, CASE_OPENED }

    public CashClosure withDebt(UUID debt) {
        return new CashClosure(id, tenantId, courierActorId, closedBy, expected, remitted, variance, currency, kind,
                status, linesCount, debt, note, createdAt);
    }
}
