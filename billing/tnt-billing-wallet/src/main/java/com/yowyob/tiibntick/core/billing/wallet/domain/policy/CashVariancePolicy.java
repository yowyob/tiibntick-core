package com.yowyob.tiibntick.core.billing.wallet.domain.policy;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Cash closure (D-361, pure domain): {@code variance = expected − remitted}. Up to the threshold (inclusive) the gap is
 * only noted; above it a short remittance opens a money case and a debt in the courier's name, a surplus opens a money
 * case only (the platform owes the courier, no debt).
 */
public final class CashVariancePolicy {

    public enum Kind {
        /** Nothing missing, nothing extra. */
        EXACT,
        /** A gap, short or over, up to the threshold: noted. */
        NOTED,
        /** The courier handed over less than expected, beyond the threshold: money case + debt. */
        SHORT,
        /** The courier handed over more than expected, beyond the threshold: money case. */
        SURPLUS
    }

    public record Outcome(BigDecimal expected, BigDecimal remitted, BigDecimal variance, Kind kind) {
    }

    private CashVariancePolicy() {
    }

    public static Outcome evaluate(BigDecimal expected, BigDecimal remitted, BigDecimal threshold) {
        Objects.requireNonNull(expected, "expected");
        Objects.requireNonNull(remitted, "remitted");
        BigDecimal limit = threshold == null ? BigDecimal.ZERO : threshold.abs();
        BigDecimal variance = expected.subtract(remitted);
        Kind kind;
        if (variance.signum() == 0) {
            kind = Kind.EXACT;
        } else if (variance.abs().compareTo(limit) <= 0) {
            kind = Kind.NOTED;
        } else {
            kind = variance.signum() > 0 ? Kind.SHORT : Kind.SURPLUS;
        }
        return new Outcome(expected, remitted, variance, kind);
    }
}
