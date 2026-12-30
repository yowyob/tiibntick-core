package com.yowyob.tiibntick.core.marketback.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyScaleTest {

    @Test
    void xafHasNoDecimalsAndIsFormattedWithoutAnyFraction() {
        Money price = Money.ofXaf(15_000);
        assertThat(price.scale()).isZero();
        assertThat(price.major()).isEqualByComparingTo("15000");
        assertThat(price.formatted()).contains("15").contains("000").doesNotContain(",00").doesNotContain(".00").endsWith("XAF");
    }

    @Test
    void aCurrencyWithCentsIsStoredInCentsAndShownInItsMainUnit() {
        Money ten = Money.of(1_050, "EUR");
        assertThat(ten.scale()).isEqualTo(2);
        assertThat(ten.major()).isEqualByComparingTo("10.50");
        assertThat(Money.ofMajor(new BigDecimal("10.505"), "EUR").amount()).isEqualTo(1_051); // HALF_UP
        assertThat(Money.ofMajor(new BigDecimal("1500.4"), "XAF").amount()).isEqualTo(1_500);
    }

    @Test
    void multiplyRoundsHalfUpLikeTheBillingMoney() {
        assertThat(Money.ofXaf(1_000).multiply(0.1925).amount()).isEqualTo(193);   // 192.5 -> 193
        assertThat(Money.ofXaf(-1_000).multiply(0.1925).amount()).isEqualTo(-193); // away from zero, symmetric
        assertThat(Money.ofXaf(10_000).applyDiscount(10).amount()).isEqualTo(9_000);
    }
}
