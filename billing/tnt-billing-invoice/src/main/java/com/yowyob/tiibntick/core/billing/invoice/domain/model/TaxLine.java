package com.yowyob.tiibntick.core.billing.invoice.domain.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Value Object: TaxLine.
 *
 * <p>Represents a tax component on an invoice.
 * Supports multi-country VAT rates:
 * <ul>
 *   <li>Cameroon (CM): 19.25% TVA</li>
 *   <li>Nigeria  (NG): 7.5%  VAT</li>
 *   <li>Kenya    (KE): 16%   VAT</li>
 * </ul>
 * </p>
 *
 * @author MANFOUO Braun
 */
public record TaxLine(
        String taxName,
        String taxCode,
        BigDecimal ratePercent,
        Money taxableBase,
        Money taxAmount,
        String countryCode
) {
    public TaxLine {
        Objects.requireNonNull(taxName, "taxName is required");
        Objects.requireNonNull(taxCode, "taxCode is required");
        Objects.requireNonNull(ratePercent, "ratePercent is required");
        Objects.requireNonNull(taxableBase, "taxableBase is required");
        Objects.requireNonNull(taxAmount, "taxAmount is required");
        Objects.requireNonNull(countryCode, "countryCode is required");
    }

    // ─── Country-specific factory methods ────────────────────────────────────

    /** No VAT: the issuer is not liable to it (audit 2026-12-25, BIL-003). */
    public static TaxLine exempt(String countryCode, Money taxableBase) {
        return new TaxLine("Non assujetti à la TVA", "EXEMPT", BigDecimal.ZERO, taxableBase,
                Money.zero(taxableBase.currency()), countryCode == null ? "CM" : countryCode);
    }

    /**
     * Cameroon TVA: 19.25%
     */
    public static TaxLine vatCameroon(Money taxableBase) {
        BigDecimal rate = new BigDecimal("19.25");
        return new TaxLine("TVA Cameroun", "CM-TVA-1925", rate,
                taxableBase, taxableBase.percentage(rate), "CM");
    }

    /**
     * Nigeria VAT: 7.5%
     */
    public static TaxLine vatNigeria(Money taxableBase) {
        BigDecimal rate = new BigDecimal("7.5");
        return new TaxLine("Nigeria VAT", "NG-VAT-750", rate,
                taxableBase, taxableBase.percentage(rate), "NG");
    }

    /**
     * Kenya VAT: 16%
     */
    public static TaxLine vatKenya(Money taxableBase) {
        BigDecimal rate = new BigDecimal("16.0");
        return new TaxLine("Kenya VAT", "KE-VAT-1600", rate,
                taxableBase, taxableBase.percentage(rate), "KE");
    }

    /**
     * Creates an appropriate TaxLine for a given country code.
     *
     * @param countryCode ISO 3166-1 alpha-2 code
     * @param taxableBase the taxable base amount
     * @return the TaxLine for that country, or a zero-rate line if unknown
     */
    public static TaxLine forCountry(String countryCode, Money taxableBase) {
        return switch (countryCode.toUpperCase()) {
            case "CM" -> vatCameroon(taxableBase);
            case "NG" -> vatNigeria(taxableBase);
            case "KE" -> vatKenya(taxableBase);
            default   -> new TaxLine("VAT", "UNKNOWN-VAT", BigDecimal.ZERO,
                    taxableBase, Money.zero(taxableBase.currency()), countryCode);
        };
    }

    /** The VAT of the country's legal profile on {@code taxableBase} (D-381); a profile without VAT adds none. */
    public static TaxLine of(LegalProfile profile, Money taxableBase) {
        BigDecimal rate = profile.vatRatePercent();
        return new TaxLine(profile.vatName(), profile.vatCode(), rate, taxableBase,
                rate.signum() == 0 ? Money.zero(taxableBase.currency()) : taxableBase.percentage(rate),
                profile.countryCode());
    }

    /** As {@link #includedIn(String, Money)} with the rate of the country's legal profile (D-381). */
    public static TaxLine includedIn(LegalProfile profile, Money gross) {
        TaxLine rated = of(profile, gross);
        BigDecimal rate = rated.ratePercent();
        if (rate.signum() == 0) {
            return rated;
        }
        Money tax = Money.of(gross.amount().multiply(rate)
                .divide(rate.add(BigDecimal.valueOf(100)), 2, java.math.RoundingMode.HALF_UP), gross.currency());
        return new TaxLine(rated.taxName(), rated.taxCode(), rate, gross.subtract(tax), tax, rated.countryCode());
    }

    /**
     * The VAT contained in an amount that already includes it (BIL-003, D-356): {@code taxAmount = gross × rate /
     * (100 + rate)} and {@code taxableBase = gross − taxAmount}, so that base + tax is exactly what was paid.
     */
    public static TaxLine includedIn(String countryCode, Money gross) {
        TaxLine rated = forCountry(countryCode, gross);
        BigDecimal rate = rated.ratePercent();
        if (rate.signum() == 0) {
            return rated;
        }
        Money tax = Money.of(gross.amount().multiply(rate)
                .divide(rate.add(BigDecimal.valueOf(100)), 2, java.math.RoundingMode.HALF_UP), gross.currency());
        return new TaxLine(rated.taxName(), rated.taxCode(), rate, gross.subtract(tax), tax, rated.countryCode());
    }
}
