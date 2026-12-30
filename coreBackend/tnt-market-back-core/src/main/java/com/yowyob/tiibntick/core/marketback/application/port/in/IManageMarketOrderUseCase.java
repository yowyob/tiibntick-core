package com.yowyob.tiibntick.core.marketback.application.port.in;

import com.yowyob.tiibntick.core.marketback.application.port.in.command.*;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.*;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderStatus;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.util.UUID;

/**
 * Inbound port — MarketOrder lifecycle use cases.
 * @author MANFOUO Braun
 */
public interface IManageMarketOrderUseCase {

    Mono<MarketOrderResponse> placeOrder(PlaceMarketOrderCommand command);
    Mono<MarketOrderResponse> placeOrderFromQuote(PlaceOrderFromQuoteCommand command);
    Mono<MarketOrderResponse> confirmOrder(UUID orderId, String tenantId);
    Mono<MarketOrderResponse> processPayment(UUID orderId, ProcessPaymentCommand command, String tenantId);
    Mono<MarketOrderResponse> dispatchOrder(UUID orderId, String deliveryMissionId, String tenantId);
    Mono<MarketOrderResponse> markInTransit(UUID orderId, String tenantId);
    Mono<MarketOrderResponse> markDelivered(UUID orderId, String tenantId);
    Mono<MarketOrderResponse> completeOrder(UUID orderId, String tenantId);
    Mono<MarketOrderResponse> cancelOrder(UUID orderId, String reason, String tenantId);

    /** D-383: the client confirms the reception (optional photo); the price held for the order is paid out. */
    Mono<MarketOrderResponse> confirmReception(UUID orderId, com.yowyob.tiibntick.core.marketback.application.port.in.command.ConfirmReceptionCommand command, String tenantId);

    /** D-372: a delivery event arrived while a refund is pending; the order will resume from this status if denied. */
    Mono<Void> deliveryProgressedDuringRefund(UUID orderId, com.yowyob.tiibntick.core.marketback.domain.model.OrderStatus reached, String tenantId);
    Mono<MarketOrderResponse> getOrder(UUID orderId, String tenantId);

    /** Lot L8: the orders dispatched with this core delivery. */
    Flux<MarketOrderResponse> getOrdersByDelivery(UUID deliveryId, String tenantId);
    Flux<MarketOrderResponse> getOrdersByClient(UUID clientId, String tenantId);
    Flux<MarketOrderResponse> getOrdersByProvider(UUID providerId, String tenantId);
    Flux<MarketOrderResponse> getOrdersByStatus(OrderStatus status, String tenantId);
}
