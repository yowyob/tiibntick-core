package com.yowyob.tiibntick.core.billing.invoice.application.service;

import com.yowyob.tiibntick.core.billing.invoice.application.port.in.GenerateInvoiceUseCase;
import com.yowyob.tiibntick.core.billing.invoice.application.port.in.SystemInvoicingUseCase;
import com.yowyob.tiibntick.core.billing.invoice.application.port.in.command.*;
import com.yowyob.tiibntick.core.billing.invoice.application.port.out.*;
import com.yowyob.tiibntick.core.billing.invoice.domain.exception.InvoiceNotFoundException;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.*;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.enums.InvoiceStatus;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.UUID;

/**
 * Application service orchestrating the full invoice lifecycle.
 *
 * <p>All write operations are protected by {@link RequirePermission} AOP guards
 * sourced from {@code tnt-roles-core}, ensuring that only actors with the appropriate
 * TiiBnTick RBAC permission can execute billing operations.</p>
 *
 * <p>Permission mapping:</p>
 * <ul>
 *   <li>{@code invoice:issue} — generate a new invoice</li>
 *   <li>{@code invoice:read} — read invoice data</li>
 *   <li>{@code invoice:cancel} — cancel an issued invoice</li>
 *   <li>{@code payment:process} — mark invoice as paid</li>
 *   <li>{@code report:read} — export PDF / get download URL</li>
 * </ul>
 *
 * <p>Use-case methods that persist the aggregate and then publish its domain events are
 * {@code @Transactional} so that the invoice row and the outbox envelope/entry written by
 * {@link InvoiceEventPublisher} (Chantier C · Audit n°3 · P5) commit atomically — a business
 * save can no longer succeed while its event is silently lost.
 *
 * @author MANFOUO Braun
 */
@Service
public class InvoiceService implements GenerateInvoiceUseCase, SystemInvoicingUseCase {

    private static final Logger log = LoggerFactory.getLogger(InvoiceService.class);

    private static final int OVERDUE_CONCURRENCY = 8;

    private final InvoiceRepository invoiceRepository;
    private final CreditNoteRepository creditNoteRepository;
    private final InvoiceEventPublisher eventPublisher;
    private final InvoicePdfPort pdfPort;
    private final InvoiceSequencePort sequencePort;
    /** Optional (D-381): without it the built-in VAT rates are used. */
    private LegalProfileRepository legalProfiles;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setLegalProfiles(LegalProfileRepository legalProfiles) {
        this.legalProfiles = legalProfiles;
    }

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            CreditNoteRepository creditNoteRepository,
            InvoiceEventPublisher eventPublisher,
            InvoicePdfPort pdfPort,
            InvoiceSequencePort sequencePort) {
        this.invoiceRepository = invoiceRepository;
        this.creditNoteRepository = creditNoteRepository;
        this.eventPublisher = eventPublisher;
        this.pdfPort = pdfPort;
        this.sequencePort = sequencePort;
    }

    /**
     * Generates a new invoice from a billing command.
     *
     * <p>Sequence: generate invoice number → apply discount lines → issue → persist →
     * publish domain events → generate PDF → store PDF key.</p>
     *
     * <p>Requires permission {@code invoice:issue}.</p>
     *
     * @param command all fields needed to construct and issue the invoice
     * @return the persisted, issued Invoice with PDF storage key populated
     */
    @Override
    @RequirePermission(resource = "invoice", action = "issue")
    public Mono<Invoice> generate(GenerateInvoiceCommand command) {
        return doGenerate(command);
    }

    private org.springframework.transaction.reactive.TransactionalOperator transactions;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setTransactions(org.springframework.transaction.reactive.TransactionalOperator transactions) {
        this.transactions = transactions;
    }

    /**
     * BIL-008: the transaction is short. It holds the number from the tenant's sequence (a row lock per tenant and
     * year), the invoice and its events, and nothing else; the PDF service, a network call, is reached after the
     * commit, so a slow PDF service no longer serialises the tenant's invoices nor keeps the sequence row locked.
     */
    private Mono<Invoice> doGenerate(GenerateInvoiceCommand command) {
        Mono<Invoice> persisted = persistInvoice(command);
        if (transactions != null) {
            persisted = persisted.as(transactions::transactional);
        }
        return persisted.flatMap(this::attachPdf);
    }

    /** Sequence number, invoice and events: the part that must be atomic. */
    private Mono<Invoice> persistInvoice(GenerateInvoiceCommand command) {
        int year = Year.now().getValue();
        return profileOf(command.countryCode())
                .flatMap(profile -> sequencePort.nextSequence(command.tenantId(), year)
                .flatMap(seq -> {
                    InvoiceNumber number = InvoiceNumber.generate(command.tenantCode(), year, seq);
                    Invoice draft = Invoice.createWithContext(
                            number, command.tenantId(), command.tenantCode(), command.countryCode(),
                            command.deliveryId(), command.salesOrderId(), command.clientId(),
                            command.lines(), command.discounts(), command.currency(),
                            command.issuerOrgType(), command.issuerOrgId(), command.issuerTradeName(),
                            command.vatApplicable(), command.surchargeLines(),
                            command.isFromTemplate(), command.appliedTemplateName(),
                            Boolean.TRUE.equals(command.pricesIncludeVat()),
                            profile.orElse(null));
                    Invoice issued = draft.issue(command.dueAt());
                    return invoiceRepository.save(issued)
                            // a failure of the save or of the events is a real failure (BIL-008)
                            .flatMap(saved -> eventPublisher.publishAll(saved.collectAndClearEvents(), saved.getTenantId())
                                    .thenReturn(saved));
                }));
    }

    /**
     * Only the PDF may fail without failing the invoice: it is left pending and generated again at the next request.
     */
    private Mono<Invoice> attachPdf(Invoice saved) {
        return Mono.defer(() -> pdfPort.generateAndStore(saved)
                        .flatMap(pdfKey -> invoiceRepository.save(saved.withPdfStorageKey(pdfKey)))
                        .onErrorResume(pdfErr -> {
                            log.warn("PDF generation failed for {}, left pending: {}", saved.getNumber(), pdfErr.getMessage());
                            return Mono.just(saved);
                        }))
                .doOnSuccess(inv -> log.info("Invoice generated: {}", saved.getNumber()));
    }

    /**
     * The legal profile of the issuer's country (D-381): empty when no repository is wired (built-in rates), a
     * {@link LegalProfile#none} (no VAT, signalled) when the country has no profile.
     */
    private Mono<java.util.Optional<LegalProfile>> profileOf(String countryCode) {
        if (legalProfiles == null) {
            return Mono.just(java.util.Optional.empty());
        }
        return legalProfiles.findByCountry(countryCode)
                .map(java.util.Optional::of)
                .switchIfEmpty(Mono.fromSupplier(() -> {
                    log.warn("No legal profile for country {}: the invoice carries no VAT", countryCode);
                    return java.util.Optional.of(LegalProfile.none(countryCode));
                }));
    }

    /**
     * Retrieves an invoice by its UUID, scoped to the caller's tenant.
     * Requires permission {@code invoice:read}.
     *
     * @param invoiceId the invoice UUID
     * @param tenantId  the tenant the invoice must belong to
     * @return the matching Invoice or an error if not found (including cross-tenant access)
     */
    @RequirePermission(resource = "invoice", action = "read")
    public Mono<Invoice> getById(UUID invoiceId, UUID tenantId) {
        return invoiceRepository.findByIdAndTenantId(invoiceId, tenantId)
                .switchIfEmpty(Mono.error(new InvoiceNotFoundException(invoiceId)));
    }

    /**
     * Retrieves an invoice by its business number (e.g. TNT-FACT-AGCY-2026-000042).
     * Requires permission {@code invoice:read}.
     *
     * @param invoiceNumber the formatted invoice number string
     * @return the matching Invoice or an error if not found
     */
    @RequirePermission(resource = "invoice", action = "read")
    public Mono<Invoice> getByNumber(String invoiceNumber) {
        return invoiceRepository.findByNumber(invoiceNumber)
                .switchIfEmpty(Mono.error(new InvoiceNotFoundException(invoiceNumber)));
    }

    /** Same as {@link #getByNumber(String)} but only inside {@code tenantId} (not found otherwise). */
    @RequirePermission(resource = "invoice", action = "read")
    public Mono<Invoice> getByNumber(String invoiceNumber, UUID tenantId) {
        return invoiceRepository.findByNumber(invoiceNumber)
                .filter(inv -> tenantId.equals(inv.getTenantId()))
                .switchIfEmpty(Mono.error(new InvoiceNotFoundException(invoiceNumber)));
    }

    /** Same as {@link #listByDeliveryId(String)} but only inside {@code tenantId}. */
    @RequirePermission(resource = "invoice", action = "read")
    public Flux<Invoice> listByDeliveryId(String missionId, UUID tenantId) {
        return invoiceRepository.findByDeliveryId(missionId).filter(inv -> tenantId.equals(inv.getTenantId()));
    }

    /** Invoices issued by {@code issuerOrgId} (an organisation or a driver) inside {@code tenantId}. */
    @RequirePermission(resource = "invoice", action = "read")
    public Flux<Invoice> listByIssuerOrgId(UUID tenantId, String issuerOrgId) {
        return invoiceRepository.findByIssuerOrgId(tenantId, issuerOrgId);
    }

    /**
     * Lists all invoices for a client within a tenant.
     * Requires permission {@code invoice:read}.
     *
     * @param tenantId the tenant context
     * @param clientId the client whose invoices to list
     * @return a Flux of matching invoices
     */
    @RequirePermission(resource = "invoice", action = "read")
    public Flux<Invoice> listByClientId(UUID tenantId, String clientId) {
        return invoiceRepository.findByClientId(tenantId, clientId);
    }

    /**
     * Lists all invoices linked to a specific mission.
     * Requires permission {@code invoice:read}.
     *
     * @param missionId the mission ID
     * @return a Flux of matching invoices
     */
    @RequirePermission(resource = "invoice", action = "read")
    public Flux<Invoice> listByDeliveryId(String missionId) {
        return invoiceRepository.findByDeliveryId(missionId);
    }

    /**
     * Cancels an issued invoice and publishes a cancellation event.
     * Requires permission {@code invoice:cancel}.
     *
     * @param command cancel command with invoice ID and reason
     * @return the cancelled Invoice
     */
    @Transactional
    @RequirePermission(resource = "invoice", action = "cancel")
    public Mono<Invoice> cancel(CancelInvoiceCommand command) {
        return invoiceRepository.findByIdAndTenantId(command.invoiceId(), command.tenantId())
                .switchIfEmpty(Mono.error(new InvoiceNotFoundException(command.invoiceId())))
                .flatMap(invoice -> {
                    Invoice cancelled = invoice.cancel(command.reason());
                    return invoiceRepository.save(cancelled)
                            .flatMap(saved -> {
                                var events = saved.collectAndClearEvents();
                                return eventPublisher.publishAll(events, saved.getTenantId()).thenReturn(saved);
                            });
                });
    }

    /**
     * Marks an invoice as paid and records the payment reference.
     * Requires permission {@code payment:process}.
     *
     * @param command mark-paid command with invoice ID and payment reference
     * @return the updated Invoice in PAID status
     */
    @Transactional
    @RequirePermission(resource = "payment", action = "process")
    public Mono<Invoice> markPaid(MarkInvoicePaidCommand command) {
        return doMarkPaid(command);
    }

    private Mono<Invoice> doMarkPaid(MarkInvoicePaidCommand command) {
        return invoiceRepository.findByIdAndTenantId(command.invoiceId(), command.tenantId())
                .switchIfEmpty(Mono.error(new InvoiceNotFoundException(command.invoiceId())))
                .flatMap(invoice -> {
                    Money amountPaid = command.amountPaid() == null ? null
                            : Money.of(command.amountPaid(), invoice.getNetAmount().currency());
                    Invoice paid = invoice.markPaid(command.paymentRef(), amountPaid);
                    return invoiceRepository.save(paid)
                            .flatMap(saved -> {
                                var events = saved.collectAndClearEvents();
                                return eventPublisher.publishAll(events, saved.getTenantId()).thenReturn(saved);
                            });
                });
    }

    /**
     * Returns a pre-signed download URL for the invoice PDF, scoped to the caller's tenant.
     * Requires permission {@code invoice:read} (it used to require {@code report:read}, an analytics
     * permission that neither clients nor drivers hold, so they could never download their own invoice;
     * who may see <em>which</em> invoice is decided by the controller's access policy).
     *
     * @param invoiceId the invoice UUID
     * @param tenantId  the tenant the invoice must belong to
     * @return a Mono emitting the pre-signed URL (valid for 1 hour)
     */
    @RequirePermission(resource = "invoice", action = "read")
    public Mono<String> getPdfUrl(UUID invoiceId, UUID tenantId) {
        return invoiceRepository.findByIdAndTenantId(invoiceId, tenantId)
                .switchIfEmpty(Mono.error(new InvoiceNotFoundException(invoiceId)))
                .flatMap(this::resolvePdfUrl);
    }

    private Mono<String> resolvePdfUrl(Invoice invoice) {
        // keys "invoices/pending/…" were written by the old adapter when the PDF had not been produced: regenerate
        if (invoice.getPdfStorageKey() != null && !invoice.getPdfStorageKey().startsWith("invoices/pending/")) {
            return pdfPort.getDownloadUrl(invoice.getPdfStorageKey(), 3600);
        }
        return pdfPort.generateAndStore(invoice)
                .flatMap(key -> invoiceRepository.save(invoice.withPdfStorageKey(key))
                        .then(pdfPort.getDownloadUrl(key, 3600)));
    }

    /**
     * Scheduled operation — marks overdue invoices (past due date and unpaid).
     * This method is called from the scheduler and does not require a user permission check.
     *
     * @return the count of invoices marked overdue
     */
    public Mono<Long> markOverdueInvoices() {
        LocalDateTime now = LocalDateTime.now();
        return invoiceRepository.findOverdue(now)
                .flatMap(invoice -> invoiceRepository.save(invoice.markOverdue())
                        .doOnSuccess(inv -> log.info("Marked overdue: {}", inv.getNumber()))
                        // one invoice that cannot be saved does not stop the others
                        .onErrorResume(e -> {
                            log.error("INVOICE_OVERDUE_NOT_MARKED invoice={}: {}", invoice.getNumber(), e.toString());
                            return Mono.empty();
                        }), OVERDUE_CONCURRENCY)
                .count()
                .doOnSuccess(count -> log.info("Marked {} invoice(s) as overdue", count));
    }

    private com.yowyob.tiibntick.common.audit.IAdminActionRecorder journal;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setJournal(com.yowyob.tiibntick.common.audit.IAdminActionRecorder journal) {
        this.journal = journal;
    }

    /**
     * Credits a PAID invoice with a credit note (decision D-358): one per invoice, for the whole net amount, with a
     * number from the tenant's own series, the invoice moving to CREDITED, an {@code InvoiceCredited} event and a line
     * in the administration journal. The reason is required. The caller must already have been checked as staff.
     * Refunding the client and the reversing accounting entry are done from the event and the money-cases list.
     */
    @Transactional
    @RequirePermission(resource = "invoice", action = "issue")
    public Mono<CreditNote> issueCreditNote(UUID tenantId, UUID invoiceId, String reason, UUID issuedBy) {
        if (reason == null || reason.isBlank()) {
            return Mono.error(new IllegalArgumentException("A credit note needs a reason"));
        }
        String why = reason.trim();
        return invoiceRepository.findByIdAndTenantId(invoiceId, tenantId)
                .switchIfEmpty(Mono.error(new InvoiceNotFoundException(invoiceId)))
                .flatMap(invoice -> {
                    if (invoice.getStatus() != InvoiceStatus.PAID) {
                        return Mono.error(new com.yowyob.tiibntick.core.billing.invoice.domain.exception.InvoiceStateException(
                                invoiceId, "issueCreditNote", invoice.getStatus()));
                    }
                    int year = Year.now().getValue();
                    return sequencePort.nextCreditNoteSequence(tenantId, year).flatMap(seq -> {
                        String number = String.format("AV-%d-%06d", year, seq);
                        CreditNote note = CreditNote.issue(invoiceId, tenantId, invoice.getNetAmount(), why, number, issuedBy);
                        Invoice credited = invoice.credited(number, why);
                        return creditNoteRepository.save(note)
                                .onErrorMap(org.springframework.dao.DuplicateKeyException.class,
                                        e -> new com.yowyob.tiibntick.core.billing.invoice.domain.exception.InvoiceStateException(
                                                invoiceId, "issueCreditNote", InvoiceStatus.CREDITED))
                                // D-378: the journal line is required and comes before the invoice changes and the event
                                // leaves; when it cannot be written the call fails (503) and the transaction rolls back
                                .flatMap(saved -> recordInJournal(saved, issuedBy)
                                        .then(Mono.defer(() -> invoiceRepository.save(credited)))
                                        .flatMap(inv -> eventPublisher.publishAll(inv.collectAndClearEvents(), tenantId))
                                        .thenReturn(saved));
                    });
                });
    }

    private Mono<Void> recordInJournal(CreditNote note, UUID issuedBy) {
        if (journal == null || issuedBy == null) return Mono.empty();
        return journal.recordRequired(new com.yowyob.tiibntick.common.audit.IAdminActionRecorder.AdminAction(
                issuedBy, "CREDIT_NOTE_ISSUE", "INVOICE", note.getOriginalInvoiceId().toString(), note.getTenantId(),
                note.getReason(), java.util.Map.of("creditNote", String.valueOf(note.getNumber()),
                        "amount", note.getAmount().amount().toPlainString(), "currency", note.getAmount().currency())));
    }

    // ── trusted in-process callers (no user security context) ─────────────────

    @Override
    public Mono<Invoice> generateAsSystem(GenerateInvoiceCommand command) {
        return doGenerate(command);
    }

    @Override
    @Transactional
    public Mono<Invoice> markPaidAsSystem(MarkInvoicePaidCommand command) {
        return doMarkPaid(command);
    }

    @Override
    public Mono<Invoice> generateOnceAsSystem(GenerateInvoiceCommand command) {
        return invoiceRepository.findByDeliveryId(command.deliveryId())
                .filter(inv -> command.tenantId().equals(inv.getTenantId()))
                .next()
                .switchIfEmpty(Mono.defer(() -> generateOrReadTheWinner(command)));
    }

    /**
     * Two producers (Kafka consumer, payment flow) can issue the delivery's invoice at once: the unique index lets
     * one win, the other reads the winner's invoice (BIL-009).
     */
    private Mono<Invoice> generateOrReadTheWinner(GenerateInvoiceCommand command) {
        return doGenerate(command)
                .onErrorResume(org.springframework.dao.DuplicateKeyException.class,
                        e -> invoiceRepository.findByDeliveryId(command.deliveryId())
                                .filter(inv -> command.tenantId().equals(inv.getTenantId()))
                                .next()
                                .switchIfEmpty(Mono.error(e)));
    }

    @Override
    public Mono<Invoice> issuePaidInvoiceAsSystem(GenerateInvoiceCommand command, String paymentRef) {
        return invoiceRepository.findByDeliveryId(command.deliveryId())
                .filter(inv -> command.tenantId().equals(inv.getTenantId()))
                .next()
                .switchIfEmpty(Mono.defer(() -> generateOrReadTheWinner(command)))
                .flatMap(inv -> inv.getStatus() == InvoiceStatus.PAID
                        ? Mono.just(inv)
                        : doMarkPaid(new MarkInvoicePaidCommand(inv.getTenantId(), inv.getId(), paymentRef)));
    }
}
