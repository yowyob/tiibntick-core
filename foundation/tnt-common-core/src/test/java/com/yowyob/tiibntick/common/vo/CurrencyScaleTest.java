package com.yowyob.tiibntick.common.vo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CurrencyScaleTest {

    @Test
    void francsHaveNoDecimals() {
        assertThat(CurrencyScale.of("XAF")).isZero();
        assertThat(CurrencyScale.of("xof")).isZero();
    }

    @Test
    void usualCurrenciesHaveTwoDecimalsAndDinarsThree() {
        assertThat(CurrencyScale.of("EUR")).isEqualTo(2);
        assertThat(CurrencyScale.of("NGN")).isEqualTo(2);
        assertThat(CurrencyScale.of("KWD")).isEqualTo(3);
    }

    @Test
    void unknownOrMissingCodesFallBackToTwo() {
        assertThat(CurrencyScale.of("ZZZ")).isEqualTo(2);
        assertThat(CurrencyScale.of((String) null)).isEqualTo(2);
        assertThat(CurrencyScale.of(" ")).isEqualTo(2);
        assertThat(CurrencyScale.of("XXX")).isEqualTo(2);
    }
}
