package com.yowyob.tiibntick.core.billing.wallet.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * The part of the price of a delivery that goes to the agency of its courier (D-367): a MERCHANT share of the escrow or
 * of the cash collection, to the agency's Kernel wallet. PENDING until the delivery is settled.
 */
public record AgencyShare(UUID deliveryId, UUID tenantId, UUID agencyId, UUID walletId, BigDecimal amount,
                          String currency, Status status) {

    public enum Status { PENDING, PAID, REFUNDED }

    public static final String SETTLEMENT_TYPE = "AGENCY_SHARE";
}
