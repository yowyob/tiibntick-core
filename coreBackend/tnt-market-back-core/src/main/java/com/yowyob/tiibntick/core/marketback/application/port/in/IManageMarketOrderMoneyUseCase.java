package com.yowyob.tiibntick.core.marketback.application.port.in;

import com.yowyob.tiibntick.core.marketback.application.port.in.command.DecideRefundCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.HoldEscrowCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.RequestRefundCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.EscrowChallengeResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketOrderResponse;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Inbound port — the money of a Market order (D-372): the price is held by the Kernel when the quote is validated, paid
 * to the provider (minus the platform commission) when the client confirms the reception, and given back when a refund
 * asked before the delivery is accepted by the provider or granted by the administrator. Return and re-shipping are not
 * built.
 */
public interface IManageMarketOrderMoneyUseCase {

    /** The client's first step: the Kernel sends him a code to hold the price of his CONFIRMED order. */
    Mono<EscrowChallengeResponse> prepareEscrow(UUID orderId, String tenantId);

    /** The client's second step: the code holds the price; the order is PAID. Idempotent when retried. */
    Mono<MarketOrderResponse> holdEscrow(UUID orderId, HoldEscrowCommand command, String tenantId);

    /** The client asks for his money back before the delivery (PAID, DISPATCHED or IN_TRANSIT). */
    Mono<MarketOrderResponse> requestRefund(UUID orderId, RequestRefundCommand command, String tenantId);

    /** The provider answers: accept (price refunded) or refuse (a dispute is opened). */
    Mono<MarketOrderResponse> decideRefund(UUID orderId, DecideRefundCommand command, String tenantId);

    /**
     * The administrator rules on a refused refund (through the dispute): {@code grant} gives the price back to the
     * client, otherwise the order returns to its state and the price stays held for the provider.
     */
    Mono<MarketOrderResponse> ruleRefund(UUID orderId, boolean grant, String reason, UUID adminUserId, String tenantId);

    /**
     * Cancels an order already paid: the client's cancellation becomes a refund request, the provider's returns the
     * price to the client.
     */
    Mono<MarketOrderResponse> cancelPaidOrder(UUID orderId, String reason, String tenantId);

    /** A dispute of the common module was closed without the administrator ruling through the Market (withdrawn, expired). */
    Mono<Void> onRefundDisputeClosed(UUID disputeId, String tenantId);
}
