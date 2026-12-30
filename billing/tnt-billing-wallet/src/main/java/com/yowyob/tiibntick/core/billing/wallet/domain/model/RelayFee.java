package com.yowyob.tiibntick.core.billing.wallet.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * What a parcel kept at a relay point costs at its retrieval (D-367): the deposit fee already agreed, the custody fee
 * beyond the grace period and the late penalty beyond the storage granted, from the relay's own tariff.
 */
public record RelayFee(UUID depositId, UUID tenantId, UUID deliveryId, UUID relayPointId, UUID ownerActorId,
                       UUID payerActorId, int daysKept, int billableDays, BigDecimal baseFee, BigDecimal custodyFee,
                       int lateDays, BigDecimal penalty, BigDecimal total, String currency, String paymentMethod,
                       Instant createdAt) {
}
