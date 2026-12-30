package com.yowyob.tiibntick.core.billing.invoice.adapter.out.media;

import com.yowyob.tiibntick.core.billing.invoice.adapter.out.pdf.InvoicePdfRenderer;
import com.yowyob.tiibntick.core.billing.invoice.application.port.out.InvoicePdfPort;
import com.yowyob.tiibntick.core.billing.invoice.application.port.out.LegalProfileRepository;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.Invoice;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.LegalProfile;
import com.yowyob.tiibntick.core.media.domain.MediaFileId;
import com.yowyob.tiibntick.core.media.domain.MediaType;
import com.yowyob.tiibntick.core.media.port.inbound.IUploadMediaUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Adapter: renders the invoice PDF in the Core ({@link InvoicePdfRenderer}, D-357) and stores it through the media
 * module. The storage key is the media file id, recorded only when the PDF really exists: a failure is an error
 * (never a made-up key), so the invoice stays "PDF pending" and is generated again at the next request
 * (audit 2026-12-25, BIL-002).
 */
@Component
public class InvoicePdfAdapter implements InvoicePdfPort {

    private static final Logger log = LoggerFactory.getLogger(InvoicePdfAdapter.class);
    /** A download link never lives longer than this, whatever the caller asks. */
    static final int MAX_LINK_SECONDS = 900;

    private final IUploadMediaUseCase media;
    private LegalProfileRepository legalProfiles;

    /** Optional (D-381): the footer of the issuer's country; without it the PDF carries the generic mentions only. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setLegalProfiles(LegalProfileRepository legalProfiles) {
        this.legalProfiles = legalProfiles;
    }

    public InvoicePdfAdapter(IUploadMediaUseCase media) {
        this.media = media;
    }

    @Override
    public Mono<String> generateAndStore(Invoice invoice) {
        Mono<java.util.Optional<LegalProfile>> profile = legalProfiles == null
                ? Mono.just(java.util.Optional.empty())
                : legalProfiles.findByCountry(invoice.getCountryCode()).map(java.util.Optional::of)
                        .defaultIfEmpty(java.util.Optional.of(LegalProfile.none(invoice.getCountryCode())));
        return profile
                .flatMap(p -> Mono.fromCallable(() -> InvoicePdfRenderer.render(invoice, p.orElse(null)))
                        .subscribeOn(Schedulers.boundedElastic()))   // CPU/blocking work off the event loop
                .flatMap(bytes -> media.upload(invoice.getTenantId().toString(), null, MediaType.INVOICE_PDF,
                        "application/pdf", invoice.getNumber().value() + ".pdf", bytes, false))
                .map(file -> file.getId().getValue().toString())
                .doOnSuccess(key -> log.info("PDF stored for invoice {}: file={}", invoice.getNumber(), key));
    }

    @Override
    public Mono<String> getDownloadUrl(String storageKey, int expirySeconds) {
        return Mono.fromCallable(() -> MediaFileId.of(storageKey))
                .onErrorMap(IllegalArgumentException.class,
                        e -> new IllegalStateException("The invoice PDF reference is not a stored file: " + storageKey))
                .flatMap(id -> media.generatePresignedUrl(id, Math.min(Math.max(expirySeconds, 60), MAX_LINK_SECONDS)));
    }
}
