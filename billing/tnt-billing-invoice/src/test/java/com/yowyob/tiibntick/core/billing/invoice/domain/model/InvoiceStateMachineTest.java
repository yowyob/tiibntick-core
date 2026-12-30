package com.yowyob.tiibntick.core.billing.invoice.domain.model;

import com.yowyob.tiibntick.core.billing.invoice.domain.exception.InvoiceStateException;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.enums.InvoiceStatus;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.enums.LineItemType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** BIL-021: strict invoice life cycle, the payment reference and amount are checked and kept. */
@DisplayName("BIL-021 — machine d'états de la facture")
class InvoiceStateMachineTest {

    private static Invoice issued() {
        InvoiceLine line = InvoiceLine.of(1, "Livraison", 1.0, Money.of(new BigDecimal("10000"), "XAF"),
                BigDecimal.ZERO, LineItemType.DELIVERY_FEE);
        return Invoice.create(InvoiceNumber.generate("TNT", 2026, 1L), UUID.randomUUID(), "TNT", "CM", "m-1", null,
                "c-1", List.of(line), List.of(), "XAF").issue(LocalDateTime.now().plusDays(7));
    }

    @Test
    @DisplayName("the payment reference is kept on the invoice and survives later copies")
    void paymentReferenceIsKept() {
        Invoice paid = issued().markPaid("  MOMO-123 ");
        assertThat(paid.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(paid.getPaymentRef()).isEqualTo("MOMO-123");
        assertThat(paid.withPdfStorageKey("invoices/x.pdf").getPaymentRef()).isEqualTo("MOMO-123");
        assertThat(paid.credited("AV-2026-000001", "goods lost").getPaymentRef()).isEqualTo("MOMO-123");
    }

    @Test
    @DisplayName("a payment without reference is refused")
    void referenceRequired() {
        assertThatThrownBy(() -> issued().markPaid(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> issued().markPaid("  ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("an amount that is not the invoice amount is refused, the exact one is accepted")
    void amountIsChecked() {
        assertThatThrownBy(() -> issued().markPaid("P-1", Money.of(new BigDecimal("9000"), "XAF")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> issued().markPaid("P-1", Money.of(issued().getNetAmount().amount(), "EUR")))
                .isInstanceOf(IllegalArgumentException.class);
        Invoice invoice = issued();
        assertThat(invoice.markPaid("P-1", invoice.getNetAmount()).getStatus()).isEqualTo(InvoiceStatus.PAID);
    }

    @Test
    @DisplayName("a paid invoice cannot be paid or cancelled again; a credited one cannot be cancelled")
    void paidIsFinalExceptForTheCreditNote() {
        Invoice paid = issued().markPaid("P-1");
        assertThatThrownBy(() -> paid.markPaid("P-2")).isInstanceOf(InvoiceStateException.class);
        assertThatThrownBy(() -> paid.cancel("changed my mind")).isInstanceOf(InvoiceStateException.class);
        assertThatThrownBy(() -> paid.credited("AV-1", "r").cancel("late")).isInstanceOf(InvoiceStateException.class);
    }

    @Test
    @DisplayName("cancelling twice changes nothing and publishes nothing the second time")
    void reCancelIsIdempotent() {
        Invoice cancelled = issued().cancel("duplicate");
        assertThat(cancelled.getStatus()).isEqualTo(InvoiceStatus.CANCELLED);
        assertThat(cancelled.collectAndClearEvents()).hasSize(1);

        Invoice again = cancelled.cancel("duplicate again");
        assertThat(again).isSameAs(cancelled);
        assertThat(again.getCancellationReason()).isEqualTo("duplicate");
        assertThat(again.collectAndClearEvents()).isEmpty();
    }

    @Test
    @DisplayName("a cancelled invoice cannot be paid")
    void cancelledCannotBePaid() {
        assertThatThrownBy(() -> issued().cancel("x").markPaid("P-1")).isInstanceOf(InvoiceStateException.class);
    }
}
