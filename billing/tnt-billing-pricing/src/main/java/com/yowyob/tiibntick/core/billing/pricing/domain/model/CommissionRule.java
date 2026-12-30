package com.yowyob.tiibntick.core.billing.pricing.domain.model;

import com.yowyob.tiibntick.core.billing.pricing.domain.model.enums.CommissionAppliesTo;
import com.yowyob.tiibntick.core.billing.dsl.domain.model.Money;
import lombok.Builder;
import lombok.extern.jackson.Jacksonized;
import lombok.Value;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Value
@Jacksonized
@Builder
public class CommissionRule {

    UUID id;
    CommissionAppliesTo applyToType;
    BigDecimal platformCommissionPct;
    BigDecimal agencyCommissionPct;
    BigDecimal delivererBaseCommissionPct;
    List<BonusRule> bonusRules;

    /** A missing percentage means "no commission of this kind"; a percentage outside 0..100 is refused (BIL-022). */
    public Money computeDelivererCommission(Money sellingPrice) {
        return part(sellingPrice, delivererBaseCommissionPct, "delivererBaseCommissionPct");
    }

    public Money computePlatformFee(Money sellingPrice) {
        return part(sellingPrice, platformCommissionPct, "platformCommissionPct");
    }

    public Money computeAgencyCommission(Money sellingPrice) {
        return part(sellingPrice, agencyCommissionPct, "agencyCommissionPct");
    }

    private static Money part(Money sellingPrice, BigDecimal pct, String name) {
        if (pct == null) {
            return Money.of(BigDecimal.ZERO, sellingPrice.getCurrency().getCurrencyCode());
        }
        if (pct.signum() < 0 || pct.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException(name + " must be between 0 and 100, got " + pct);
        }
        return sellingPrice.percentage(pct);
    }

    public boolean appliesTo(CommissionAppliesTo targetType) {
        return CommissionAppliesTo.ALL.equals(applyToType) || applyToType.equals(targetType);
    }
}
