package com.yowyob.tiibntick.core.marketback.application.service;

import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketCampaignRepository;
import com.yowyob.tiibntick.core.marketback.domain.exception.InvalidPromoCodeException;
import com.yowyob.tiibntick.core.marketback.domain.model.DiscountFunding;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketCampaign;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketOrder;
import com.yowyob.tiibntick.core.marketback.domain.model.Money;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * The promo code typed at a Market order (D-360). The use is taken atomically: the counter moves only while it is below
 * {@code max_usage}, one use per client, in the transaction that places the order (a refusal anywhere rolls the use
 * back). The discount is capped so that at least one unit is left to pay; who bears it follows the campaign (a
 * provider's campaign at the provider's expense, the platform commission not being reduced).
 */
@Service
@RequiredArgsConstructor
public class MarketPromoService {

    private final IMarketCampaignRepository campaigns;

    /** @return the order, discounted when {@code promoCode} is given; unchanged when it is blank */
    public Mono<MarketOrder> apply(MarketOrder order, String promoCode, ServiceType serviceType) {
        if (promoCode == null || promoCode.isBlank()) {
            return Mono.just(order);
        }
        String code = promoCode.strip();
        return campaigns.findByPromoCode(code, order.getTenantId())
                .switchIfEmpty(Mono.error(new InvalidPromoCodeException("Unknown promo code: " + code)))
                .flatMap(campaign -> {
                    if (!campaign.canBeUsed()) {
                        return Mono.<MarketOrder>error(new InvalidPromoCodeException(
                                "The promo code " + code + " is not active or has no use left."));
                    }
                    if (!campaign.covers(order.getProviderId(), order.getListingId(), serviceType)) {
                        return Mono.<MarketOrder>error(new InvalidPromoCodeException(
                                "The promo code " + code + " does not cover this order."));
                    }
                    Money total = order.getPricing().total();
                    long discount = total.amount() - campaign.computeDiscount(total).amount();
                    if (discount <= 0) {
                        return Mono.<MarketOrder>error(new InvalidPromoCodeException(
                                "The promo code " + code + " gives no discount on this order (minimum order not reached)."));
                    }
                    return campaigns.consumeUsage(campaign.getId(), order.getClientId(), order.getId().value())
                            .flatMap(outcome -> switch (outcome) {
                                case CONSUMED -> {
                                    order.applyCampaignDiscount(campaign.getId().value(), campaign.getPromoCode(),
                                            funding(campaign), Money.of(discount, total.currency()));
                                    yield Mono.just(order);
                                }
                                case EXHAUSTED -> Mono.<MarketOrder>error(new InvalidPromoCodeException(
                                        "The promo code " + code + " has no use left."));
                                case ALREADY_USED_BY_CLIENT -> Mono.<MarketOrder>error(new InvalidPromoCodeException(
                                        "The promo code " + code + " was already used by this client."));
                            });
                });
    }

    private static DiscountFunding funding(MarketCampaign campaign) {
        return campaign.getFundedBy() == null ? DiscountFunding.PLATFORM : campaign.getFundedBy();
    }

    /** Gives the use back when an order that was not paid is cancelled. */
    public Mono<Void> release(MarketOrder order) {
        return order.getCampaignId() == null ? Mono.empty()
                : campaigns.releaseUsage(order.getId().value()).then();
    }
}
