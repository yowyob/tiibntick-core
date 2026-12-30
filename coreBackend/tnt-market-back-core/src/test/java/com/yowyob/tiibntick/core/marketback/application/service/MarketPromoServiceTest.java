package com.yowyob.tiibntick.core.marketback.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketCampaignRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketCampaignRepository.UsageOutcome;
import com.yowyob.tiibntick.core.marketback.domain.exception.InvalidPromoCodeException;
import com.yowyob.tiibntick.core.marketback.domain.model.Address;
import com.yowyob.tiibntick.core.marketback.domain.model.CampaignScope;
import com.yowyob.tiibntick.core.marketback.domain.model.CampaignType;
import com.yowyob.tiibntick.core.marketback.domain.model.DeliveryRequest;
import com.yowyob.tiibntick.core.marketback.domain.model.DeliveryUrgency;
import com.yowyob.tiibntick.core.marketback.domain.model.DiscountFunding;
import com.yowyob.tiibntick.core.marketback.domain.model.DiscountRule;
import com.yowyob.tiibntick.core.marketback.domain.model.DiscountType;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketCampaign;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketListingId;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketOrder;
import com.yowyob.tiibntick.core.marketback.domain.model.Money;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderPricing;
import com.yowyob.tiibntick.core.marketback.domain.model.ParcelSpec;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceOfferId;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("Promo code at a Market order (D-360)")
class MarketPromoServiceTest {

    private final IMarketCampaignRepository campaigns = mock(IMarketCampaignRepository.class);
    private final MarketPromoService promos = new MarketPromoService(campaigns);
    private final UUID provider = UUID.randomUUID();
    private final MarketListingId listing = MarketListingId.generate();
    private MarketOrder order;

    @BeforeEach
    void order() {
        Address a = new Address("Rue 1", "Bonanjo", "Douala", "CM", null, null, null, null);
        DeliveryRequest request = new DeliveryRequest(a, a,
                new ParcelSpec("colis", 2, 10, 10, 10, 1000, false, false, false, 1), null, null,
                DeliveryUrgency.STANDARD, null);
        order = MarketOrder.create("t1", UUID.randomUUID(), provider, listing, ServiceOfferId.generate(), request,
                OrderPricing.fromEstimate(Money.ofXaf(10_000)));
    }

    private MarketCampaign active(MarketCampaign c) {
        c.activate();
        return c;
    }

    private MarketCampaign platform(int maxUsage, long minimum) {
        return active(MarketCampaign.create("t1", UUID.randomUUID(), "Promo", CampaignType.PROMO_CODE,
                new DiscountRule(DiscountType.PERCENTAGE, 20, 0, minimum), new CampaignScope(true, null, null, null),
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(1), maxUsage, "WELCOME"));
    }

    private MarketCampaign ofProvider(UUID owner) {
        return active(MarketCampaign.createForProvider("t1", owner, "Mine", CampaignType.PROMO_CODE,
                new DiscountRule(DiscountType.FLAT_AMOUNT, 1500, 0, 0), new CampaignScope(true, null, null, null),
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(1), 5, "MINE"));
    }

    @Test
    @DisplayName("no code: the order is returned as is, nothing is consumed")
    void noCode() {
        StepVerifier.create(promos.apply(order, "  ", null)).expectNext(order).verifyComplete();
        verify(campaigns, never()).consumeUsage(any(), any(), any());
    }

    @Test
    @DisplayName("a platform campaign discounts the order, at the platform's expense, and takes one use")
    void platformCampaign() {
        MarketCampaign c = platform(10, 0);
        when(campaigns.findByPromoCode("WELCOME", "t1")).thenReturn(Mono.just(c));
        when(campaigns.consumeUsage(eq(c.getId()), eq(order.getClientId()), eq(order.getId().value())))
                .thenReturn(Mono.just(UsageOutcome.CONSUMED));

        StepVerifier.create(promos.apply(order, "WELCOME", null)).expectNext(order).verifyComplete();
        assertThat(order.getPricing().total().amount()).isEqualTo(8_000);
        assertThat(order.getPricing().discount().amount()).isEqualTo(2_000);
        assertThat(order.getDiscountFundedBy()).isEqualTo(DiscountFunding.PLATFORM);
        assertThat(order.getCampaignId()).isEqualTo(c.getId().value());
    }

    @Test
    @DisplayName("a provider's campaign is at the provider's expense and covers only that provider's orders")
    void providerCampaign() {
        MarketCampaign mine = ofProvider(provider);
        when(campaigns.findByPromoCode("MINE", "t1")).thenReturn(Mono.just(mine));
        when(campaigns.consumeUsage(any(), any(), any())).thenReturn(Mono.just(UsageOutcome.CONSUMED));
        StepVerifier.create(promos.apply(order, "MINE", null)).expectNext(order).verifyComplete();
        assertThat(order.getDiscountFundedBy()).isEqualTo(DiscountFunding.PROVIDER);
        assertThat(order.getPricing().total().amount()).isEqualTo(8_500);
    }

    @Test
    @DisplayName("a provider's code does not work on another provider's order")
    void otherProviderRefused() {
        when(campaigns.findByPromoCode("MINE", "t1")).thenReturn(Mono.just(ofProvider(UUID.randomUUID())));
        StepVerifier.create(promos.apply(order, "MINE", null)).expectError(InvalidPromoCodeException.class).verify();
        verify(campaigns, never()).consumeUsage(any(), any(), any());
        assertThat(order.getCampaignId()).isNull();
    }

    @Test
    @DisplayName("unknown, exhausted, already used by this client, below the minimum order: refused, order untouched")
    void refusals() {
        when(campaigns.findByPromoCode("NOPE", "t1")).thenReturn(Mono.empty());
        StepVerifier.create(promos.apply(order, "NOPE", null)).expectError(InvalidPromoCodeException.class).verify();

        MarketCampaign c = platform(10, 0);
        when(campaigns.findByPromoCode("WELCOME", "t1")).thenReturn(Mono.just(c));
        when(campaigns.consumeUsage(any(), any(), any())).thenReturn(Mono.just(UsageOutcome.EXHAUSTED));
        StepVerifier.create(promos.apply(order, "WELCOME", null)).expectError(InvalidPromoCodeException.class).verify();
        when(campaigns.consumeUsage(any(), any(), any())).thenReturn(Mono.just(UsageOutcome.ALREADY_USED_BY_CLIENT));
        StepVerifier.create(promos.apply(order, "WELCOME", null)).expectError(InvalidPromoCodeException.class).verify();

        when(campaigns.findByPromoCode("BIG", "t1")).thenReturn(Mono.just(platform(10, 50_000)));
        StepVerifier.create(promos.apply(order, "BIG", null)).expectError(InvalidPromoCodeException.class).verify();
        assertThat(order.getPricing().total().amount()).isEqualTo(10_000);
        assertThat(order.getCampaignId()).isNull();
    }

    @Test
    @DisplayName("the use is given back when an unpaid order that took one is cancelled")
    void release() {
        MarketCampaign c = platform(10, 0);
        when(campaigns.findByPromoCode("WELCOME", "t1")).thenReturn(Mono.just(c));
        when(campaigns.consumeUsage(any(), any(), any())).thenReturn(Mono.just(UsageOutcome.CONSUMED));
        when(campaigns.releaseUsage(order.getId().value())).thenReturn(Mono.just(true));
        promos.apply(order, "WELCOME", null).block();
        StepVerifier.create(promos.release(order)).verifyComplete();
        verify(campaigns).releaseUsage(order.getId().value());
    }
}
