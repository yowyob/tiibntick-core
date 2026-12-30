package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderMoneyUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketOrderResponse;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Refunds a provider refused and the administrator rules on (D-372): the orders waiting for a ruling, and the ruling —
 * grant (the price goes back to the client) or deny (the order resumes and the price stays held for the provider). The
 * reason is mandatory and the ruling is written to the immutable administrator journal; the dispute of the common
 * module opened by the refusal is closed with it.
 */
@Tag(name = "Market refunds (administrator)", description = "TNT_ADMIN: rule on the refunds a provider refused")
@RestController
@RequestMapping("/api/v1/admin/market/orders")
@SecurityRequirement(name = "bearerAuth")
public class AdminMarketRefundController extends AdminMarketSupport {

    /** @param grant {@code true} gives the price back to the client */
    public record RefundRuling(boolean grant, @NotBlank @Size(min = 3, max = 500) String reason) {
    }

    private final IManageMarketOrderMoneyUseCase money;
    private final IManageMarketOrderUseCase orders;

    public AdminMarketRefundController(IManageMarketOrderMoneyUseCase money, IManageMarketOrderUseCase orders) {
        this.money = money;
        this.orders = orders;
    }

    @Operation(summary = "The orders whose refund request waits for a ruling (TNT_ADMIN)")
    @GetMapping("/refund-requests")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<MarketOrderResponse> pending(@RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return orders.getOrdersByStatus(com.yowyob.tiibntick.core.marketback.domain.model.OrderStatus.REFUND_REQUESTED,
                tenantOf(tenantId, admin));
    }

    @Operation(summary = "Rule on a refund request: grant or deny, with a reason (TNT_ADMIN)")
    @PostMapping("/{id}/refund-ruling")
    @RequirePermission(resource = "market-commerce-admin", action = "manage")
    public Mono<MarketOrderResponse> rule(@PathVariable UUID id, @Valid @RequestBody RefundRuling ruling,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return change(admin, ruling.grant() ? "MARKET_REFUND_GRANT" : "MARKET_REFUND_DENY", "MARKET_ORDER", id, tenant,
                ruling.reason(), orders.getOrder(id, tenant), MarketOrderResponse::status,
                () -> money.ruleRefund(id, ruling.grant(), ruling.reason().trim(), admin.userId(), tenant));
    }
}
