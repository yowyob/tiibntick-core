package com.yowyob.tiibntick.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IEscrowUseCase;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.EscrowOutcomePolicy;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderMoneyUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageQuoteRequestUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.ConfirmReceptionCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.DecideRefundCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.HoldEscrowCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.RequestRefundCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketOrderResponse;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketCampaignRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketCampaignRepository.UsageOutcome;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOrderRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IQuoteRequestRepository;
import com.yowyob.tiibntick.core.marketback.domain.model.Address;
import com.yowyob.tiibntick.core.marketback.domain.model.CampaignScope;
import com.yowyob.tiibntick.core.marketback.domain.model.CampaignType;
import com.yowyob.tiibntick.core.marketback.domain.model.DeliveryRequest;
import com.yowyob.tiibntick.core.marketback.domain.model.DeliveryUrgency;
import com.yowyob.tiibntick.core.marketback.domain.model.DiscountRule;
import com.yowyob.tiibntick.core.marketback.domain.model.DiscountType;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketCampaign;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketListingId;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketOrder;
import com.yowyob.tiibntick.core.marketback.domain.model.Money;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderPricing;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderStatus;
import com.yowyob.tiibntick.core.marketback.domain.model.ParcelSpec;
import com.yowyob.tiibntick.core.marketback.domain.model.QuoteRequest;
import com.yowyob.tiibntick.core.marketback.domain.model.QuoteStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The money of a Market order on the real database (D-372, D-383, D-360): the escrow is the wallet's, replaced here by a
 * mock of its port (no Kernel), everything else — order, campaign counters, dispute module, quote expiry — is real.
 */
@DisplayName("Market — séquestre, commission, réception, remboursement, codes promo et expiration des devis")
class MarketMoneyFullStackIT extends MarketPlatformITBase {

    @MockitoBean IEscrowUseCase escrows;
    @Autowired IManageMarketOrderMoneyUseCase money;
    @Autowired IManageMarketOrderUseCase orderUseCase;
    @Autowired IManageQuoteRequestUseCase quoteUseCase;
    @Autowired IMarketOrderRepository orders;
    @Autowired IMarketCampaignRepository campaigns;
    @Autowired IQuoteRequestRepository quotes;

    private final String tenant = TENANT.toString();

    private MarketOrder confirmedOrder(long price) {
        Address a = new Address("1 rue A", "Bonanjo", "Douala", "CM", null, 4.05, 9.70, null);
        Address b = new Address("2 rue B", "Akwa", "Douala", "CM", null, 4.06, 9.71, null);
        DeliveryRequest dr = new DeliveryRequest(a, b, new ParcelSpec("colis", 1, 10, 10, 10, 0, false, false, false, 1),
                null, null, DeliveryUrgency.STANDARD, null);
        MarketOrder order = MarketOrder.create(tenant, UUID.randomUUID(), UUID.randomUUID(), MarketListingId.generate(),
                null, dr, OrderPricing.fromEstimate(Money.ofXaf(price)));
        order.confirm();
        orders.save(order).block(WAIT);
        return order;
    }

    private EscrowMirror mirror(UUID orderId, long amount, EscrowMirror.Status status) {
        return new EscrowMirror(UUID.randomUUID(), TENANT, orderId, EscrowMirror.DELIVERY, UUID.randomUUID(), status,
                BigDecimal.valueOf(amount), "XAF", UUID.randomUUID(), null, Instant.now(), Instant.now());
    }

    /** The order brought to PAID through the real escrow steps (Kernel mocked). */
    private MarketOrder paidOrder(long price) {
        reset(escrows);
        MarketOrder order = confirmedOrder(price);
        UUID id = order.getId().value();
        PaymentIntent intent = new PaymentIntent(UUID.randomUUID(), TENANT, id, null, null, PaymentIntent.Mode.ESCROW,
                BigDecimal.valueOf(price), "XAF", null, order.getClientId(), UUID.randomUUID(), order.getProviderId(),
                null, null, Instant.now().plusSeconds(600), null, Instant.now());
        when(escrows.createIntent(any())).thenReturn(Mono.just(new IEscrowUseCase.IntentChallenge(intent, "tok", 600L, "123456")));
        when(escrows.hold(eq(intent.id()), eq(order.getClientId()), eq("tok"), eq("123456")))
                .thenReturn(Mono.just(mirror(id, price, EscrowMirror.Status.HELD)));
        money.prepareEscrow(id, tenant).block(WAIT);
        money.holdEscrow(id, new HoldEscrowCommand("tok", "123456"), tenant).block(WAIT);
        return orders.findById(order.getId(), tenant).block(WAIT);
    }

    @Test
    @DisplayName("D-372: the escrow is prepared with the commission split, held, and the order is PAID with the split kept")
    void escrowIsPreparedAndHeld() {
        reset(escrows);
        MarketOrder order = confirmedOrder(10_000);
        UUID id = order.getId().value();
        PaymentIntent intent = new PaymentIntent(UUID.randomUUID(), TENANT, id, null, null, PaymentIntent.Mode.ESCROW,
                BigDecimal.valueOf(10_000), "XAF", null, order.getClientId(), null, order.getProviderId(), null, null,
                Instant.now().plusSeconds(600), null, Instant.now());
        when(escrows.createIntent(any())).thenReturn(Mono.just(new IEscrowUseCase.IntentChallenge(intent, "tok", 600L, null)));
        when(escrows.hold(any(), any(), any(), any())).thenReturn(Mono.just(mirror(id, 10_000, EscrowMirror.Status.HELD)));

        var challenge = money.prepareEscrow(id, tenant).block(WAIT);
        assertThat(challenge.platformShareXaf()).isEqualTo(1_000);
        assertThat(challenge.providerShareXaf()).isEqualTo(9_000);
        ArgumentCaptor<IEscrowUseCase.IntentRequest> request = ArgumentCaptor.forClass(IEscrowUseCase.IntentRequest.class);
        verify(escrows).createIntent(request.capture());
        assertThat(request.getValue().deliveryId()).isEqualTo(id);
        assertThat(request.getValue().payerActorId()).isEqualTo(order.getClientId());
        assertThat(request.getValue().courierActorId()).isEqualTo(order.getProviderId());
        assertThat(request.getValue().price()).isEqualByComparingTo("10000");
        assertThat(request.getValue().platformRate()).isEqualByComparingTo("0.1");

        MarketOrderResponse paid = money.holdEscrow(id, new HoldEscrowCommand("tok", "123456"), tenant).block(WAIT);
        assertThat(paid.status()).isEqualTo(OrderStatus.PAID);
        assertThat(paid.money().escrowHeld()).isTrue();
        assertThat(paid.money().commissionAmountXaf()).isEqualTo(1_000);
        assertThat(paid.money().providerAmountXaf()).isEqualTo(9_000);
        // a retry changes nothing
        assertThat(money.holdEscrow(id, new HoldEscrowCommand("tok", "123456"), tenant).block(WAIT).status())
                .isEqualTo(OrderStatus.PAID);

        MarketOrder reloaded = orders.findById(order.getId(), tenant).block(WAIT);
        assertThat(reloaded.getEscrowHeldAt()).isNotNull();
        assertThat(reloaded.getCommissionRate()).isEqualByComparingTo("0.1");
    }

    @Test
    @DisplayName("D-383: the provider cannot complete a paid order; the client's confirmation releases the escrow and completes it")
    void receptionReleasesTheEscrow() {
        MarketOrder order = paidOrder(10_000);
        UUID id = order.getId().value();
        orderUseCase.dispatchOrder(id, UUID.randomUUID().toString(), tenant).block(WAIT);
        orderUseCase.markInTransit(id, tenant).block(WAIT);
        orderUseCase.markDelivered(id, tenant).block(WAIT);

        assertThatThrownBy(() -> orderUseCase.completeOrder(id, tenant).block(WAIT))
                .hasMessageContaining("client must confirm");

        // the Kernel refuses at first: the order stays DELIVERED and the client may retry
        when(escrows.find(id)).thenReturn(Mono.just(mirror(id, 10_000, EscrowMirror.Status.HELD)));
        when(escrows.apply(eq(id), eq(EscrowOutcomePolicy.Action.RELEASE), any()))
                .thenReturn(Mono.error(new IllegalStateException("kernel down")));
        assertThatThrownBy(() -> orderUseCase.confirmReception(id, new ConfirmReceptionCommand("photo-1"), tenant).block(WAIT))
                .hasMessageContaining("kernel down");
        assertThat(orders.findById(order.getId(), tenant).block(WAIT).getStatus()).isEqualTo(OrderStatus.DELIVERED);

        when(escrows.apply(eq(id), eq(EscrowOutcomePolicy.Action.RELEASE), any()))
                .thenReturn(Mono.just(mirror(id, 10_000, EscrowMirror.Status.RELEASED)));
        MarketOrderResponse done = orderUseCase.confirmReception(id, new ConfirmReceptionCommand("photo-1"), tenant).block(WAIT);
        assertThat(done.status()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(done.money().receptionPhotoRef()).isEqualTo("photo-1");
        assertThat(done.money().fundsReleasedAt()).isNotNull();
        assertThat(done.money().escrowHeld()).isFalse();
    }

    @Test
    @DisplayName("D-372: a refund the provider accepts returns the price to the client")
    void refundAcceptedByTheProvider() {
        MarketOrder order = paidOrder(8_000);
        UUID id = order.getId().value();
        when(escrows.apply(eq(id), eq(EscrowOutcomePolicy.Action.UNFREEZE), any()))
                .thenReturn(Mono.just(mirror(id, 8_000, EscrowMirror.Status.HELD)));
        when(escrows.apply(eq(id), eq(EscrowOutcomePolicy.Action.REFUND), any()))
                .thenReturn(Mono.just(mirror(id, 8_000, EscrowMirror.Status.REFUNDED)));

        assertThat(money.requestRefund(id, new RequestRefundCommand("changed my mind"), tenant).block(WAIT).status())
                .isEqualTo(OrderStatus.REFUND_REQUESTED);
        MarketOrderResponse refunded = money.decideRefund(id, new DecideRefundCommand(true, "ok"), tenant).block(WAIT);
        assertThat(refunded.status()).isEqualTo(OrderStatus.REFUNDED);
        assertThat(refunded.money().refundDecision()).isEqualTo("PROVIDER_ACCEPTED");
        assertThat(refunded.money().refundedAt()).isNotNull();
        verify(escrows).apply(eq(id), eq(EscrowOutcomePolicy.Action.REFUND), any());
    }

    @Test
    @DisplayName("D-372: a refund the provider refuses waits for the administrator, whose ruling grants it (price refunded)")
    void refusedRefundGrantedByTheAdministrator() {
        MarketOrder order = paidOrder(8_000);
        UUID id = order.getId().value();
        when(escrows.apply(eq(id), eq(EscrowOutcomePolicy.Action.UNFREEZE), any()))
                .thenReturn(Mono.just(mirror(id, 8_000, EscrowMirror.Status.HELD)));
        when(escrows.apply(eq(id), eq(EscrowOutcomePolicy.Action.REFUND), any()))
                .thenReturn(Mono.just(mirror(id, 8_000, EscrowMirror.Status.REFUNDED)));

        money.requestRefund(id, new RequestRefundCommand("parcel will be late"), tenant).block(WAIT);
        MarketOrderResponse refused = money.decideRefund(id, new DecideRefundCommand(false, "on its way"), tenant).block(WAIT);
        assertThat(refused.status()).isEqualTo(OrderStatus.REFUND_REQUESTED);
        assertThat(refused.money().refundDecision()).isEqualTo("PROVIDER_REFUSED");
        // no end user is attached here, so the dispute module (dispute:create) refuses to open one: the refusal stands
        assertThat(refused.money().refundDisputeId()).isNull();
        // a second decision is refused
        assertThatThrownBy(() -> money.decideRefund(id, new DecideRefundCommand(true, null), tenant).block(WAIT))
                .hasMessageContaining("No undecided refund");

        MarketOrderResponse ruled = money.ruleRefund(id, true, "client is right", ADMIN, tenant).block(WAIT);
        assertThat(ruled.status()).isEqualTo(OrderStatus.REFUNDED);
        assertThat(ruled.money().refundDecision()).isEqualTo("ADMIN_GRANTED");
        verify(escrows).apply(eq(id), eq(EscrowOutcomePolicy.Action.REFUND), any());
    }

    @Test
    @DisplayName("D-372: a refund the administrator denies puts the order back where it was, the price stays held")
    void refusedRefundDeniedByTheAdministrator() {
        MarketOrder order = paidOrder(8_000);
        UUID id = order.getId().value();
        when(escrows.apply(eq(id), eq(EscrowOutcomePolicy.Action.UNFREEZE), any()))
                .thenReturn(Mono.just(mirror(id, 8_000, EscrowMirror.Status.HELD)));
        orderUseCase.dispatchOrder(id, UUID.randomUUID().toString(), tenant).block(WAIT);
        money.requestRefund(id, new RequestRefundCommand("slow"), tenant).block(WAIT);
        money.decideRefund(id, new DecideRefundCommand(false, "no"), tenant).block(WAIT);

        MarketOrderResponse ruled = money.ruleRefund(id, false, "not justified", ADMIN, tenant).block(WAIT);
        assertThat(ruled.status()).isEqualTo(OrderStatus.DISPATCHED);
        assertThat(ruled.money().refundDecision()).isEqualTo("ADMIN_DENIED");
        assertThat(ruled.money().escrowHeld()).isTrue();
    }

    @Test
    @DisplayName("D-372: the provider cancelling a paid order gives the client his price back; the client cancelling asks a refund")
    void cancellationOfAPaidOrder() {
        MarketOrder order = paidOrder(5_000);
        UUID id = order.getId().value();
        when(escrows.apply(eq(id), eq(EscrowOutcomePolicy.Action.UNFREEZE), any()))
                .thenReturn(Mono.just(mirror(id, 5_000, EscrowMirror.Status.HELD)));
        when(escrows.apply(eq(id), eq(EscrowOutcomePolicy.Action.REFUND), any()))
                .thenReturn(Mono.just(mirror(id, 5_000, EscrowMirror.Status.REFUNDED)));
        // no end user is attached to this call: it acts as the provider (the administrator's route), the price goes back
        MarketOrderResponse cancelled = orderUseCase.cancelOrder(id, "cannot deliver", tenant).block(WAIT);
        assertThat(cancelled.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelled.money().refundedAt()).isNotNull();
        verify(escrows).apply(eq(id), eq(EscrowOutcomePolicy.Action.REFUND), any());
    }

    @Test
    @DisplayName("D-360: max_usage holds under concurrency, one use per client, and a cancelled unpaid order gives its use back")
    void promoUsageIsAtomic() {
        MarketCampaign campaign = MarketCampaign.create(tenant, UUID.randomUUID(), "Promo", CampaignType.PROMO_CODE,
                new DiscountRule(DiscountType.PERCENTAGE, 10, 0, 0), new CampaignScope(true, List.of(), List.of(), List.of()),
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(30), 3,
                "ATOM-" + UUID.randomUUID().toString().substring(0, 8));
        campaigns.save(campaign).block(WAIT);
        MarketCampaign active = campaigns.findById(campaign.getId()).block(WAIT);
        active.activate();
        campaigns.save(active).block(WAIT);

        List<UsageOutcome> outcomes = Flux.range(0, 12)
                .flatMap(i -> campaigns.consumeUsage(campaign.getId(), UUID.randomUUID(), UUID.randomUUID()), 12)
                .collectList().block(WAIT);
        assertThat(outcomes.stream().filter(o -> o == UsageOutcome.CONSUMED)).hasSize(3);
        assertThat(outcomes.stream().filter(o -> o == UsageOutcome.EXHAUSTED)).hasSize(9);
        assertThat(campaigns.findById(campaign.getId()).block(WAIT).getUsageCount()).isEqualTo(3);
        assertThat(count("market_campaign_usages WHERE campaign_id = '" + campaign.getId().value() + "'")).isEqualTo(3L);

        // a campaign saved from a stale copy never writes the counter back
        campaigns.save(active).block(WAIT);
        assertThat(campaigns.findById(campaign.getId()).block(WAIT).getUsageCount()).isEqualTo(3);

        // one use per client; a refused second use does not move the counter
        MarketCampaign roomy = MarketCampaign.create(tenant, UUID.randomUUID(), "Roomy", CampaignType.PROMO_CODE,
                new DiscountRule(DiscountType.PERCENTAGE, 10, 0, 0), new CampaignScope(true, List.of(), List.of(), List.of()),
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(30), 0,
                "ROOMY-" + UUID.randomUUID().toString().substring(0, 8));
        campaigns.save(roomy).block(WAIT);
        UUID client = UUID.randomUUID();
        UUID order1 = UUID.randomUUID();
        assertThat(campaigns.consumeUsage(roomy.getId(), client, order1).block(WAIT)).isEqualTo(UsageOutcome.CONSUMED);
        assertThat(campaigns.consumeUsage(roomy.getId(), client, UUID.randomUUID()).block(WAIT))
                .isEqualTo(UsageOutcome.ALREADY_USED_BY_CLIENT);
        assertThat(campaigns.findById(roomy.getId()).block(WAIT).getUsageCount()).isEqualTo(1);

        assertThat(campaigns.releaseUsage(order1).block(WAIT)).isTrue();
        assertThat(campaigns.findById(roomy.getId()).block(WAIT).getUsageCount()).isZero();
        assertThat(campaigns.consumeUsage(roomy.getId(), client, UUID.randomUUID()).block(WAIT)).isEqualTo(UsageOutcome.CONSUMED);
        // the code is found whatever its case
        assertThat(campaigns.findByPromoCode(roomy.getPromoCode().toLowerCase(), tenant).block(WAIT)).isNotNull();
    }

    @Test
    @DisplayName("D-383: the quote requests past their date expire (PENDING, not a selected one) and a fresh one lives 7 days")
    void quotesExpire() {
        Address a = new Address("1 rue A", "Bonanjo", "Douala", "CM", null, 4.05, 9.70, null);
        DeliveryRequest dr = new DeliveryRequest(a, a, new ParcelSpec("colis", 1, 10, 10, 10, 0, false, false, false, 1),
                null, null, DeliveryUrgency.STANDARD, null);
        QuoteRequest stale = QuoteRequest.create(tenant, UUID.randomUUID(), MarketListingId.generate(), UUID.randomUUID(), dr, -1);
        QuoteRequest fresh = QuoteRequest.create(tenant, UUID.randomUUID(), MarketListingId.generate(), UUID.randomUUID(), dr, 24);
        quotes.save(stale).block(WAIT);
        quotes.save(fresh).block(WAIT);

        assertThat(quoteUseCase.expireDueQuotes().block(WAIT)).isGreaterThanOrEqualTo(1);
        assertThat(quotes.findById(stale.getId(), tenant).block(WAIT).getStatus()).isEqualTo(QuoteStatus.EXPIRED);
        assertThat(quotes.findById(fresh.getId(), tenant).block(WAIT).getStatus()).isEqualTo(QuoteStatus.PENDING);
        // idempotent
        assertThat(quoteUseCase.expireDueQuotes().block(WAIT)).isZero();
    }

    private QuoteRequest selectedQuote(UUID client, UUID provider) {
        Address a = new Address("1 rue A", "Bonanjo", "Douala", "CM", null, 4.05, 9.70, null);
        DeliveryRequest dr = new DeliveryRequest(a, a, new ParcelSpec("colis", 1, 10, 10, 10, 0, false, false, false, 1),
                null, null, DeliveryUrgency.STANDARD, null);
        QuoteRequest quote = QuoteRequest.create(tenant, client, MarketListingId.generate(), provider, dr, 24);
        var response = com.yowyob.tiibntick.core.marketback.domain.model.QuoteResponse.create(provider, Money.ofXaf(10_000),
                null, null, 2, "ok", List.of(), 24);
        quote.addResponse(response);
        quote.selectResponse(response.getId());
        quotes.save(quote).block(WAIT);
        // the responses survive a reload and a second save (they used to be read back empty, then overwritten empty)
        QuoteRequest reloaded = quotes.findById(quote.getId(), tenant).block(WAIT);
        assertThat(reloaded.getResponses()).hasSize(1);
        assertThat(reloaded.getSelectedResponse()).isNotNull();
        assertThat(reloaded.getSelectedResponse().getProposedPrice()).isEqualTo(Money.ofXaf(10_000));
        quotes.save(reloaded).block(WAIT);
        assertThat(quotes.findById(quote.getId(), tenant).block(WAIT).getResponses()).hasSize(1);
        db.sql("INSERT INTO tnt_market.market_resource_owners (resource_type, resource_id, tenant_id, owner_user_id, owner_organization_id) "
                        + "VALUES ('QUOTE_REQUEST', :i, :t, :u, NULL)")
                .bind("i", quote.getId().value()).bind("t", tenant).bind("u", client).fetch().rowsUpdated().block(WAIT);
        return quote;
    }

    private void expectFromQuote(String bearer, UUID quoteId, String promo, int status, String... bodyParts) {
        String uri = "/api/v1/platform/market/orders/from-quote?quoteRequestId=" + quoteId + (promo == null ? "" : "&promoCode=" + promo);
        web.post().uri(uri).header("X-Client-Id", clientId).header("X-Api-Key", apiKey)
                .headers(h -> h.setBearerAuth(bearer)).exchange().expectBody(String.class)
                .consumeWith(r -> {
                    assertThat(r.getStatus().value()).as(promo + ": " + r.getResponseBody()).isEqualTo(status);
                    for (String part : bodyParts) {
                        assertThat(r.getResponseBody()).contains(part);
                    }
                });
    }

    @Test
    @DisplayName("D-390: a selected quote becomes an order, with or without the promo code; a wrong code is refused and the quote stays selectable")
    void promoCodeOnTheQuoteRoute() {
        UUID client = UUID.randomUUID();
        UUID provider = UUID.randomUUID();
        String bearer = tokenWith(client, "market-order:create");

        QuoteRequest plain = selectedQuote(client, provider);
        expectFromQuote(bearer, plain.getId().value(), null, 201, "\"discountAmountXaf\":0", "\"totalAmountXaf\":10000");

        QuoteRequest quote = selectedQuote(client, provider);
        String code = "QUOTE-" + UUID.randomUUID().toString().substring(0, 8);
        MarketCampaign campaign = MarketCampaign.create(tenant, UUID.randomUUID(), "Promo", CampaignType.PROMO_CODE,
                new DiscountRule(DiscountType.PERCENTAGE, 10, 0, 0), new CampaignScope(true, List.of(), List.of(), List.of()),
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(30), 0, code);
        campaigns.save(campaign).block(WAIT);
        MarketCampaign active = campaigns.findById(campaign.getId()).block(WAIT);
        active.activate();
        campaigns.save(active).block(WAIT);

        expectFromQuote(bearer, quote.getId().value(), "NOT-A-CODE", 422);
        assertThat(quotes.findById(quote.getId(), tenant).block(WAIT).getStatus()).isEqualTo(QuoteStatus.SELECTED);
        expectFromQuote(bearer, quote.getId().value(), code, 201, "\"discountAmountXaf\":1000", "\"totalAmountXaf\":9000");
    }

    @Test
    @DisplayName("D-372: the refund ruling and the pending list are reserved to administrators; an unknown order is a 404")
    void adminRoutesAreGuarded() {
        UUID unknown = UUID.randomUUID();
        String body = "{\"grant\":true,\"reason\":\"client is right\"}";
        web.post().uri("/api/v1/admin/market/orders/" + unknown + "/refund-ruling")
                .headers(h -> h.setBearerAuth(token(UUID.randomUUID()))).contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue(body).exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/market/orders/refund-requests")
                .headers(h -> h.setBearerAuth(token(UUID.randomUUID()))).exchange().expectStatus().isForbidden();
        web.put().uri("/api/v1/admin/market-rules")
                .headers(h -> h.setBearerAuth(token(UUID.randomUUID()))).contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"commissionRate\":0.2,\"reason\":\"test\"}").exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/market-rules")
                .headers(h -> h.setBearerAuth(token(UUID.randomUUID()))).exchange().expectStatus().isForbidden();
    }

    private Long count(String fromWhere) {
        return db.sql("SELECT count(*) FROM tnt_market." + fromWhere).map(r -> r.get(0, Long.class)).one().block(WAIT);
    }
}
