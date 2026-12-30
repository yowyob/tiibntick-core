package com.yowyob.tiibntick.core.marketback.domain.model;

import com.yowyob.tiibntick.common.vo.CurrencyScale;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Value Object representing a monetary amount in a specific currency.
 * Amounts are stored as long, in the smallest unit the currency really has ({@link CurrencyScale}, audit BIL-015):
 * the franc for XAF/XOF (no decimals), the cent for EUR/USD/NGN/KES (two). The same rule as the billing modules,
 * so an amount of the Market and the same amount on an invoice or an escrow round to the same unit.
 *
 * @author MANFOUO Braun
 */
public record Money(long amount, String currency) {

    /** Factory method for XAF (Central African CFA franc). */
    public static Money ofXaf(long amount) {
        return new Money(amount, "XAF");
    }

    public static Money of(long amount, String currency) {
        return new Money(amount, currency);
    }

    public static Money zero(String currency) {
        return new Money(0L, currency);
    }

    public static Money zeroXaf() {
        return new Money(0L, "XAF");
    }

    public Money add(Money other) {
        assertSameCurrency(other);
        return new Money(this.amount + other.amount, this.currency);
    }

    public Money subtract(Money other) {
        assertSameCurrency(other);
        return new Money(this.amount - other.amount, this.currency);
    }

    /** Rounded HALF_UP to the smallest unit, as the billing {@code Money} does (not toward positive infinity). */
    public Money multiply(double factor) {
        return new Money(BigDecimal.valueOf(this.amount).multiply(BigDecimal.valueOf(factor))
                .setScale(0, RoundingMode.HALF_UP).longValueExact(), this.currency);
    }

    /** Number of decimals of the currency: 0 for XAF, 2 for EUR. */
    public int scale() {
        return CurrencyScale.of(currency);
    }

    /** The amount in the currency's main unit (francs, euros), with its real number of decimals. */
    public BigDecimal major() {
        return BigDecimal.valueOf(amount).movePointLeft(scale());
    }

    /** From an amount in the main unit; rounded HALF_UP to the smallest unit of the currency. */
    public static Money ofMajor(BigDecimal major, String currency) {
        return new Money(major.movePointRight(CurrencyScale.of(currency)).setScale(0, RoundingMode.HALF_UP).longValueExact(), currency);
    }

    public Money applyDiscount(double discountPercent) {
        double factor = 1.0 - (discountPercent / 100.0);
        return multiply(factor);
    }

    public boolean isGreaterThan(Money other) {
        assertSameCurrency(other);
        return this.amount > other.amount;
    }

    public boolean isLessThan(Money other) {
        assertSameCurrency(other);
        return this.amount < other.amount;
    }

    public boolean isZero() {
        return this.amount == 0;
    }

    public String formatted() {
        return String.format("%,." + scale() + "f %s", major(), currency);
    }

    private void assertSameCurrency(Money other) {
        if (!Objects.equals(this.currency, other.currency)) {
            throw new IllegalArgumentException(
                "Cannot operate on different currencies: " + this.currency + " vs " + other.currency);
        }
    }
}
