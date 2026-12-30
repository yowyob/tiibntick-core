package com.yowyob.tiibntick.core.marketback.domain.model;

import com.yowyob.tiibntick.core.marketback.domain.event.MarketOrderCompletedEvent;
import com.yowyob.tiibntick.core.marketback.domain.event.MarketOrderCreatedEvent;
import com.yowyob.tiibntick.core.marketback.domain.event.MarketOrderPaidEvent;
import com.yowyob.tiibntick.core.marketback.domain.event.MarketOrderRefundedEvent;
import com.yowyob.tiibntick.core.marketback.domain.exception.MarketDomainException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Aggregate Root — MarketOrder.
 *
 * <p>A MarketOrder is created when a client confirms a service request (direct or
 * from a quote) on TiiBnTick Market. It holds full lifecycle from placement
 * through payment, dispatch, delivery and completion.</p>
 *
 * @author MANFOUO Braun
 */
public class MarketOrder {

    private final MarketOrderId id;
    private final String tenantId;
    private final UUID clientId;
    private final UUID providerId;
    private final MarketListingId listingId;
    private final ServiceOfferId offerId;
    private final QuoteRequestId quoteRequestId;
    private final DeliveryRequest deliveryRequest;

    private OrderStatus status;
    private OrderPricing pricing;
    private PaymentInfo paymentInfo;
    private UUID missionId;
    private UUID invoiceId;
    private String cancellationReason;
    private LocalDateTime cancelledAt;

    // D-360 promo, D-372 money, refund, D-383 reception
    private UUID campaignId;
    private String promoCode;
    private DiscountFunding discountFundedBy = DiscountFunding.NONE;
    private BigDecimal commissionRate;
    private Long commissionAmount;
    private Long providerAmount;
    private UUID escrowIntentId;
    private LocalDateTime escrowHeldAt;
    private LocalDateTime fundsReleasedAt;
    private LocalDateTime refundedAt;
    private String refundReason;
    private LocalDateTime refundRequestedAt;
    private OrderStatus refundPreviousStatus;
    private String refundDecision;
    private String refundDecisionNote;
    private UUID disputeId;
    private LocalDateTime receptionConfirmedAt;
    private String receptionPhotoRef;

    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private final List<Object> domainEvents = new ArrayList<>();

    // -------------------------------------------------------
    // Factory — direct order from offer
    // -------------------------------------------------------

    public static MarketOrder create(
            String tenantId,
            UUID clientId,
            UUID providerId,
            MarketListingId listingId,
            ServiceOfferId offerId,
            DeliveryRequest deliveryRequest,
            OrderPricing pricing) {
        return new MarketOrder(tenantId, clientId, providerId, listingId,
                offerId, null, deliveryRequest, pricing);
    }

    /** Factory — order created from an accepted quote. */
    public static MarketOrder fromQuote(
            QuoteRequest quote,
            QuoteResponse selectedResponse,
            String tenantId) {
        OrderPricing pricing = OrderPricing.fromEstimate(selectedResponse.getProposedPrice());
        return new MarketOrder(tenantId, quote.getClientId(), quote.getProviderId(),
                quote.getListingId(), null, quote.getId(), quote.getDeliveryRequest(), pricing);
    }

    private MarketOrder(
            String tenantId, UUID clientId, UUID providerId,
            MarketListingId listingId, ServiceOfferId offerId,
            QuoteRequestId quoteRequestId, DeliveryRequest deliveryRequest,
            OrderPricing pricing) {
        this.id = MarketOrderId.generate();
        this.tenantId = tenantId;
        this.clientId = clientId;
        this.providerId = providerId;
        this.listingId = listingId;
        this.offerId = offerId;
        this.quoteRequestId = quoteRequestId;
        this.deliveryRequest = deliveryRequest;
        this.pricing = pricing;
        this.status = OrderStatus.DRAFT;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
        domainEvents.add(new MarketOrderCreatedEvent(id, clientId, providerId, tenantId,
                pricing.total(), createdAt));
    }

    MarketOrder() {
        this.id = null; this.tenantId = null; this.clientId = null;
        this.providerId = null; this.listingId = null; this.offerId = null;
        this.quoteRequestId = null; this.deliveryRequest = null; this.createdAt = null;
    }

    /** Reconstitutes a MarketOrder from persistence. */
    public static MarketOrder reconstitute(
            MarketOrderId id, String tenantId, UUID clientId, UUID providerId,
            MarketListingId listingId, ServiceOfferId offerId, QuoteRequestId quoteRequestId,
            OrderStatus status, DeliveryRequest deliveryRequest, OrderPricing pricing,
            PaymentInfo paymentInfo, String deliveryMissionId, UUID invoiceId,
            String cancellationReason, LocalDateTime cancelledAt,
            LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime completedAt) {
        // Use a full-state private constructor
        return new MarketOrder(id, tenantId, clientId, providerId, listingId, offerId,
                quoteRequestId, status, deliveryRequest, pricing, paymentInfo,
                deliveryMissionId != null ? UUID.fromString(deliveryMissionId) : null,
                invoiceId, cancellationReason, cancelledAt, createdAt, updatedAt);
    }

    private MarketOrder(
            MarketOrderId id, String tenantId, UUID clientId, UUID providerId,
            MarketListingId listingId, ServiceOfferId offerId, QuoteRequestId quoteRequestId,
            OrderStatus status, DeliveryRequest deliveryRequest, OrderPricing pricing,
            PaymentInfo paymentInfo, UUID missionId, UUID invoiceId,
            String cancellationReason, LocalDateTime cancelledAt,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.clientId = clientId;
        this.providerId = providerId;
        this.listingId = listingId;
        this.offerId = offerId;
        this.quoteRequestId = quoteRequestId;
        this.status = status;
        this.deliveryRequest = deliveryRequest;
        this.pricing = pricing;
        this.paymentInfo = paymentInfo;
        this.missionId = missionId;
        this.invoiceId = invoiceId;
        this.cancellationReason = cancellationReason;
        this.cancelledAt = cancelledAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // -------------------------------------------------------
    // Business operations
    // -------------------------------------------------------

    public void confirm() {
        if (status != OrderStatus.DRAFT) {
            throw new MarketDomainException("Order can only be confirmed from DRAFT status.");
        }
        this.status = OrderStatus.CONFIRMED;
        this.updatedAt = LocalDateTime.now();
    }

    public void markAsPaid(PaymentInfo info) {
        if (status != OrderStatus.CONFIRMED) {
            throw new MarketDomainException("Order must be CONFIRMED before payment.");
        }
        // audit 2026-12-25 (LMA-004): the amount the client declares must cover the price computed by the server
        Money total = pricing != null ? pricing.total() : null;
        if (total != null) {
            Money paid = info != null ? info.paidAmount() : null;
            if (paid == null || !total.currency().equalsIgnoreCase(paid.currency())) {
                throw new MarketDomainException("The payment must be in the currency of the order (" + total.currency() + ").");
            }
            if (paid.amount() < total.amount()) {
                throw new MarketDomainException("The amount paid (" + paid.amount() + ") is lower than the order total ("
                        + total.amount() + ").");
            }
        }
        this.paymentInfo = info;
        this.status = OrderStatus.PAID;
        this.updatedAt = LocalDateTime.now();
        domainEvents.add(new MarketOrderPaidEvent(
                id, info.transactionRef(), info.paymentMethod(), info.paidAmount(), updatedAt));
    }

    public void dispatch(UUID missionId) {
        if (status != OrderStatus.PAID) {
            throw new MarketDomainException("Order must be PAID before dispatching.");
        }
        this.missionId = missionId;
        this.status = OrderStatus.DISPATCHED;
        this.updatedAt = LocalDateTime.now();
    }

    public void markInTransit() {
        if (status != OrderStatus.DISPATCHED) {
            throw new MarketDomainException("Order must be DISPATCHED to go IN_TRANSIT.");
        }
        this.status = OrderStatus.IN_TRANSIT;
        this.updatedAt = LocalDateTime.now();
    }

    public void markDelivered() {
        if (status != OrderStatus.IN_TRANSIT) {
            throw new MarketDomainException("Order must be IN_TRANSIT to be DELIVERED.");
        }
        this.status = OrderStatus.DELIVERED;
        this.updatedAt = LocalDateTime.now();
    }

    public void complete() {
        if (status != OrderStatus.DELIVERED) {
            throw new MarketDomainException("Order must be DELIVERED to be COMPLETED.");
        }
        this.status = OrderStatus.COMPLETED;
        this.updatedAt = LocalDateTime.now();
        domainEvents.add(new MarketOrderCompletedEvent(id, providerId, clientId, updatedAt));
    }

    /**
     * The client confirms he received the parcel (D-383), with an optional photo: the order is completed and the
     * price may be paid out to the provider.
     */
    public void confirmReception(String photoRef) {
        if (status != OrderStatus.DELIVERED) {
            throw new MarketDomainException("The reception can only be confirmed once the order is DELIVERED.");
        }
        complete();
        this.receptionConfirmedAt = this.updatedAt;
        this.receptionPhotoRef = photoRef == null || photoRef.isBlank() ? null : photoRef.strip();
    }

    public void cancel(String reason) {
        if (status == OrderStatus.IN_TRANSIT || status == OrderStatus.DELIVERED
                || status == OrderStatus.COMPLETED || status == OrderStatus.CANCELLED
                || status == OrderStatus.REFUND_REQUESTED || status == OrderStatus.REFUNDED) {
            throw new MarketDomainException("Cannot cancel order in status: " + status);
        }
        this.status = OrderStatus.CANCELLED;
        this.cancellationReason = reason;
        this.cancelledAt = LocalDateTime.now();
        this.updatedAt = this.cancelledAt;
    }

    /**
     * The client asks for his money back before the delivery (D-372): from PAID, DISPATCHED or IN_TRANSIT. The status
     * the order was in is kept, the order goes back to it if the refund is denied.
     */
    public void requestRefund(String reason) {
        if (status != OrderStatus.PAID && status != OrderStatus.DISPATCHED && status != OrderStatus.IN_TRANSIT) {
            throw new MarketDomainException("A refund can only be requested after the payment and before the delivery"
                    + " (order is " + status + ").");
        }
        if (reason == null || reason.isBlank()) {
            throw new MarketDomainException("A reason is required to request a refund.");
        }
        this.refundPreviousStatus = status;
        this.refundReason = reason.strip();
        this.refundRequestedAt = LocalDateTime.now();
        this.refundDecision = null;
        this.refundDecisionNote = null;
        this.status = OrderStatus.REFUND_REQUESTED;
        this.updatedAt = this.refundRequestedAt;
    }

    /** The provider refuses; a dispute of the common module is opened and decides (administrator). */
    public void refuseRefund(String note, UUID disputeId) {
        requireRefundPending();
        if (refundDecision != null) {
            throw new MarketDomainException("This refund request was already decided: " + refundDecision);
        }
        this.refundDecision = "PROVIDER_REFUSED";
        this.refundDecisionNote = note;
        this.disputeId = disputeId;
        this.updatedAt = LocalDateTime.now();
    }

    /** The price went back to the client: by the provider's acceptance, the administrator's ruling or a provider's cancellation. */
    public void markRefunded(String decision, String note) {
        if (status != OrderStatus.REFUND_REQUESTED && status != OrderStatus.CANCELLED) {
            throw new MarketDomainException("Only a refund request or a cancelled order can be refunded (order is "
                    + status + ").");
        }
        if (status == OrderStatus.REFUND_REQUESTED) {
            this.refundDecision = decision;
            this.refundDecisionNote = note;
            this.status = OrderStatus.REFUNDED;
        }
        this.refundedAt = LocalDateTime.now();
        this.updatedAt = this.refundedAt;
        domainEvents.add(new MarketOrderRefundedEvent(id, clientId, providerId, escrowAmount(), decision, updatedAt));
    }

    /** The administrator denies the refund: the order returns to the status it was in. */
    public void denyRefund(String decision, String note) {
        requireRefundPending();
        this.status = refundPreviousStatus == null ? OrderStatus.PAID : refundPreviousStatus;
        this.refundDecision = decision;
        this.refundDecisionNote = note;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * A delivery event arrived while a refund is being decided: the order will return to this later status if the
     * refund is denied (never to an earlier one).
     */
    public void deliveryProgressedDuringRefund(OrderStatus reached) {
        if (status == OrderStatus.REFUND_REQUESTED && reached != null
                && (refundPreviousStatus == null || reached.ordinal() > refundPreviousStatus.ordinal())
                && reached.ordinal() <= OrderStatus.DELIVERED.ordinal()) {
            this.refundPreviousStatus = reached;
            this.updatedAt = LocalDateTime.now();
        }
    }

    private void requireRefundPending() {
        if (status != OrderStatus.REFUND_REQUESTED) {
            throw new MarketDomainException("No refund is pending on this order (status " + status + ").");
        }
    }

    private long escrowAmount() {
        return pricing != null && pricing.total() != null ? pricing.total().amount() : 0;
    }

    /**
     * Applies a promo campaign (D-360): the discount is capped so that at least one unit is left to pay (an escrow is
     * never zero) and recorded in the pricing; the price before discount stays the base of the platform commission.
     */
    public void applyCampaignDiscount(UUID campaignId, String promoCode, DiscountFunding fundedBy, Money discount) {
        if (status != OrderStatus.DRAFT) {
            throw new MarketDomainException("A promo code applies only to an order that is not confirmed yet.");
        }
        Money total = pricing.total();
        long capped = Math.max(0, Math.min(discount.amount(), total.amount() - 1));
        Money discounted = Money.of(total.amount() - capped, total.currency());
        this.pricing = new OrderPricing(
                pricing.baseAmount(), pricing.distanceFee(), pricing.weightFee(),
                pricing.insuranceFee(), pricing.expressFee(),
                Money.of(capped, total.currency()), discounted, pricing.currency(), pricing.breakdown());
        this.campaignId = campaignId;
        this.promoCode = promoCode;
        this.discountFundedBy = fundedBy;
        this.updatedAt = LocalDateTime.now();
    }

    /** The price before any discount: what the platform commission is computed on (D-360). */
    public Money listPrice() {
        Money total = pricing.total();
        long discount = pricing.discount() == null ? 0 : pricing.discount().amount();
        return Money.of(total.amount() + discount, total.currency());
    }

    /**
     * The Kernel sent the client the code that holds the price (D-372): the split the escrow was prepared with is kept,
     * so that a later change of the commission rate does not move an escrow in flight.
     */
    public void escrowIntentPrepared(UUID intentId, BigDecimal rate, long commission, long provider) {
        if (status != OrderStatus.CONFIRMED) {
            throw new MarketDomainException("The price is secured once the order is CONFIRMED (order is " + status + ").");
        }
        this.escrowIntentId = intentId;
        this.commissionRate = rate;
        this.commissionAmount = commission;
        this.providerAmount = provider;
        this.updatedAt = LocalDateTime.now();
    }

    /** The Kernel holds the price (D-372): the order is paid. */
    public void markEscrowHeld(PaymentInfo info) {
        if (escrowIntentId == null) {
            throw new MarketDomainException("No escrow was prepared for this order.");
        }
        markAsPaid(info);
        this.escrowHeldAt = this.updatedAt;
    }

    /** The provider was paid (the reception was confirmed). */
    public void markFundsReleased() {
        this.fundsReleasedAt = LocalDateTime.now();
        this.updatedAt = this.fundsReleasedAt;
    }

    /** A cancelled order whose price was returned to the client. */
    public boolean isEscrowOpen() {
        return escrowHeldAt != null && fundsReleasedAt == null && refundedAt == null;
    }

    /** Applies the stored money, refund, reception and promo state (see {@link OrderExtras}). */
    public MarketOrder withExtras(OrderExtras x) {
        this.campaignId = x.campaignId();
        this.promoCode = x.promoCode();
        this.discountFundedBy = x.fundedBy() == null ? DiscountFunding.NONE : x.fundedBy();
        this.commissionRate = x.commissionRate();
        this.commissionAmount = x.commissionAmount();
        this.providerAmount = x.providerAmount();
        this.escrowIntentId = x.escrowIntentId();
        this.escrowHeldAt = x.escrowHeldAt();
        this.fundsReleasedAt = x.fundsReleasedAt();
        this.refundedAt = x.refundedAt();
        this.refundReason = x.refundReason();
        this.refundRequestedAt = x.refundRequestedAt();
        this.refundPreviousStatus = x.refundPreviousStatus();
        this.refundDecision = x.refundDecision();
        this.refundDecisionNote = x.refundDecisionNote();
        this.disputeId = x.disputeId();
        this.receptionConfirmedAt = x.receptionConfirmedAt();
        this.receptionPhotoRef = x.receptionPhotoRef();
        return this;
    }

    public OrderExtras extras() {
        return new OrderExtras(campaignId, promoCode, discountFundedBy, commissionRate, commissionAmount,
                providerAmount, escrowIntentId, escrowHeldAt, fundsReleasedAt, refundedAt, refundReason,
                refundRequestedAt, refundPreviousStatus, refundDecision, refundDecisionNote, disputeId,
                receptionConfirmedAt, receptionPhotoRef);
    }

    public void applyDiscount(DiscountRule discount) {
        Money discountedTotal = discount.apply(pricing.total());
        Money discountAmount = pricing.total().subtract(discountedTotal);
        this.pricing = new OrderPricing(
                pricing.baseAmount(), pricing.distanceFee(), pricing.weightFee(),
                pricing.insuranceFee(), pricing.expressFee(),
                discountAmount, discountedTotal, pricing.currency(), pricing.breakdown());
        this.updatedAt = LocalDateTime.now();
    }

    public void setInvoiceId(UUID invoiceId) {
        this.invoiceId = invoiceId;
        this.updatedAt = LocalDateTime.now();
    }

    public List<Object> pullDomainEvents() {
        List<Object> evts = List.copyOf(domainEvents);
        domainEvents.clear();
        return evts;
    }

    // Getters
    public MarketOrderId getId() { return id; }
    public String getTenantId() { return tenantId; }
    public UUID getClientId() { return clientId; }
    public UUID getProviderId() { return providerId; }
    public MarketListingId getListingId() { return listingId; }
    public ServiceOfferId getOfferId() { return offerId; }
    public QuoteRequestId getQuoteRequestId() { return quoteRequestId; }
    public DeliveryRequest getDeliveryRequest() { return deliveryRequest; }
    public OrderStatus getStatus() { return status; }
    public OrderPricing getPricing() { return pricing; }
    public PaymentInfo getPaymentInfo() { return paymentInfo; }
    public UUID getMissionId() { return missionId; }
    public UUID getInvoiceId() { return invoiceId; }
    public String getCancellationReason() { return cancellationReason; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public UUID getCampaignId() { return campaignId; }
    public String getPromoCode() { return promoCode; }
    public DiscountFunding getDiscountFundedBy() { return discountFundedBy; }
    public BigDecimal getCommissionRate() { return commissionRate; }
    public Long getCommissionAmount() { return commissionAmount; }
    public Long getProviderAmount() { return providerAmount; }
    public UUID getEscrowIntentId() { return escrowIntentId; }
    public LocalDateTime getEscrowHeldAt() { return escrowHeldAt; }
    public LocalDateTime getFundsReleasedAt() { return fundsReleasedAt; }
    public LocalDateTime getRefundedAt() { return refundedAt; }
    public String getRefundReason() { return refundReason; }
    public LocalDateTime getRefundRequestedAt() { return refundRequestedAt; }
    public OrderStatus getRefundPreviousStatus() { return refundPreviousStatus; }
    public String getRefundDecision() { return refundDecision; }
    public String getRefundDecisionNote() { return refundDecisionNote; }
    public UUID getDisputeId() { return disputeId; }
    public LocalDateTime getReceptionConfirmedAt() { return receptionConfirmedAt; }
    public String getReceptionPhotoRef() { return receptionPhotoRef; }
}
