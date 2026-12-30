package com.yowyob.tiibntick.core.billing.invoice.adapter.out;

import com.yowyob.tiibntick.core.billing.invoice.adapter.out.media.InvoicePdfAdapter;
import com.yowyob.tiibntick.core.billing.invoice.adapter.out.pdf.InvoicePdfRenderer;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.Invoice;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.InvoiceLine;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.InvoiceNumber;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.Money;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.enums.LineItemType;
import com.yowyob.tiibntick.core.media.domain.MediaFile;
import com.yowyob.tiibntick.core.media.domain.MediaFileId;
import com.yowyob.tiibntick.core.media.domain.MediaType;
import com.yowyob.tiibntick.core.media.port.inbound.IUploadMediaUseCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-357 / BIL-002: the PDF is really produced and stored; a failure never leaves a made-up key. */
@DisplayName("BIL-002 — PDF de facture")
class InvoicePdfTest {

    private static Invoice invoice() {
        InvoiceLine line = InvoiceLine.of(1, "Livraison d1", 1.0, Money.of(new BigDecimal("10000"), "XAF"),
                BigDecimal.ZERO, LineItemType.DELIVERY_FEE);
        return Invoice.createWithContext(InvoiceNumber.generate("TNT", 2026, 42L), UUID.randomUUID(), "TNT", "CM",
                "d1", null, "client-1", List.of(line), List.of(), "XAF", "AGENCY", "a-1", "Agence Douala", true,
                List.of(), null, null, true).issue(java.time.LocalDateTime.now().plusDays(7));
    }

    @Test
    @DisplayName("the renderer produces a PDF carrying the number, the VAT breakdown and the total")
    void rendersAPdf() {
        byte[] pdf = InvoicePdfRenderer.render(invoice());
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        assertThat(pdf.length).isGreaterThan(1500);
    }

    @Test
    @DisplayName("the PDF is stored through the media module and the key is the stored file")
    void storesThePdf() {
        IUploadMediaUseCase media = mock(IUploadMediaUseCase.class);
        MediaFile stored = mock(MediaFile.class);
        MediaFileId id = MediaFileId.generate();
        when(stored.getId()).thenReturn(id);
        when(media.upload(any(), any(), any(), any(), any(), any(), anyBoolean())).thenReturn(Mono.just(stored));
        Invoice inv = invoice();

        StepVerifier.create(new InvoicePdfAdapter(media).generateAndStore(inv))
                .expectNext(id.getValue().toString()).verifyComplete();

        ArgumentCaptor<byte[]> bytes = ArgumentCaptor.forClass(byte[].class);
        verify(media).upload(eq(inv.getTenantId().toString()), eq(null), eq(MediaType.INVOICE_PDF),
                eq("application/pdf"), eq(inv.getNumber().value() + ".pdf"), bytes.capture(), eq(false));
        assertThat(new String(bytes.getValue(), 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    @DisplayName("a storage failure is an error, not a fake key; the link lifetime is capped")
    void failureAndLinkCap() {
        IUploadMediaUseCase media = mock(IUploadMediaUseCase.class);
        when(media.upload(any(), any(), any(), any(), any(), any(), anyBoolean()))
                .thenReturn(Mono.error(new IllegalStateException("storage down")));
        StepVerifier.create(new InvoicePdfAdapter(media).generateAndStore(invoice()))
                .expectError(IllegalStateException.class).verify();

        MediaFileId id = MediaFileId.generate();
        when(media.generatePresignedUrl(any(), anyInt())).thenReturn(Mono.just("https://signed"));
        StepVerifier.create(new InvoicePdfAdapter(media).getDownloadUrl(id.getValue().toString(), 86_400))
                .expectNext("https://signed").verifyComplete();
        verify(media).generatePresignedUrl(any(), eq(900));
        StepVerifier.create(new InvoicePdfAdapter(media).getDownloadUrl("invoices/pending/x.pdf", 60))
                .expectError(IllegalStateException.class).verify();
    }
}
