package com.yowyob.tiibntick.core.billing.report.adapter.out.export;

import com.yowyob.tiibntick.core.billing.invoice.domain.model.Money;
import com.yowyob.tiibntick.core.billing.report.domain.model.CommissionSummary;
import com.yowyob.tiibntick.core.billing.report.domain.model.ReportPeriod;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** BIL-020: a name typed by a user never runs as a formula, percentages ignore the server locale. */
class CsvReportExportAdapterTest {

    @Test
    void formulaCellsAreNeutralised() {
        assertThat(CsvReportExportAdapter.text("=HYPERLINK(\"http://x\")")).startsWith("'=");
        assertThat(CsvReportExportAdapter.text("+1")).isEqualTo("'+1");
        assertThat(CsvReportExportAdapter.text("-2")).isEqualTo("'-2");
        assertThat(CsvReportExportAdapter.text("@SUM(A1)")).isEqualTo("'@SUM(A1)");
        assertThat(CsvReportExportAdapter.text("Marie")).isEqualTo("Marie");
        assertThat(CsvReportExportAdapter.text(null)).isEmpty();
    }

    @Test
    void percentagesUseADotInEveryLocale() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.FRANCE);
            assertThat(CsvReportExportAdapter.pct(12.5)).isEqualTo("12.50");
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void exportedActorNameIsNeutralised() {
        CommissionSummary summary = CommissionSummary.of(UUID.randomUUID(), ReportPeriod.ofMonth(YearMonth.of(2026, 5)),
                1, Money.of(BigDecimal.TEN, "XAF"), Money.of(BigDecimal.ZERO, "XAF"), Money.of(BigDecimal.TEN, "XAF"),
                5.0, List.of(new CommissionSummary.ActorCommission("a1", "=cmd|' /C calc'!A0", "COURIER", 1,
                        Money.of(BigDecimal.TEN, "XAF"), 5.0)));

        String csv = new String(new CsvReportExportAdapter().exportCommissionsToCsv(summary).block(),
                StandardCharsets.UTF_8);

        assertThat(csv).contains("'=cmd").doesNotContain(",=cmd");
    }
}
