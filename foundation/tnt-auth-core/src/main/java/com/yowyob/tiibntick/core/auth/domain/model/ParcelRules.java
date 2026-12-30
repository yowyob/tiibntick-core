package com.yowyob.tiibntick.core.auth.domain.model;

import java.math.BigDecimal;

/**
 * What the platform administrator decides about a parcel on its way and its storage (D-315, D-341):
 * <ul>
 *   <li>the fixed fee added to the delivery price when the sender changes the recipient after the parcel was picked up
 *       (default 500 XAF);</li>
 *   <li>the two reminders sent to the recipient and the sender while the parcel waits at its destination relay, counted
 *       in days after the deposit (default 1 and 4; 0 = no reminder), besides the reminder before the end of storage.</li>
 * </ul>
 */
public record ParcelRules(BigDecimal recipientChangeFee, String currency, int firstEarlyReminderDay,
                          int secondEarlyReminderDay) {

    public static final BigDecimal DEFAULT_FEE = new BigDecimal("500");
    public static final String DEFAULT_CURRENCY = "XAF";
    public static final int DEFAULT_FIRST_REMINDER_DAY = 1;
    public static final int DEFAULT_SECOND_REMINDER_DAY = 4;
    public static final int MAX_REMINDER_DAY = 59;

    /** Rules with the default reminders. */
    public ParcelRules(BigDecimal recipientChangeFee, String currency) {
        this(recipientChangeFee, currency, DEFAULT_FIRST_REMINDER_DAY, DEFAULT_SECOND_REMINDER_DAY);
    }

    public static ParcelRules defaults() {
        return new ParcelRules(DEFAULT_FEE, DEFAULT_CURRENCY);
    }
}
