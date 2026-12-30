package com.yowyob.tiibntick.common.vo;

import java.util.Currency;

/**
 * Number of decimals a monetary amount carries in a given currency (ISO 4217: 0 for XAF/XOF, 2 for EUR/USD/NGN/KES,
 * 3 for KWD…). One rule shared by every billing module, so that an invoice, an escrow, a settlement and a report
 * round the same amount to the same unit (audit BIL-015). A currency without a defined fraction (pseudo-currencies)
 * or an unknown code falls back to 2 decimals.
 */
public final class CurrencyScale {

    private static final int FALLBACK = 2;

    private CurrencyScale() {
    }

    public static int of(Currency currency) {
        if (currency == null) {
            return FALLBACK;
        }
        int digits = currency.getDefaultFractionDigits();
        return digits < 0 ? FALLBACK : digits;
    }

    public static int of(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            return FALLBACK;
        }
        try {
            return of(Currency.getInstance(currencyCode.trim().toUpperCase()));
        } catch (IllegalArgumentException unknownCode) {
            return FALLBACK;
        }
    }
}
