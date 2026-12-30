package com.yowyob.tiibntick.core.billing.invoice.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yowyob.tiibntick.core.billing.invoice.domain.model.enums.LineItemType;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** D-356 / BIL-003: the agreed price is what the client pays; the invoice total equals it, whatever the VAT status. */
@DisplayName("BIL-003 — facture sur un prix TTC")
class InvoiceVatInclusiveTest {

    private static Invoice invoice(Boolean vatApplicable, boolean inclusive, String country) {
        InvoiceLine line = InvoiceLine.of(1, "Livraison", 1.0, Money.of(new BigDecimal("10000"), "XAF"),
                BigDecimal.ZERO, LineItemType.DELIVERY_FEE);
        return Invoice.createWithContext(InvoiceNumber.generate("TNT", 2026, 1L), UUID.randomUUID(), "TNT", country,
                "m-1", null, "c-1", List.of(line), List.of(), "XAF", null, null, null, vatApplicable, List.of(),
                null, null, inclusive);
    }

    @Test
    @DisplayName("TTC and liable: VAT extracted, total = amount paid")
    void vatIsExtractedNotAdded() {
        Invoice inv = invoice(true, true, "CM");
        assertThat(inv.getNetAmount().amount()).isEqualByComparingTo("10000");
        assertThat(inv.getTotalTax().amount()).isEqualByComparingTo("1614");
        assertThat(inv.getSubtotalExTax().amount()).isEqualByComparingTo("8386");
    }

    @Test
    @DisplayName("TTC and not liable: no VAT, total = amount paid")
    void notLiable() {
        Invoice inv = invoice(false, true, "CM");
        assertThat(inv.getNetAmount().amount()).isEqualByComparingTo("10000");
        assertThat(inv.getTotalTax().amount()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("HT (legacy callers) still add the VAT; a non-liable issuer adds none")
    void legacyBehaviourKept() {
        assertThat(invoice(null, false, "CM").getNetAmount().amount()).isEqualByComparingTo("11925");
        assertThat(invoice(false, false, "CM").getNetAmount().amount()).isEqualByComparingTo("10000");
    }

    @Test
    @DisplayName("another country uses its own rate (Nigeria 7.5 %)")
    void otherCountry() {
        Invoice inv = invoice(true, true, "NG");
        assertThat(inv.getNetAmount().amount()).isEqualByComparingTo("10000");
        assertThat(inv.getTotalTax().amount()).isEqualByComparingTo("698");
    }

    @Test
    @DisplayName("BIL-015: francs carry no fraction, a euro invoice keeps its cents")
    void roundingFollowsTheCurrency() {
        Invoice xaf = invoice(true, true, "CM");
        assertThat(xaf.getTotalTax().amount().scale()).isZero();
        assertThat(xaf.getSubtotalExTax().amount().add(xaf.getTotalTax().amount())).isEqualByComparingTo("10000");

        InvoiceLine eur = InvoiceLine.of(1, "Delivery", 1.0, Money.of(new BigDecimal("100.00"), "EUR"),
                BigDecimal.ZERO, LineItemType.DELIVERY_FEE);
        assertThat(eur.lineTotal().amount().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("BIL-015: a fractional quantity is exact and the line is rounded once, to the franc")
    void fractionalQuantity() {
        InvoiceLine line = InvoiceLine.of(1, "Per kg", new BigDecimal("2.5"), Money.of(new BigDecimal("333"), "XAF"),
                new BigDecimal("19.25"), LineItemType.DELIVERY_FEE);
        assertThat(line.quantity()).isEqualByComparingTo("2.5");
        assertThat(line.lineTotal().amount()).isEqualByComparingTo("833");      // 832.5 rounded half up
        assertThat(line.lineTax().amount()).isEqualByComparingTo("160");        // 833 x 19.25 % = 160.35
    }
}
