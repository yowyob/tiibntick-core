package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.billing.invoice.application.port.in.command.GenerateInvoiceCommand;
import com.yowyob.tiibntick.core.billing.invoice.application.port.in.command.MarkInvoicePaidCommand;
import com.yowyob.tiibntick.core.billing.invoice.application.service.InvoiceService;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.InvoiceLine;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.Money;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.enums.LineItemType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** BIL-007 / D-358 on the assembled application: one numbered credit note per paid invoice, staff only. */
@DisplayName("Credit notes: paid invoice only, staff only, one per invoice, numbered, invoice becomes CREDITED")
class CreditNoteFullStackIT extends RolesFullStackITBase {

    @Autowired InvoiceService invoices;

    @Test
    void oneNumberedCreditNotePerPaidInvoice() {
        var line = InvoiceLine.of(1, "Delivery", 1.0, Money.xaf(10_000), BigDecimal.ZERO, LineItemType.DELIVERY_FEE);
        var invoice = invoices.generateAsSystem(GenerateInvoiceCommand.simple(TENANT, "AGY001", "CM",
                UUID.randomUUID().toString(), null, "CLIENT-1", List.of(line), List.of(), "XAF", null)).block(WAIT);
        String url = "/api/v1/billing/invoices/" + invoice.getId() + "/credit-note?reason=goods%20lost";
        String admin = token(ADMIN);
        String user = token(UUID.randomUUID());

        // not paid yet: refused; an ordinary account is refused before anything else
        web.post().uri(url).headers(h -> h.setBearerAuth(user)).exchange().expectStatus().isForbidden();
        web.post().uri(url).headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isEqualTo(409);

        invoices.markPaidAsSystem(new MarkInvoicePaidCommand(TENANT, invoice.getId(), "PAY-1")).block(WAIT);
        web.post().uri("/api/v1/billing/invoices/" + invoice.getId() + "/credit-note?reason=").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isBadRequest();
        web.post().uri(url).headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isCreated()
                .expectBody(MAP).value(b -> {
                    assertThat(b.get("number").toString()).matches("AV-\\d{4}-\\d{6}");
                    assertThat(b.get("status")).isEqualTo("ISSUED");
                });
        // the second one for the same invoice: conflict, nothing more is written
        web.post().uri(url).headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isEqualTo(409);

        assertThat(db.sql("SELECT count(*) AS n FROM tnt_credit_notes WHERE original_invoice_id = :i AND number IS NOT NULL")
                .bind("i", invoice.getId()).fetch().one().block(WAIT).get("n")).isEqualTo(1L);
        assertThat(db.sql("SELECT status, credit_note_ref FROM tnt_invoices WHERE id = :i").bind("i", invoice.getId())
                .fetch().one().block(WAIT)).containsEntry("status", "CREDITED");
        assertThat(db.sql("SELECT payment_ref FROM tnt_invoices WHERE id = :i").bind("i", invoice.getId())
                .fetch().one().block(WAIT)).containsEntry("payment_ref", "PAY-1");
        assertThat(db.sql("SELECT count(*) AS n FROM administration.tnt_admin_actions WHERE action = 'CREDIT_NOTE_ISSUE' "
                + "AND object_id = :i").bind("i", invoice.getId().toString()).fetch().one().block(WAIT).get("n")).isEqualTo(1L);
    }
}
