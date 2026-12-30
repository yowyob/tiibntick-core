package com.yowyob.tiibntick.core.billing.invoice.domain.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * The legal rules of invoicing in one country (D-381, audit BIL-M-006): the VAT, the label of the tax identifier and the
 * footer of the invoice. Changed by an administrator, never hard-coded. A country without a profile is invoiced without
 * VAT and the invoice says so ({@link #none(String)}).
 */
public record LegalProfile(
        String countryCode,
        String countryName,
        String taxIdLabel,
        String vatName,
        String vatCode,
        BigDecimal vatRatePercent,
        String defaultCurrency,
        String footerText,
        boolean confirmed) {

    public static final String NO_PROFILE_CODE = "NO-PROFILE";

    public LegalProfile {
        Objects.requireNonNull(countryCode, "countryCode is required");
        countryCode = countryCode.trim().toUpperCase(java.util.Locale.ROOT);
        if (countryCode.length() != 2) {
            throw new IllegalArgumentException("countryCode must be an ISO 3166-1 alpha-2 code");
        }
        Objects.requireNonNull(vatRatePercent, "vatRatePercent is required");
        if (vatRatePercent.signum() < 0 || vatRatePercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("vatRatePercent must be between 0 and 100");
        }
    }

    /** No profile for this country: no VAT is added, and the tax line carries {@link #NO_PROFILE_CODE}. */
    public static LegalProfile none(String countryCode) {
        String c = countryCode == null || countryCode.isBlank() ? "CM" : countryCode;
        return new LegalProfile(c, c, "NIU", "TVA", NO_PROFILE_CODE, BigDecimal.ZERO, "XAF", null, false);
    }

    public boolean isNone() {
        return NO_PROFILE_CODE.equals(vatCode);
    }
}
