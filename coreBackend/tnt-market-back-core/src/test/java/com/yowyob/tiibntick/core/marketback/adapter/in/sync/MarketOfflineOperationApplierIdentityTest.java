package com.yowyob.tiibntick.core.marketback.adapter.in.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketCampaignUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketListingUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMerchantContractUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageProviderReviewUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageQuoteRequestUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageServiceOfferUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.CreateCampaignCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.PlaceMarketOrderCommand;
import com.yowyob.tiibntick.core.sync.application.port.out.OfflineOperationRejectedException;
import com.yowyob.tiibntick.core.sync.domain.model.OfflineOpId;
import com.yowyob.tiibntick.core.sync.domain.model.OfflineOperation;
import com.yowyob.tiibntick.core.sync.domain.model.enums.OfflineOpType;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * LMA-002 / LMA-028: the offline channel takes the tenant and the acting person from the authenticated push, never from
 * the client's JSON, and never reaches the Market guards without an end user.
 */
@DisplayName("Market offline applier — tenant and actor come from the push, not from the payload")
class MarketOfflineOperationApplierIdentityTest {

    private static final String TOKEN_TENANT = "11111111-1111-1111-1111-111111111111";
    private static final String BODY_TENANT = "99999999-9999-9999-9999-999999999999";
    private static final UUID CALLER = UUID.randomUUID();

    private final IManageMarketOrderUseCase orders = mock(IManageMarketOrderUseCase.class);
    private final IManageQuoteRequestUseCase quotes = mock(IManageQuoteRequestUseCase.class);
    private final IManageMarketCampaignUseCase campaigns = mock(IManageMarketCampaignUseCase.class);
    private final IManageMerchantContractUseCase contracts = mock(IManageMerchantContractUseCase.class);
    private final ResolveCurrentUserUseCase users = mock(ResolveCurrentUserUseCase.class);
    private MarketOfflineOperationApplier applier;

    @BeforeEach
    void setUp() {
        applier = new MarketOfflineOperationApplier(mock(IManageMarketListingUseCase.class), mock(IManageServiceOfferUseCase.class),
                quotes, orders, mock(IManageProviderReviewUseCase.class), contracts, campaigns, new ObjectMapper(), users);
        whenCallerIs(CALLER);
    }

    private void whenCallerIs(UUID userId) {
        when(users.resolveCurrentContextOrAnonymous()).thenReturn(Mono.just(
                new TntSecurityContext(userId, null, null, null, null, null, null, null, userId != null, false, null)));
    }

    private OfflineOperation op(String userId, String tenantId, String aggregateType, String payload) {
        return new OfflineOperation(OfflineOpId.generate(), userId, tenantId, "device", OfflineOpType.MARKET_COMMAND,
                aggregateType, UUID.randomUUID().toString(), payload, LocalDateTime.now().minusMinutes(1), 1);
    }

    @Test
    @DisplayName("the tenant written in the payload is replaced by the tenant of the push")
    void tenantOfThePayloadIsIgnored() {
        UUID orderId = UUID.randomUUID();
        when(orders.confirmOrder(any(), anyString())).thenReturn(Mono.empty());
        String payload = "{\"commandName\":\"CONFIRM_ORDER\",\"command\":{\"id\":\"" + orderId + "\",\"tenantId\":\"" + BODY_TENANT + "\"}}";

        StepVerifier.create(applier.apply(op(CALLER.toString(), TOKEN_TENANT, "MARKET_ORDER", payload))).verifyComplete();

        verify(orders).confirmOrder(orderId, TOKEN_TENANT);
        verify(orders, never()).confirmOrder(any(), eq(BODY_TENANT));
    }

    @Test
    @DisplayName("a command with no tenant in the payload still runs in the tenant of the push")
    void missingTenantIsFilledFromThePush() {
        UUID orderId = UUID.randomUUID();
        when(orders.cancelOrder(any(), any(), anyString())).thenReturn(Mono.empty());
        String payload = "{\"commandName\":\"CANCEL_ORDER\",\"command\":{\"id\":\"" + orderId + "\",\"reason\":\"changed my mind\"}}";

        StepVerifier.create(applier.apply(op(CALLER.toString(), TOKEN_TENANT, "MARKET_ORDER", payload))).verifyComplete();

        verify(orders).cancelOrder(orderId, "changed my mind", TOKEN_TENANT);
    }

    @Test
    @DisplayName("an order placed offline carries the tenant of the push (the client is checked by the use case)")
    void placeOrderTenantFromThePush() {
        UUID client = UUID.randomUUID();
        when(orders.placeOrder(any())).thenReturn(Mono.empty());
        String payload = "{\"commandName\":\"PLACE_ORDER\",\"command\":{\"tenantId\":\"" + BODY_TENANT + "\",\"clientId\":\"" + client
                + "\",\"listingId\":\"" + UUID.randomUUID() + "\",\"providerId\":\"" + UUID.randomUUID()
                + "\",\"offerId\":\"" + UUID.randomUUID() + "\",\"quantity\":1,\"urgency\":\"STANDARD\"}}";

        StepVerifier.create(applier.apply(op(CALLER.toString(), TOKEN_TENANT, "MARKET_ORDER", payload))).verifyComplete();

        ArgumentCaptor<PlaceMarketOrderCommand> captor = ArgumentCaptor.forClass(PlaceMarketOrderCommand.class);
        verify(orders).placeOrder(captor.capture());
        assertThat(captor.getValue().tenantId()).isEqualTo(TOKEN_TENANT);
        assertThat(captor.getValue().clientId()).isEqualTo(client);
    }

    @Test
    @DisplayName("the client of a quote selection and the creator of a campaign are the caller, whatever the payload says")
    void actorIsTheCallerWhereTheHttpRouteSaysSo() {
        UUID quote = UUID.randomUUID(), response = UUID.randomUUID(), impostor = UUID.randomUUID();
        when(quotes.selectQuoteResponse(any(), any(), any(), anyString())).thenReturn(Mono.empty());
        when(campaigns.createCampaign(any())).thenReturn(Mono.empty());

        String select = "{\"commandName\":\"SELECT_QUOTE_RESPONSE\",\"command\":{\"quoteRequestId\":\"" + quote
                + "\",\"responseId\":\"" + response + "\",\"clientId\":\"" + impostor + "\",\"tenantId\":\"" + BODY_TENANT + "\"}}";
        StepVerifier.create(applier.apply(op(CALLER.toString(), TOKEN_TENANT, "MARKET_QUOTE_REQUEST", select))).verifyComplete();
        verify(quotes).selectQuoteResponse(quote, response, CALLER, TOKEN_TENANT);

        String campaign = "{\"commandName\":\"CREATE_CAMPAIGN\",\"command\":{\"tenantId\":\"" + BODY_TENANT + "\",\"adminId\":\""
                + impostor + "\",\"name\":\"PROMO\",\"type\":\"PROMO_CODE\",\"discountType\":\"PERCENTAGE\",\"discountValue\":10}}";
        StepVerifier.create(applier.apply(op(CALLER.toString(), TOKEN_TENANT, "MARKET_CAMPAIGN", campaign))).verifyComplete();
        ArgumentCaptor<CreateCampaignCommand> captor = ArgumentCaptor.forClass(CreateCampaignCommand.class);
        verify(campaigns).createCampaign(captor.capture());
        assertThat(captor.getValue().tenantId()).isEqualTo(TOKEN_TENANT);
        assertThat(captor.getValue().adminId()).isEqualTo(CALLER);
    }

    @Test
    @DisplayName("an operation whose user is not the user of the call is refused before any use case runs")
    void callerMismatchIsRefused() {
        whenCallerIs(UUID.randomUUID());
        String payload = "{\"commandName\":\"CONFIRM_ORDER\",\"command\":{\"id\":\"" + UUID.randomUUID() + "\"}}";

        StepVerifier.create(applier.apply(op(CALLER.toString(), TOKEN_TENANT, "MARKET_ORDER", payload)))
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(OfflineOperationRejectedException.class);
                    assertThat(((OfflineOperationRejectedException) e).code()).isEqualTo("OFFLINE_CALLER_MISMATCH");
                }).verify();
        verifyNoInteractions(orders);
    }

    @Test
    @DisplayName("a call with no end user never reaches the use cases (the Market guards would let it through)")
    void anonymousCallIsRefused() {
        whenCallerIs(null);
        String payload = "{\"commandName\":\"CONFIRM_ORDER\",\"command\":{\"id\":\"" + UUID.randomUUID() + "\"}}";

        StepVerifier.create(applier.apply(op(CALLER.toString(), TOKEN_TENANT, "MARKET_ORDER", payload)))
                .expectError(OfflineOperationRejectedException.class).verify();
        verifyNoInteractions(orders);
    }

    @Test
    @DisplayName("an operation without a readable user or tenant is refused")
    void operationWithoutUserOrTenantIsRefused() {
        String payload = "{\"commandName\":\"CONFIRM_ORDER\",\"command\":{\"id\":\"" + UUID.randomUUID() + "\"}}";

        StepVerifier.create(applier.apply(op("user1", TOKEN_TENANT, "MARKET_ORDER", payload)))
                .expectError(OfflineOperationRejectedException.class).verify();
        StepVerifier.create(applier.apply(op(CALLER.toString(), " ", "MARKET_ORDER", payload)))
                .expectError(OfflineOperationRejectedException.class).verify();
        verifyNoInteractions(orders);
    }
}
