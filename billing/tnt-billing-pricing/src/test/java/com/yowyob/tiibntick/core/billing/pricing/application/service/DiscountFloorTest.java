package com.yowyob.tiibntick.core.billing.pricing.application.service;

import com.yowyob.tiibntick.core.billing.dsl.domain.model.Money;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.PricingRule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** BIL-010: a discount never exceeds the price and the price never falls under the rule's minimum (or 1). */
class DiscountFloorTest {

    @Test
    void aDiscountIsLimitedToThePrice() {
        assertThat(PricingEngineService.capAtPrice(Money.of(900L, "XAF"), Money.of(500L, "XAF")).getAmount())
                .isEqualByComparingTo("500");
        assertThat(PricingEngineService.capAtPrice(Money.of(100L, "XAF"), Money.of(500L, "XAF")).getAmount())
                .isEqualByComparingTo("100");
    }

    @Test
    void thePriceKeepsTheRuleMinimumOrOne() {
        PricingRule withMin = PricingRule.builder().minimumPrice(Money.of(800L, "XAF")).build();
        assertThat(PricingEngineService.floorAfterDiscounts(withMin, Money.of(300L, "XAF"), "XAF").getAmount())
                .isEqualByComparingTo("800");
        PricingRule noMin = PricingRule.builder().build();
        assertThat(PricingEngineService.floorAfterDiscounts(noMin, Money.of(0L, "XAF"), "XAF").getAmount())
                .isEqualByComparingTo("1");
        assertThat(PricingEngineService.floorAfterDiscounts(noMin, Money.of(2500L, "XAF"), "XAF").getAmount())
                .isEqualByComparingTo("2500");
    }
}
