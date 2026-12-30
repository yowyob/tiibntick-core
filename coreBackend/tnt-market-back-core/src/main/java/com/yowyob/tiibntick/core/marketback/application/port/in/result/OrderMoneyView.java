package com.yowyob.tiibntick.core.marketback.application.port.in.result;

import com.yowyob.tiibntick.core.marketback.domain.model.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * The money, refund, reception and promo part of a Market order (D-372, D-383, D-360).
 *
 * @param escrowHeld        the Kernel holds the price (it is not yet paid out nor refunded)
 * @param refundDecision    {@code PROVIDER_ACCEPTED}, {@code PROVIDER_REFUSED}, {@code ADMIN_GRANTED}, {@code ADMIN_DENIED},
 *                          {@code DISPUTE_CLOSED}, {@code CANCELLED_BY_PROVIDER}; {@code null} while undecided
 * @param refundDisputeId   the dispute of the common dispute module the administrator rules on
 */
public record OrderMoneyView(
        String promoCode,
        String discountFundedBy,
        BigDecimal commissionRate,
        Long commissionAmountXaf,
        Long providerAmountXaf,
        boolean escrowHeld,
        LocalDateTime fundsReleasedAt,
        LocalDateTime refundedAt,
        String refundReason,
        LocalDateTime refundRequestedAt,
        OrderStatus refundPreviousStatus,
        String refundDecision,
        String refundDecisionNote,
        UUID refundDisputeId,
        LocalDateTime receptionConfirmedAt,
        String receptionPhotoRef
) {}
