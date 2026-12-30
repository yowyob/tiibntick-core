package com.yowyob.tiibntick.core.billing.report.adapter.in.kafka;

import com.yowyob.tiibntick.core.billing.invoice.domain.model.Money;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Audit 2026-12-25, BIL-004: the event type is read from the header the publisher really writes; the VAT is not added twice. */
@DisplayName("BIL-004 — consommateur des rapports de factures")
class InvoiceEventReportConsumerTest {

    private static ConsumerRecord<String, String> recordWith(String header, String value) {
        ConsumerRecord<String, String> r = new ConsumerRecord<>("tnt.billing.invoice.events", 0, 0L, "k", "{}");
        r.headers().add(header, value.getBytes(StandardCharsets.UTF_8));
        return r;
    }

    @Test
    void thePublishersHeaderIsRead() {
        assertThat(InvoiceEventReportConsumer.eventTypeOf(recordWith("X-Yow-Event-Type", "InvoicePaid"))).isEqualTo("InvoicePaid");
        assertThat(InvoiceEventReportConsumer.eventTypeOf(
                recordWith("X-Yow-Event-Type", "com.yowyob.tiibntick.core.billing.invoice.domain.event.InvoiceCancelled")))
                .isEqualTo("InvoiceCancelled");
    }

    @Test
    void theOldHeaderStillWorksAndAMissingOneIsUnknown() {
        assertThat(InvoiceEventReportConsumer.eventTypeOf(recordWith("eventType", "InvoicePaid"))).isEqualTo("InvoicePaid");
        ConsumerRecord<String, String> none = new ConsumerRecord<>("t", 0, 0L, "k", "{}");
        assertThat(InvoiceEventReportConsumer.eventTypeOf(none)).isEqualTo("UNKNOWN");
    }

    @Test
    void theVatCarriedByTheInvoiceIsUsed() {
        Money gross = Money.of(new BigDecimal("11925"), "XAF");
        Money tax = InvoiceEventReportConsumer.taxOf(
                Map.of("totalTax", Map.of("amount", "1925", "currency", "XAF")), gross, "CM");
        assertThat(tax.amount()).isEqualByComparingTo("1925");
    }

    @Test
    void withoutItTheVatIsExtractedFromTheVatInclusiveAmountNotAddedToIt() {
        Money gross = Money.of(new BigDecimal("11925"), "XAF");
        Money tax = InvoiceEventReportConsumer.taxOf(Map.of(), gross, "CM");
        assertThat(tax.amount()).isEqualByComparingTo("1925.00");
        assertThat(gross.subtract(tax).amount()).isEqualByComparingTo("10000.00");
        assertThat(InvoiceEventReportConsumer.taxOf(Map.of(), gross, "XX").amount()).isEqualByComparingTo("0");
    }
}
