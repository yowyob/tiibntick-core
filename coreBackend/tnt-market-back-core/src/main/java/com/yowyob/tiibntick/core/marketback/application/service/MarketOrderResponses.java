package com.yowyob.tiibntick.core.marketback.application.service;

import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketOrderResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.OrderMoneyView;
import com.yowyob.tiibntick.core.marketback.domain.model.DeliveryRequest;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketOrder;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderPricing;
import com.yowyob.tiibntick.core.marketback.domain.model.PaymentInfo;

/** Builds the response of a Market order, shared by the order and the money services. */
final class MarketOrderResponses {

    private MarketOrderResponses() {
    }

    static MarketOrderResponse of(MarketOrder o) {
        OrderPricing pricing = o.getPricing();
        PaymentInfo payment = o.getPaymentInfo();
        DeliveryRequest deliveryRequest = o.getDeliveryRequest();
        return new MarketOrderResponse(
                o.getId().value(), o.getTenantId(), o.getClientId(), o.getProviderId(),
                o.getListingId() != null ? o.getListingId().value() : null,
                o.getOfferId() != null ? o.getOfferId().value() : null,
                o.getQuoteRequestId() != null ? o.getQuoteRequestId().value() : null,
                o.getStatus(),
                deliveryRequest != null ? deliveryRequest.pickupAddress().city() : null,
                deliveryRequest != null ? deliveryRequest.deliveryAddress().city() : null,
                deliveryRequest != null ? deliveryRequest.parcelSpec().weightKg() : 0,
                pricing != null ? pricing.total().amount() : 0,
                pricing != null && pricing.discount() != null ? pricing.discount().amount() : 0,
                payment != null ? payment.paymentMethod() : null,
                payment != null ? payment.transactionRef() : null,
                o.getMissionId(), o.getInvoiceId(),
                o.getCreatedAt(), o.getUpdatedAt(), money(o));
    }

    static OrderMoneyView money(MarketOrder o) {
        return new OrderMoneyView(
                o.getPromoCode(), o.getDiscountFundedBy() == null ? null : o.getDiscountFundedBy().name(),
                o.getCommissionRate(), o.getCommissionAmount(), o.getProviderAmount(), o.isEscrowOpen(),
                o.getFundsReleasedAt(), o.getRefundedAt(), o.getRefundReason(), o.getRefundRequestedAt(),
                o.getRefundPreviousStatus(), o.getRefundDecision(), o.getRefundDecisionNote(), o.getDisputeId(),
                o.getReceptionConfirmedAt(), o.getReceptionPhotoRef());
    }
}
