package com.yowyob.tiibntick.core.billing.wallet.domain.policy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Wave 4 money policies (D-361, D-367, D-373)")
class MoneyFlowPoliciesTest {

    private static BigDecimal n(String v) {
        return new BigDecimal(v);
    }

    // ── D-361 ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("variance = expected − remitted; at or below the threshold the gap is only noted")
    void varianceWithinThresholdIsNoted() {
        assertThat(CashVariancePolicy.evaluate(n("10000"), n("10000"), n("500")).kind())
                .isEqualTo(CashVariancePolicy.Kind.EXACT);
        CashVariancePolicy.Outcome edge = CashVariancePolicy.evaluate(n("10000"), n("9500"), n("500"));
        assertThat(edge.variance()).isEqualByComparingTo("500");
        assertThat(edge.kind()).isEqualTo(CashVariancePolicy.Kind.NOTED);
        assertThat(CashVariancePolicy.evaluate(n("10000"), n("10300"), n("500")).kind())
                .isEqualTo(CashVariancePolicy.Kind.NOTED);
    }

    @Test
    @DisplayName("beyond the threshold: a shortage is SHORT, an excess SURPLUS")
    void varianceBeyondThreshold() {
        CashVariancePolicy.Outcome shortage = CashVariancePolicy.evaluate(n("10000"), n("9499"), n("500"));
        assertThat(shortage.kind()).isEqualTo(CashVariancePolicy.Kind.SHORT);
        assertThat(shortage.variance()).isEqualByComparingTo("501");
        CashVariancePolicy.Outcome surplus = CashVariancePolicy.evaluate(n("10000"), n("10501"), n("500"));
        assertThat(surplus.kind()).isEqualTo(CashVariancePolicy.Kind.SURPLUS);
        assertThat(surplus.variance()).isEqualByComparingTo("-501");
    }

    // ── D-373 ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("cancellation fee: 20 % of the price, rounded to the unit, never more than the courier's part")
    void cancellationFee() {
        assertThat(CancellationFeePolicy.fee(n("5000"), n("4500"), n("20"))).isEqualByComparingTo("1000");
        assertThat(CancellationFeePolicy.fee(n("5000"), n("600"), n("20"))).isEqualByComparingTo("600");
        assertThat(CancellationFeePolicy.fee(n("1234"), n("1100"), n("20"))).isEqualByComparingTo("247");
        assertThat(CancellationFeePolicy.fee(n("5000"), n("4500"), n("0"))).isEqualByComparingTo("0");
        assertThat(CancellationFeePolicy.fee(n("5000"), null, n("20"))).isEqualByComparingTo("0");
    }

    // ── D-367 ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("agency share: 10 % of the course, never more than what the platform's levy leaves")
    void agencyShare() {
        assertThat(AgencySharePolicy.share(n("5000"), n("500"), n("10"))).isEqualByComparingTo("500");
        assertThat(AgencySharePolicy.share(n("5000"), n("4800"), n("10"))).isEqualByComparingTo("200");
        assertThat(AgencySharePolicy.share(n("5000"), n("500"), n("0"))).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("relay custody: the tariff after the grace days, the penalty for the days past the end of storage")
    void relayCustody() {
        Instant in = Instant.parse("2026-12-01T10:00:00Z");
        // kept 5 days started, grace 2 -> 3 billable days; storage ended on day 3 -> 2 late days started
        Instant out = Instant.parse("2026-12-05T11:00:00Z");
        Instant expires = Instant.parse("2026-12-03T10:00:00Z");
        RelayCustodyFeePolicy.Outcome o = RelayCustodyFeePolicy.compute(in, out, expires, n("200"), 2, n("300"));
        assertThat(o.daysKept()).isEqualTo(5);
        assertThat(o.billableDays()).isEqualTo(3);
        assertThat(o.custodyFee()).isEqualByComparingTo("600");
        assertThat(o.lateDays()).isEqualTo(3);
        assertThat(o.penalty()).isEqualByComparingTo("900");
        assertThat(o.total()).isEqualByComparingTo("1500");
    }

    @Test
    @DisplayName("relay custody: inside the grace period and the storage, nothing is owed beyond the deposit fee")
    void relayCustodyInsideGrace() {
        Instant in = Instant.parse("2026-12-01T10:00:00Z");
        RelayCustodyFeePolicy.Outcome o = RelayCustodyFeePolicy.compute(in, in.plusSeconds(3600),
                in.plusSeconds(86400L * 3), n("200"), 2, n("300"));
        assertThat(o.billableDays()).isZero();
        assertThat(o.lateDays()).isZero();
        assertThat(o.total()).isEqualByComparingTo("0");
        RelayCustodyFeePolicy.Outcome none = RelayCustodyFeePolicy.compute(in, in.plusSeconds(86400L * 9), null, null, 0,
                null);
        assertThat(none.total()).isEqualByComparingTo("0");
    }
}
