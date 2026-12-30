package com.yowyob.tiibntick.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LogMaskingTest {

    @Test
    void emailKeepsFirstLetterAndDomainOnly() {
        assertThat(LogMasking.email("awa.nkoulou@yowyob.com")).isEqualTo("a***@yowyob.com");
        assertThat(LogMasking.email("  x@y.cm ")).isEqualTo("x***@y.cm");
    }

    @Test
    void malformedOrAbsentEmailsAreNeverEchoed() {
        assertThat(LogMasking.email("not-an-address")).isEqualTo("***");
        assertThat(LogMasking.email("@domain.com")).isEqualTo("***");
        assertThat(LogMasking.email("user@")).isEqualTo("***");
        assertThat(LogMasking.email(null)).isEqualTo("-");
        assertThat(LogMasking.email(" ")).isEqualTo("-");
    }

    @Test
    void phoneKeepsFourFirstAndTwoLastCharacters() {
        assertThat(LogMasking.phone("+237 655 44 33 22")).isEqualTo("+237*******22");
        assertThat(LogMasking.phone("12345")).isEqualTo("***");
        assertThat(LogMasking.phone(null)).isEqualTo("-");
    }

    @Test
    void freeTextLogsOnlyItsLength() {
        assertThat(LogMasking.freeText("  Mme Awa 677112233 absente ")).isEqualTo("text(25 chars)");
        assertThat(LogMasking.freeText("")).isEqualTo("-");
        assertThat(LogMasking.freeText(null)).isEqualTo("-");
    }

    @Test
    void trackingCodeIsTruncated() {
        assertThat(LogMasking.trackingCode("TNT7K2M9QX")).isEqualTo("TN***");
        assertThat(LogMasking.trackingCode("AB12")).isEqualTo("***");
        assertThat(LogMasking.trackingCode(null)).isEqualTo("-");
    }

    @Test
    void scrubEmailsMasksAddressesInsideATextOnly() {
        assertThat(LogMasking.scrubEmails("{\"error\":\"user bob@acme.org exists, retry\"}"))
            .isEqualTo("{\"error\":\"user b***@acme.org exists, retry\"}");
        assertThat(LogMasking.scrubEmails("plain text")).isEqualTo("plain text");
        assertThat(LogMasking.scrubEmails(null)).isNull();
    }
}
