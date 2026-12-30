package com.yowyob.tiibntick.core.marketback.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowShares;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.EscrowSharesPolicy;
import com.yowyob.tiibntick.core.marketback.domain.model.DiscountFunding;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Market commission — how a price is shared between the platform and the provider (D-372, D-360)")
class MarketCommissionPolicyTest {

    private static final BigDecimal TEN_PERCENT = new BigDecimal("0.10");

    @Test
    @DisplayName("no discount: the platform keeps 10 % of the price and the provider the rest")
    void noDiscount() {
        var split = MarketCommissionPolicy.split(10_000, 10_000, TEN_PERCENT, DiscountFunding.NONE);
        assertThat(split.platform()).isEqualTo(1_000);
        assertThat(split.provider()).isEqualTo(9_000);
    }

    @Test
    @DisplayName("a provider's promo: the commission is still computed on the price before discount (at the provider's expense)")
    void providerDiscountDoesNotReduceTheCommission() {
        var split = MarketCommissionPolicy.split(10_000, 8_000, TEN_PERCENT, DiscountFunding.PROVIDER);
        assertThat(split.platform()).isEqualTo(1_000);
        assertThat(split.provider()).isEqualTo(7_000);
    }

    @Test
    @DisplayName("a platform promo comes out of the platform's commission, never out of the provider's share")
    void platformDiscountComesOutOfTheCommission() {
        var split = MarketCommissionPolicy.split(10_000, 9_400, TEN_PERCENT, DiscountFunding.PLATFORM);
        assertThat(split.platform()).isEqualTo(400);
        assertThat(split.provider()).isEqualTo(9_000);
        // a discount larger than the commission: the platform gets nothing, the provider is not charged more
        var big = MarketCommissionPolicy.split(10_000, 8_000, TEN_PERCENT, DiscountFunding.PLATFORM);
        assertThat(big.platform()).isZero();
        assertThat(big.provider()).isEqualTo(8_000);
    }

    @Test
    @DisplayName("rounding is half-up to the unit and the provider keeps at least one unit")
    void roundingAndFloor() {
        assertThat(MarketCommissionPolicy.split(1_005, 1_005, TEN_PERCENT, DiscountFunding.NONE).platform()).isEqualTo(101);
        var tiny = MarketCommissionPolicy.split(2, 2, new BigDecimal("0.50"), DiscountFunding.NONE);
        assertThat(tiny.platform()).isEqualTo(1);
        assertThat(tiny.provider()).isEqualTo(1);
        var everything = MarketCommissionPolicy.split(100, 100, BigDecimal.ONE, DiscountFunding.NONE);
        assertThat(everything.provider()).isEqualTo(1);
        assertThat(MarketCommissionPolicy.split(100, 100, BigDecimal.ZERO, DiscountFunding.NONE).platform()).isZero();
    }

    @Test
    @DisplayName("the escrow rate reproduces exactly the platform share when the wallet splits the price")
    void theWalletSplitMatches() {
        for (long paid : new long[]{1, 2, 999, 4_500, 12_345, 250_000, 9_999_999}) {
            for (String rate : new String[]{"0", "0.05", "0.10", "0.1234", "0.5"}) {
                var split = MarketCommissionPolicy.split(paid + 700, paid, new BigDecimal(rate), DiscountFunding.PROVIDER);
                EscrowShares shares = EscrowSharesPolicy.split(BigDecimal.valueOf(paid), split.escrowRate(), List.of());
                assertThat(shares.platform()).as("platform for %s at %s", paid, rate).isEqualByComparingTo(BigDecimal.valueOf(split.platform()));
                assertThat(shares.courier()).as("provider for %s at %s", paid, rate).isEqualByComparingTo(BigDecimal.valueOf(split.provider()));
            }
        }
    }

    @Test
    @DisplayName("an empty price, a price below the paid amount and a rate outside 0..1 are refused")
    void refusals() {
        assertThatThrownBy(() -> MarketCommissionPolicy.split(100, 0, TEN_PERCENT, DiscountFunding.NONE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> MarketCommissionPolicy.split(90, 100, TEN_PERCENT, DiscountFunding.NONE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> MarketCommissionPolicy.split(100, 100, new BigDecimal("1.1"), DiscountFunding.NONE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> MarketCommissionPolicy.split(100, 100, new BigDecimal("-0.1"), DiscountFunding.NONE))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
