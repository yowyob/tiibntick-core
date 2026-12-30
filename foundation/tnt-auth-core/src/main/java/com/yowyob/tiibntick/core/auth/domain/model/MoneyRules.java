package com.yowyob.tiibntick.core.auth.domain.model;

import java.math.BigDecimal;

/**
 * The money rules chosen by the platform administrator (decisions D-361, D-367, D-369, D-373). Amounts are in the
 * platform currency (XAF by default); percentages are between 0 and 100.
 *
 * @param cashVarianceThreshold  gap between what a courier should hand over and what he hands over, up to which the gap
 *                               is only noted; above it a money case is opened and a debt is created in his name (D-361)
 * @param cashRemitDeadlineHours how long a courier may keep collected cash before the administrator is alerted (D-361)
 * @param agencySharePercent     share of the price of a delivery done by an agency's courier that goes to the agency (D-367)
 * @param codMaxAmount           ceiling of the amount to collect on delivery for the sender (D-373)
 * @param cancellationFeePercent fee, in % of the price, when the sender cancels after the pickup; never more than what
 *                               the courier is owed (D-373)
 * @param unpaidReminderDays     age after which an unpaid settlement is raised again to the administrator (D-369)
 */
public record MoneyRules(BigDecimal cashVarianceThreshold, int cashRemitDeadlineHours, BigDecimal agencySharePercent,
                         BigDecimal codMaxAmount, BigDecimal cancellationFeePercent, int unpaidReminderDays) {

    public static final MoneyRules DEFAULT = new MoneyRules(new BigDecimal("500"), 48, new BigDecimal("10"),
            new BigDecimal("200000"), new BigDecimal("20"), 7);

    public static MoneyRules defaults() {
        return DEFAULT;
    }
}
