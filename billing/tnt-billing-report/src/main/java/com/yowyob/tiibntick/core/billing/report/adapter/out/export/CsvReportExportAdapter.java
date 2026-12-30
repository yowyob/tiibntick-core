package com.yowyob.tiibntick.core.billing.report.adapter.out.export;

import com.yowyob.tiibntick.core.billing.report.application.port.out.ReportExportPort;
import com.yowyob.tiibntick.core.billing.report.domain.model.*;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

/**
 * Adapter: exports billing reports to CSV using Apache Commons CSV.
 *
 * @author MANFOUO Braun
 */
@Component
public class CsvReportExportAdapter implements ReportExportPort {

    /** Percentage with a dot whatever the server locale is (BIL-020). */
    static String pct(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    /**
     * A text cell that a spreadsheet would read as a formula (starts with = + - @ tab or carriage return) is
     * prefixed with an apostrophe, so a name typed by a user can never run in the reader's Excel (BIL-020).
     */
    static String text(Object value) {
        if (value == null) {
            return "";
        }
        String s = String.valueOf(value);
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            return "'" + s;
        }
        return s;
    }

    @Override
    public Mono<byte[]> exportRevenueToCsv(RevenueReport report) {
        return Mono.fromCallable(() -> {
            StringWriter sw = new StringWriter();
            try (CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.builder()
                    .setHeader("Period", "TotalInvoices", "Paid", "Cancelled", "Overdue",
                            "GrossRevenue", "CollectedRevenue", "CancelledRevenue",
                            "TotalTax", "NetRevenue", "CollectionRate%", "Currency")
                    .build())) {
                printer.printRecord(
                        report.getPeriod().toString(),
                        report.getTotalInvoicesGenerated(),
                        report.getTotalInvoicesPaid(),
                        report.getTotalInvoicesCancelled(),
                        report.getTotalInvoicesOverdue(),
                        report.getGrossRevenue().amount(),
                        report.getCollectedRevenue().amount(),
                        report.getCancelledRevenue().amount(),
                        report.getTotalTaxCollected().amount(),
                        report.getNetRevenue().amount(),
                        pct(report.collectionRatePercent()),
                        report.getGrossRevenue().currency());

                // Country breakdowns
                if (!report.getCountryBreakdowns().isEmpty()) {
                    printer.println();
                    printer.printRecord("Country", "InvoiceCount", "Revenue", "Tax");
                    for (RevenueReport.CountryRevenueBreakdown bd : report.getCountryBreakdowns()) {
                        printer.printRecord(text(bd.countryCode()), bd.invoiceCount(),
                                bd.revenue().amount(), bd.taxAmount().amount());
                    }
                }
            }
            return sw.toString().getBytes(StandardCharsets.UTF_8);
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<byte[]> exportCommissionsToCsv(CommissionSummary summary) {
        return Mono.fromCallable(() -> {
            StringWriter sw = new StringWriter();
            try (CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.builder()
                    .setHeader("Period", "TotalDeliveries", "CommissionsEarned",
                            "CommissionsPaid", "CommissionsPending", "AvgRate%", "Currency")
                    .build())) {
                printer.printRecord(
                        summary.getPeriod().toString(),
                        summary.getTotalDeliveries(),
                        summary.getTotalCommissionsEarned().amount(),
                        summary.getTotalCommissionsPaid().amount(),
                        summary.getTotalCommissionsPending().amount(),
                        pct(summary.getAverageCommissionRate()),
                        summary.getTotalCommissionsEarned().currency());

                if (!summary.getActorBreakdowns().isEmpty()) {
                    printer.println();
                    printer.printRecord("ActorId", "ActorName", "ActorType",
                            "DeliveryCount", "CommissionAmount", "Rate%");
                    for (CommissionSummary.ActorCommission ac : summary.getActorBreakdowns()) {
                        printer.printRecord(text(ac.actorId()), text(ac.actorName()), text(ac.actorType()),
                                ac.deliveryCount(), ac.commissionAmount().amount(),
                                pct(ac.commissionRate()));
                    }
                }
            }
            return sw.toString().getBytes(StandardCharsets.UTF_8);
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<byte[]> exportMarginToCsv(MarginReport report) {
        return Mono.fromCallable(() -> {
            StringWriter sw = new StringWriter();
            try (CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.builder()
                    .setHeader("Period", "TotalRevenue", "TotalCosts", "GrossMargin",
                            "GrossMargin%", "PlatformFees", "NetMargin", "NetMargin%", "Currency")
                    .build())) {
                printer.printRecord(
                        report.getPeriod().toString(),
                        report.getTotalRevenue().amount(),
                        report.getTotalCosts().amount(),
                        report.getGrossMargin().amount(),
                        pct(report.getGrossMarginPercent()),
                        report.getTotalPlatformFees().amount(),
                        report.getNetMargin().amount(),
                        pct(report.getNetMarginPercent()),
                        report.getTotalRevenue().currency());
            }
            return sw.toString().getBytes(StandardCharsets.UTF_8);
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
