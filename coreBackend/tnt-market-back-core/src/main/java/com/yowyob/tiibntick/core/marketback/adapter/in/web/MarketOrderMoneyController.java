package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderMoneyUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.ConfirmReceptionCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.DecideRefundCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.HoldEscrowCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.RequestRefundCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.EscrowChallengeResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketOrderResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * The money of a Market order (D-372, D-383): the price held by the Kernel when the quote is validated, the payout on
 * the client's confirmed reception, the refund asked before the delivery. Who may call each route is checked by the
 * services (the client for the escrow, reception and refund request, the provider for the refund decision).
 */
@Tag(name = "Market Orders — money", description = "Escrow, reception confirmation and refund of a Market order")
@RestController
@RequestMapping("/api/v1/platform/market/orders")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MarketOrderMoneyController {

    private final IManageMarketOrderMoneyUseCase money;
    private final IManageMarketOrderUseCase orders;

    @Operation(summary = "Client: ask the Kernel for the code that holds the price of a CONFIRMED order")
    @PostMapping("/{id}/escrow/challenge")
    @PreAuthorize("isAuthenticated()")
    public Mono<EscrowChallengeResponse> escrowChallenge(
            @PathVariable UUID id, @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return money.prepareEscrow(id, currentUser.tenantId().toString());
    }

    @Operation(summary = "Client: hold the price with the Kernel code (order CONFIRMED -> PAID)")
    @PostMapping("/{id}/escrow/hold")
    @PreAuthorize("isAuthenticated()")
    public Mono<MarketOrderResponse> escrowHold(
            @PathVariable UUID id, @Valid @RequestBody HoldEscrowCommand command,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return money.holdEscrow(id, command, currentUser.tenantId().toString());
    }

    @Operation(summary = "Client: confirm the reception (optional photo); the provider is paid, the order COMPLETED")
    @PostMapping("/{id}/reception")
    @PreAuthorize("isAuthenticated()")
    public Mono<MarketOrderResponse> confirmReception(
            @PathVariable UUID id, @Valid @RequestBody(required = false) ConfirmReceptionCommand command,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return orders.confirmReception(id, command, currentUser.tenantId().toString());
    }

    @Operation(summary = "Client: ask for a refund before the delivery (PAID, DISPATCHED or IN_TRANSIT)")
    @PostMapping("/{id}/refund-request")
    @PreAuthorize("isAuthenticated()")
    public Mono<MarketOrderResponse> refundRequest(
            @PathVariable UUID id, @Valid @RequestBody RequestRefundCommand command,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return money.requestRefund(id, command, currentUser.tenantId().toString());
    }

    @Operation(summary = "Provider: accept (price refunded) or refuse (a dispute is opened for the administrator)")
    @PostMapping("/{id}/refund-decision")
    @PreAuthorize("isAuthenticated()")
    public Mono<MarketOrderResponse> refundDecision(
            @PathVariable UUID id, @Valid @RequestBody DecideRefundCommand command,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return money.decideRefund(id, command, currentUser.tenantId().toString());
    }
}
