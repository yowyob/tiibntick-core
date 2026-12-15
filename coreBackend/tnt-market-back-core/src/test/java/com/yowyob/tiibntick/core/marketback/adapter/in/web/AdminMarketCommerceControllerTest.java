package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketCampaignUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMerchantContractUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageQuoteRequestUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageServiceOfferUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketCampaignResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketOrderResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.QuoteRequestResponse;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOrderRepository;
import com.yowyob.tiibntick.core.marketback.domain.model.CampaignStatus;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderStatus;
import com.yowyob.tiibntick.core.marketback.domain.model.QuoteStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The administrator's view of orders, campaigns, quotes and indicators: reason, tenant, journal, guard. */
class AdminMarketCommerceControllerTest {

    private final UUID adminId = UUID.randomUUID();
    private final UUID adminTenant = UUID.randomUUID();
    private final UUID otherTenant = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();

    private IManageMarketOrderUseCase orders;
    private IManageMarketCampaignUseCase campaigns;
    private IManageQuoteRequestUseCase quotes;
    private IMarketListingRepository listingRepository;
    private IMarketOrderRepository orderRepository;
    private IAdminActionRecorder journal;
    private AdminMarketCommerceController controller;
    private TntUserIdentity admin;

    @BeforeEach
    void setUp() {
        orders = mock(IManageMarketOrderUseCase.class);
        campaigns = mock(IManageMarketCampaignUseCase.class);
        quotes = mock(IManageQuoteRequestUseCase.class);
        listingRepository = mock(IMarketListingRepository.class);
        orderRepository = mock(IMarketOrderRepository.class);
        journal = mock(IAdminActionRecorder.class);
        when(journal.record(any())).thenReturn(Mono.empty());
        controller = new AdminMarketCommerceController(mock(IManageServiceOfferUseCase.class), campaigns, orders,
                mock(IManageMerchantContractUseCase.class), quotes, listingRepository, orderRepository);
        controller.setJournal(journal);
        admin = mock(TntUserIdentity.class);
        when(admin.userId()).thenReturn(adminId);
        when(admin.tenantId()).thenReturn(adminTenant);
    }

    private ArgumentCaptor<IAdminActionRecorder.AdminAction> journalled() {
        ArgumentCaptor<IAdminActionRecorder.AdminAction> c = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(c.capture());
        return c;
    }

    @Test
    void cancellingAnOrderNeedsAReasonAndIsJournalledInTheChosenTenant() {
        MarketOrderResponse before = mock(MarketOrderResponse.class);
        when(before.status()).thenReturn(OrderStatus.PAID);
        MarketOrderResponse after = mock(MarketOrderResponse.class);
        when(after.status()).thenReturn(OrderStatus.CANCELLED);
        when(orders.getOrder(id, otherTenant.toString())).thenReturn(Mono.just(before));
        when(orders.cancelOrder(id, "double payment", otherTenant.toString())).thenReturn(Mono.just(after));

        StepVerifier.create(controller.cancelOrder(id, "", otherTenant, admin)).expectError(ResponseStatusException.class).verify();
        verify(orders, never()).cancelOrder(any(), any(), any());

        StepVerifier.create(controller.cancelOrder(id, "double payment", otherTenant, admin)).expectNext(after).verifyComplete();
        IAdminActionRecorder.AdminAction a = journalled().getValue();
        assertThat(a.action()).isEqualTo("MARKET_ORDER_CANCEL");
        assertThat(a.objectTenantId()).isEqualTo(otherTenant);
        assertThat(a.details()).containsEntry("previousStatus", "PAID").containsEntry("newStatus", "CANCELLED");
    }

    @Test
    void pausingACampaignIsJournalled() {
        MarketCampaignResponse before = mock(MarketCampaignResponse.class);
        when(before.status()).thenReturn(CampaignStatus.ACTIVE);
        MarketCampaignResponse after = mock(MarketCampaignResponse.class);
        when(after.status()).thenReturn(CampaignStatus.PAUSED);
        when(campaigns.getCampaign(id, adminTenant.toString())).thenReturn(Mono.just(before));
        when(campaigns.pauseCampaign(id, adminTenant.toString())).thenReturn(Mono.just(after));

        StepVerifier.create(controller.pauseCampaign(id, "misleading promo", null, admin)).expectNext(after).verifyComplete();

        assertThat(journalled().getValue().reason()).isEqualTo("misleading promo");
    }

    @Test
    void aQuoteIsCancelledOnBehalfOfItsOwnClient() {
        UUID client = UUID.randomUUID();
        QuoteRequestResponse before = mock(QuoteRequestResponse.class);
        when(before.clientId()).thenReturn(client);
        when(before.status()).thenReturn(QuoteStatus.PENDING);
        QuoteRequestResponse after = mock(QuoteRequestResponse.class);
        when(after.status()).thenReturn(QuoteStatus.CANCELLED);
        when(quotes.getQuoteRequest(id, adminTenant.toString())).thenReturn(Mono.just(before));
        when(quotes.cancelQuoteRequest(id, "fraud", client, adminTenant.toString())).thenReturn(Mono.just(after));

        StepVerifier.create(controller.cancelQuote(id, "fraud", null, admin)).expectNext(after).verifyComplete();

        verify(quotes).cancelQuoteRequest(id, "fraud", client, adminTenant.toString());
        assertThat(journalled().getValue().action()).isEqualTo("MARKET_QUOTE_CANCEL");
    }

    @Test
    void theOverviewCountsTheChosenTenant() {
        when(listingRepository.countByTenantId(otherTenant.toString())).thenReturn(Mono.just(4L));
        when(orderRepository.countByTenantId(otherTenant.toString())).thenReturn(Mono.just(9L));
        when(orderRepository.countCompletedByTenantId(otherTenant.toString())).thenReturn(Mono.just(6L));

        StepVerifier.create(controller.overview(otherTenant, admin)).assertNext(m -> assertThat(m)
                .containsEntry("tenantId", otherTenant.toString()).containsEntry("totalListings", 4L)
                .containsEntry("totalOrders", 9L).containsEntry("completedOrders", 6L)).verifyComplete();
        verify(orderRepository, never()).countByTenantId(adminTenant.toString());
    }

    @Test
    void theProviderRevenueIsReadInTheSessionTenantByDefault() {
        UUID provider = UUID.randomUUID();
        when(orderRepository.countByProviderIdAndTenantId(provider, adminTenant.toString())).thenReturn(Mono.just(2L));
        when(orderRepository.sumRevenueByProviderId(provider, adminTenant.toString())).thenReturn(Mono.just(new BigDecimal("15000")));

        StepVerifier.create(controller.providerStats(provider, null, admin)).assertNext(m -> assertThat(m)
                .containsEntry("totalOrders", 2L).containsEntry("totalRevenue", new BigDecimal("15000"))).verifyComplete();
    }

    @Test
    void everyRouteIsReservedToTheAdministrator() {
        AdminMarketModerationControllerTest.assertEveryRouteGuarded(AdminMarketCommerceController.class, 24);
    }
}
