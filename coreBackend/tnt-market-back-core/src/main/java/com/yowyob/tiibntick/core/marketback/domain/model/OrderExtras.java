package com.yowyob.tiibntick.core.marketback.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * The money, refund, reception and promo state of a {@link MarketOrder} (D-372, D-383, D-360), as it is stored: one flat
 * record so that persistence reads and writes it in one piece.
 *
 * @param campaignId           the promo campaign applied, {@code null} when none
 * @param fundedBy             who bears the discount
 * @param commissionRate       the platform commission rate held in the escrow split ({@code null} before the escrow)
 * @param commissionAmount     the platform's share of the escrow
 * @param providerAmount       the provider's share of the escrow
 * @param escrowIntentId       the payment intent prepared for the escrow of this order
 * @param escrowHeldAt         when the Kernel held the price
 * @param fundsReleasedAt      when the provider was paid (reception confirmed)
 * @param refundedAt           when the price went back to the client
 * @param refundPreviousStatus the status the order returns to when its refund is denied
 * @param refundDecision       {@code PROVIDER_ACCEPTED}, {@code PROVIDER_REFUSED}, {@code ADMIN_GRANTED}, {@code ADMIN_DENIED}
 * @param disputeId            the dispute of the common dispute module opened when the provider refuses
 */
public record OrderExtras(
        UUID campaignId, String promoCode, DiscountFunding fundedBy,
        BigDecimal commissionRate, Long commissionAmount, Long providerAmount,
        UUID escrowIntentId, LocalDateTime escrowHeldAt, LocalDateTime fundsReleasedAt, LocalDateTime refundedAt,
        String refundReason, LocalDateTime refundRequestedAt, OrderStatus refundPreviousStatus,
        String refundDecision, String refundDecisionNote, UUID disputeId,
        LocalDateTime receptionConfirmedAt, String receptionPhotoRef) {

    public static final OrderExtras NONE = new OrderExtras(null, null, DiscountFunding.NONE, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null, null);
}
