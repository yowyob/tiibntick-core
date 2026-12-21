package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketCampaignUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMerchantContractUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageQuoteRequestUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageServiceOfferUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketCampaignResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketOrderResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MerchantContractResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.QuoteRequestResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.ServiceOfferResponse;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOrderRepository;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The rest of the marketplace as an administrator needs it, with the administrator's own session (see
 * {@link AdminMarketModerationController}): look at service offers, campaigns, orders, merchant contracts and quote
 * requests, and stop what breaks the rules — deactivate or archive an offer, pause or end a campaign, cancel an
 * order, terminate a contract, cancel a quote request. Every state change needs a reason and is written to the
 * immutable administrator journal with the previous and the new status. A tenant other than the session's is chosen
 * with {@code tenantId}.
 */
@Tag(name = "Market administration (administrator)", description = "TNT_ADMIN: offers, campaigns, orders, contracts, quotes, KPIs")
@RestController
@RequestMapping("/api/v1/admin/market")
@SecurityRequirement(name = "bearerAuth")
public class AdminMarketCommerceController extends AdminMarketSupport {

    private final IManageServiceOfferUseCase offers;
    private final IManageMarketCampaignUseCase campaigns;
    private final IManageMarketOrderUseCase orders;
    private final IManageMerchantContractUseCase contracts;
    private final IManageQuoteRequestUseCase quotes;
    private final IMarketListingRepository listingRepository;
    private final IMarketOrderRepository orderRepository;

    public AdminMarketCommerceController(IManageServiceOfferUseCase offers, IManageMarketCampaignUseCase campaigns,
            IManageMarketOrderUseCase orders, IManageMerchantContractUseCase contracts,
            IManageQuoteRequestUseCase quotes, IMarketListingRepository listingRepository,
            IMarketOrderRepository orderRepository) {
        this.offers = offers;
        this.campaigns = campaigns;
        this.orders = orders;
        this.contracts = contracts;
        this.quotes = quotes;
        this.listingRepository = listingRepository;
        this.orderRepository = orderRepository;
    }

    // ── service offers ───────────────────────────────────────────────────────

    @Operation(summary = "One service offer (TNT_ADMIN)")
    @GetMapping("/service-offers/{id}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Mono<ServiceOfferResponse> offer(@PathVariable UUID id, @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return offers.getOffer(id, tenantOf(tenantId, admin));
    }

    @Operation(summary = "All the service offers of a listing (TNT_ADMIN)")
    @GetMapping("/listings/{listingId}/service-offers")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<ServiceOfferResponse> offersOfListing(@PathVariable UUID listingId,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return offers.getOffersByListing(listingId, tenantOf(tenantId, admin));
    }

    @Operation(summary = "Deactivate a service offer, with a reason (TNT_ADMIN)")
    @PostMapping("/service-offers/{id}/deactivate")
    @RequirePermission(resource = "market-commerce-admin", action = "manage")
    public Mono<ServiceOfferResponse> deactivateOffer(@PathVariable UUID id, @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_OFFER_DEACTIVATE", "MARKET_OFFER", id,
                tenant, reason, offers.getOffer(id, tenant), ServiceOfferResponse::status,
                () -> offers.deactivateOffer(id, tenant))));
    }

    @Operation(summary = "Archive a service offer for good, with a reason (TNT_ADMIN)")
    @PostMapping("/service-offers/{id}/archive")
    @RequirePermission(resource = "market-commerce-admin", action = "manage")
    public Mono<ServiceOfferResponse> archiveOffer(@PathVariable UUID id, @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_OFFER_ARCHIVE", "MARKET_OFFER", id,
                tenant, reason, offers.getOffer(id, tenant), ServiceOfferResponse::status,
                () -> offers.archiveOffer(id, tenant))));
    }

    // ── campaigns ────────────────────────────────────────────────────────────

    @Operation(summary = "All the campaigns of a tenant (TNT_ADMIN)")
    @GetMapping("/campaigns")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<MarketCampaignResponse> allCampaigns(@RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return campaigns.getAllCampaigns(tenantOf(tenantId, admin));
    }

    @Operation(summary = "The active campaigns of a tenant (TNT_ADMIN)")
    @GetMapping("/campaigns/active")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<MarketCampaignResponse> activeCampaigns(@RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return campaigns.getActiveCampaigns(tenantOf(tenantId, admin));
    }

    @Operation(summary = "One campaign (TNT_ADMIN)")
    @GetMapping("/campaigns/{id}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Mono<MarketCampaignResponse> campaign(@PathVariable UUID id, @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return campaigns.getCampaign(id, tenantOf(tenantId, admin));
    }

    @Operation(summary = "Pause a campaign, with a reason (TNT_ADMIN)")
    @PostMapping("/campaigns/{id}/pause")
    @RequirePermission(resource = "market-commerce-admin", action = "manage")
    public Mono<MarketCampaignResponse> pauseCampaign(@PathVariable UUID id, @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_CAMPAIGN_PAUSE", "MARKET_CAMPAIGN", id,
                tenant, reason, campaigns.getCampaign(id, tenant), MarketCampaignResponse::status,
                () -> campaigns.pauseCampaign(id, tenant))));
    }

    @Operation(summary = "End a campaign, with a reason (TNT_ADMIN)")
    @PostMapping("/campaigns/{id}/end")
    @RequirePermission(resource = "market-commerce-admin", action = "manage")
    public Mono<MarketCampaignResponse> endCampaign(@PathVariable UUID id, @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_CAMPAIGN_END", "MARKET_CAMPAIGN", id,
                tenant, reason, campaigns.getCampaign(id, tenant), MarketCampaignResponse::status,
                () -> campaigns.terminateCampaign(id, tenant))));
    }

    // ── orders ───────────────────────────────────────────────────────────────

    @Operation(summary = "One order (TNT_ADMIN)")
    @GetMapping("/orders/{id}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Mono<MarketOrderResponse> order(@PathVariable UUID id, @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return orders.getOrder(id, tenantOf(tenantId, admin));
    }

    @Operation(summary = "The orders of a tenant in a given status (TNT_ADMIN)")
    @GetMapping("/orders/by-status/{status}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<MarketOrderResponse> ordersByStatus(@PathVariable OrderStatus status,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return orders.getOrdersByStatus(status, tenantOf(tenantId, admin));
    }

    @Operation(summary = "The orders placed by a client (TNT_ADMIN)")
    @GetMapping("/orders/by-client/{clientId}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<MarketOrderResponse> ordersOfClient(@PathVariable UUID clientId,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return orders.getOrdersByClient(clientId, tenantOf(tenantId, admin));
    }

    @Operation(summary = "The orders received by a provider (TNT_ADMIN)")
    @GetMapping("/orders/by-provider/{providerId}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<MarketOrderResponse> ordersOfProvider(@PathVariable UUID providerId,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return orders.getOrdersByProvider(providerId, tenantOf(tenantId, admin));
    }

    @Operation(summary = "Cancel an order, with a reason (TNT_ADMIN)")
    @PostMapping("/orders/{id}/cancel")
    @RequirePermission(resource = "market-commerce-admin", action = "manage")
    public Mono<MarketOrderResponse> cancelOrder(@PathVariable UUID id, @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_ORDER_CANCEL", "MARKET_ORDER", id,
                tenant, reason, orders.getOrder(id, tenant), MarketOrderResponse::status,
                () -> orders.cancelOrder(id, reason.trim(), tenant))));
    }

    // ── merchant contracts ───────────────────────────────────────────────────

    @Operation(summary = "One merchant contract (TNT_ADMIN)")
    @GetMapping("/contracts/{id}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Mono<MerchantContractResponse> contract(@PathVariable UUID id, @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return contracts.getContract(id, tenantOf(tenantId, admin));
    }

    @Operation(summary = "The contracts of a merchant (TNT_ADMIN)")
    @GetMapping("/contracts/by-merchant/{merchantId}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<MerchantContractResponse> contractsOfMerchant(@PathVariable UUID merchantId,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return contracts.getMerchantContracts(merchantId, tenantOf(tenantId, admin));
    }

    @Operation(summary = "The contracts of a provider (TNT_ADMIN)")
    @GetMapping("/contracts/by-provider/{providerId}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<MerchantContractResponse> contractsOfProvider(@PathVariable UUID providerId,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return contracts.getProviderContracts(providerId, tenantOf(tenantId, admin));
    }

    @Operation(summary = "Terminate a merchant contract, with a reason (TNT_ADMIN)")
    @PostMapping("/contracts/{id}/terminate")
    @RequirePermission(resource = "market-commerce-admin", action = "manage")
    public Mono<MerchantContractResponse> terminateContract(@PathVariable UUID id, @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_CONTRACT_TERMINATE", "MARKET_CONTRACT",
                id, tenant, reason, contracts.getContract(id, tenant), MerchantContractResponse::status,
                () -> contracts.terminateContract(id, reason.trim(), tenant))));
    }

    // ── quote requests ───────────────────────────────────────────────────────

    @Operation(summary = "One quote request (TNT_ADMIN)")
    @GetMapping("/quote-requests/{id}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Mono<QuoteRequestResponse> quote(@PathVariable UUID id, @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return quotes.getQuoteRequest(id, tenantOf(tenantId, admin));
    }

    @Operation(summary = "The quote requests of a client (TNT_ADMIN)")
    @GetMapping("/quote-requests/by-client/{clientId}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<QuoteRequestResponse> quotesOfClient(@PathVariable UUID clientId,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return quotes.getClientQuoteRequests(clientId, tenantOf(tenantId, admin));
    }

    @Operation(summary = "The quote requests received by a provider (TNT_ADMIN)")
    @GetMapping("/quote-requests/by-provider/{providerId}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Flux<QuoteRequestResponse> quotesOfProvider(@PathVariable UUID providerId,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return quotes.getProviderLeads(providerId, tenantOf(tenantId, admin));
    }

    @Operation(summary = "Cancel a quote request on behalf of its client, with a reason (TNT_ADMIN)")
    @PostMapping("/quote-requests/{id}/cancel")
    @RequirePermission(resource = "market-commerce-admin", action = "manage")
    public Mono<QuoteRequestResponse> cancelQuote(@PathVariable UUID id, @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> quotes.getQuoteRequest(id, tenant)
                .flatMap(before -> change(admin, "MARKET_QUOTE_CANCEL", "MARKET_QUOTE", id, tenant, reason,
                        Mono.just(before), QuoteRequestResponse::status,
                        () -> quotes.cancelQuoteRequest(id, reason.trim(), before.clientId(), tenant)))));
    }

    // ── indicators ───────────────────────────────────────────────────────────

    @Operation(summary = "Marketplace indicators of a tenant: listings, orders, completed orders (TNT_ADMIN)")
    @GetMapping("/stats/overview")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Mono<Map<String, Object>> overview(@RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return Mono.zip(listingRepository.countByTenantId(tenant), orderRepository.countByTenantId(tenant),
                        orderRepository.countCompletedByTenantId(tenant))
                .map(t -> {
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("tenantId", tenant);
                    out.put("totalListings", t.getT1());
                    out.put("totalOrders", t.getT2());
                    out.put("completedOrders", t.getT3());
                    return out;
                });
    }

    @Operation(summary = "Orders and revenue of one provider (TNT_ADMIN)")
    @GetMapping("/stats/provider/{providerId}")
    @RequirePermission(resource = "market-commerce-admin", action = "read")
    public Mono<Map<String, Object>> providerStats(@PathVariable UUID providerId,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return Mono.zip(orderRepository.countByProviderIdAndTenantId(providerId, tenant),
                        orderRepository.sumRevenueByProviderId(providerId, tenant))
                .map(t -> {
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("tenantId", tenant);
                    out.put("totalOrders", t.getT1());
                    out.put("totalRevenue", t.getT2());
                    return out;
                });
    }
}
