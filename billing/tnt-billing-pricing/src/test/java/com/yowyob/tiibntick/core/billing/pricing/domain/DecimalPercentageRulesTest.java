package com.yowyob.tiibntick.core.billing.pricing.domain;

import com.yowyob.tiibntick.core.billing.dsl.domain.model.Money;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.BonusRule;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.CommissionRule;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.LoyaltyRule;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.PlatformFeeRule;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.Promotion;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.SurchargeRule;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.enums.BonusType;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.enums.DiscountType;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.enums.FeeType;
import com.yowyob.tiibntick.core.billing.pricing.domain.model.enums.SurchargeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Audit 2026-12-25, BIL-001: a percentage typed with decimals is applied with its decimals (2.5 % was applied as 2 %,
 * 0.5 % as 0 %, 19.25 % as 19 %).
 */
@DisplayName("BIL-001 — pourcentages décimaux des règles de tarification")
class DecimalPercentageRulesTest {

    private static final Money TEN_THOUSAND = Money.of(10_000L, "XAF");

    private static void assertAmount(Money m, String expected) {
        assertThat(m.getAmount()).isEqualByComparingTo(expected);
    }

    @Test
    void platformFeeOfTwoPointFivePercent() {
        assertAmount(PlatformFeeRule.builder().feeType(FeeType.PERCENTAGE).feeValue(new BigDecimal("2.5")).build()
                .compute(TEN_THOUSAND), "250");
    }

    @Test
    void surchargeOfHalfAPercent() {
        var rule = SurchargeRule.builder().surchargeType(SurchargeType.PERCENTAGE).value(new BigDecimal("0.5")).build();
        assertAmount(rule.computeSurcharge(TEN_THOUSAND), "50");
        assertAmount(rule.apply(TEN_THOUSAND), "10050");
    }

    @Test
    void loyaltyDiscountOfSevenPointFivePercent() {
        var rule = LoyaltyRule.builder().discountPercentage(new BigDecimal("7.5")).build();
        assertAmount(rule.computeDiscount(TEN_THOUSAND), "750");
        assertAmount(rule.apply(TEN_THOUSAND), "9250");
    }

    @Test
    void promotionOfTwelvePointFivePercent() {
        var promo = Promotion.builder().discountType(DiscountType.PERCENTAGE).discountValue(new BigDecimal("12.5")).build();
        assertAmount(promo.computeDiscount(TEN_THOUSAND), "1250");
    }

    @Test
    void bonusOfOnePointFivePercent() {
        var rule = BonusRule.builder().bonusType(BonusType.PERCENTAGE).bonusValue(new BigDecimal("1.5")).build();
        assertAmount(rule.computeBonus(TEN_THOUSAND), "150");
    }

    @Test
    void commissionsKeepTheirDecimals() {
        var rule = CommissionRule.builder()
                .platformCommissionPct(new BigDecimal("2.5"))
                .agencyCommissionPct(new BigDecimal("0.5"))
                .delivererBaseCommissionPct(new BigDecimal("72.25")).build();
        assertAmount(rule.computePlatformFee(TEN_THOUSAND), "250");
        assertAmount(rule.computeAgencyCommission(TEN_THOUSAND), "50");
        assertAmount(rule.computeDelivererCommission(TEN_THOUSAND), "7225");
    }

    @Test
    void wholePercentagesDoNotChange() {
        assertAmount(PlatformFeeRule.builder().feeType(FeeType.PERCENTAGE).feeValue(BigDecimal.TEN).build()
                .compute(TEN_THOUSAND), "1000");
    }
}
