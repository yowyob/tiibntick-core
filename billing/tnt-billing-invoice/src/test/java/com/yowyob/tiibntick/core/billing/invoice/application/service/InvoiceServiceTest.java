package com.yowyob.tiibntick.core.billing.invoice.application.service;

import com.yowyob.tiibntick.core.billing.invoice.application.port.in.command.CancelInvoiceCommand;
import com.yowyob.tiibntick.core.billing.invoice.application.port.in.command.GenerateInvoiceCommand;
import com.yowyob.tiibntick.core.billing.invoice.application.port.in.command.MarkInvoicePaidCommand;
import com.yowyob.tiibntick.core.billing.invoice.application.port.out.*;
import com.yowyob.tiibntick.core.billing.invoice.domain.exception.InvoiceNotFoundException;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.*;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.enums.InvoiceStatus;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.enums.LineItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for InvoiceService.
 *
 * @author MANFOUO Braun
 */
@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock private InvoiceRepository invoiceRepository;
    @Mock private CreditNoteRepository creditNoteRepository;
    @Mock private InvoiceEventPublisher eventPublisher;
    @Mock private InvoicePdfPort pdfPort;
    @Mock private InvoiceSequencePort sequencePort;

    private InvoiceService invoiceService;

    private final UUID TENANT_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        invoiceService = new InvoiceService(
                invoiceRepository, creditNoteRepository,
                eventPublisher, pdfPort, sequencePort);
    }

    @Test
    void generate_shouldCreateAndIssueInvoice() {
        Money unitPrice = Money.xaf(15_000);
        InvoiceLine line = InvoiceLine.of(1, "Standard delivery", 1.0,
                unitPrice, BigDecimal.ZERO, LineItemType.DELIVERY_FEE);

        GenerateInvoiceCommand command = GenerateInvoiceCommand.simple(
                TENANT_ID, "AGY001", "CM",
                "MISSION-123", null, "CLIENT-456",
                List.of(line), List.of(), "XAF", null);

        when(sequencePort.nextSequence(any(), anyInt())).thenReturn(Mono.just(1L));
        when(invoiceRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any(), any())).thenReturn(Mono.empty());
        when(pdfPort.generateAndStore(any())).thenReturn(Mono.just("invoices/TNT-FACT-AGY001-2026-000001.pdf"));

        StepVerifier.create(invoiceService.generate(command))
                .assertNext(invoice -> {
                    assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ISSUED);
                    assertThat(invoice.getNumber().value()).startsWith("TNT-FACT-AGY001-");
                    assertThat(invoice.getMissionId()).isEqualTo("MISSION-123");
                    assertThat(invoice.getNetAmount().currency()).isEqualTo("XAF");
                })
                .verifyComplete();
    }

    // ─── BIL-008 — the transaction is short: the PDF service is reached after the commit ───────────

    private static org.springframework.transaction.reactive.TransactionalOperator recording(List<String> steps) {
        return new org.springframework.transaction.reactive.TransactionalOperator() {
            @Override
            public <T> reactor.core.publisher.Flux<T> execute(
                    org.springframework.transaction.reactive.TransactionCallback<T> action) {
                throw new UnsupportedOperationException();
            }

            @Override
            public <T> Mono<T> transactional(Mono<T> mono) {
                return Mono.fromRunnable(() -> steps.add("begin")).then(mono).doOnSuccess(v -> steps.add("commit"));
            }
        };
    }

    private GenerateInvoiceCommand simpleCommand() {
        InvoiceLine line = InvoiceLine.of(1, "Standard delivery", 1.0, Money.xaf(15_000), BigDecimal.ZERO, LineItemType.DELIVERY_FEE);
        return GenerateInvoiceCommand.simple(TENANT_ID, "AGY001", "CM", "MISSION-9", null, "CLIENT-1",
                List.of(line), List.of(), "XAF", null);
    }

    @Test
    void generate_callsThePdfServiceOnlyAfterTheTransactionCommitted() {
        List<String> steps = new java.util.ArrayList<>();
        invoiceService.setTransactions(recording(steps));
        when(sequencePort.nextSequence(any(), anyInt())).thenAnswer(i -> Mono.fromSupplier(() -> { steps.add("sequence"); return 1L; }));
        when(invoiceRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any(), any())).thenAnswer(i -> Mono.fromRunnable(() -> steps.add("events")));
        when(pdfPort.generateAndStore(any())).thenAnswer(i -> Mono.fromSupplier(() -> { steps.add("pdf"); return "k.pdf"; }));

        StepVerifier.create(invoiceService.generate(simpleCommand())).expectNextCount(1).verifyComplete();

        assertThat(steps).containsExactly("begin", "sequence", "events", "commit", "pdf");
    }

    @Test
    void generate_aFailingPdfLeavesTheInvoiceIssuedAndCommitted() {
        List<String> steps = new java.util.ArrayList<>();
        invoiceService.setTransactions(recording(steps));
        when(sequencePort.nextSequence(any(), anyInt())).thenReturn(Mono.just(1L));
        when(invoiceRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any(), any())).thenReturn(Mono.empty());
        when(pdfPort.generateAndStore(any())).thenReturn(Mono.error(new IllegalStateException("pdf service down")));

        StepVerifier.create(invoiceService.generate(simpleCommand()))
                .assertNext(invoice -> assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.ISSUED))
                .verifyComplete();
        assertThat(steps).containsExactly("begin", "commit");
    }

    @Test
    void generate_aFailureOfTheEventsIsARealFailureAndNeverCommits() {
        List<String> steps = new java.util.ArrayList<>();
        invoiceService.setTransactions(recording(steps));
        when(sequencePort.nextSequence(any(), anyInt())).thenReturn(Mono.just(1L));
        when(invoiceRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(eventPublisher.publishAll(any(), any())).thenReturn(Mono.error(new IllegalStateException("outbox down")));

        StepVerifier.create(invoiceService.generate(simpleCommand())).expectError(IllegalStateException.class).verify();
        assertThat(steps).containsExactly("begin");
        verify(pdfPort, never()).generateAndStore(any());
    }

    // ─── Audit n°7 · #5 — IDOR regression: tenant-scoped lookups ──────────────
    // A request for an invoice that exists but belongs to a *different* tenant
    // must surface as "not found" (404), never leak the other tenant's data.

    @Test
    void getById_scopedToTenant_delegatesToTenantScopedRepositoryMethod() {
        UUID invoiceId = UUID.randomUUID();
        UUID otherTenant = UUID.randomUUID();
        when(invoiceRepository.findByIdAndTenantId(invoiceId, otherTenant)).thenReturn(Mono.empty());

        StepVerifier.create(invoiceService.getById(invoiceId, otherTenant))
                .expectError(InvoiceNotFoundException.class)
                .verify();

        verify(invoiceRepository).findByIdAndTenantId(invoiceId, otherTenant);
    }

    @Test
    void cancel_invoiceBelongsToAnotherTenant_isNotFound_notLeaked() {
        UUID invoiceId = UUID.randomUUID();
        UUID owningTenant = TENANT_ID;
        UUID attackerTenant = UUID.randomUUID();
        // The invoice exists (for owningTenant) but the attacker queries with their own
        // tenant id; a correct tenant-scoped WHERE clause returns empty for that tenant.
        when(invoiceRepository.findByIdAndTenantId(invoiceId, attackerTenant)).thenReturn(Mono.empty());

        CancelInvoiceCommand command = new CancelInvoiceCommand(attackerTenant, invoiceId, "not mine");

        StepVerifier.create(invoiceService.cancel(command))
                .expectError(InvoiceNotFoundException.class)
                .verify();

        verify(invoiceRepository).findByIdAndTenantId(invoiceId, attackerTenant);
        verify(invoiceRepository, never()).findById(invoiceId);
    }

    @Test
    void markPaid_invoiceBelongsToAnotherTenant_isNotFound_notLeaked() {
        UUID invoiceId = UUID.randomUUID();
        UUID attackerTenant = UUID.randomUUID();
        when(invoiceRepository.findByIdAndTenantId(invoiceId, attackerTenant)).thenReturn(Mono.empty());

        MarkInvoicePaidCommand command = new MarkInvoicePaidCommand(attackerTenant, invoiceId, "PAY-REF-1");

        StepVerifier.create(invoiceService.markPaid(command))
                .expectError(InvoiceNotFoundException.class)
                .verify();

        verify(invoiceRepository).findByIdAndTenantId(invoiceId, attackerTenant);
        verify(invoiceRepository, never()).findById(invoiceId);
    }

    @Test
    void getPdfUrl_scopedToTenant_invoiceBelongsToAnotherTenant_isNotFound() {
        UUID invoiceId = UUID.randomUUID();
        UUID attackerTenant = UUID.randomUUID();
        when(invoiceRepository.findByIdAndTenantId(invoiceId, attackerTenant)).thenReturn(Mono.empty());

        StepVerifier.create(invoiceService.getPdfUrl(invoiceId, attackerTenant))
                .expectError(InvoiceNotFoundException.class)
                .verify();

        verify(invoiceRepository).findByIdAndTenantId(invoiceId, attackerTenant);
    }

    @Test
    void issueCreditNote_invoiceBelongsToAnotherTenant_isNotFound_notLeaked() {
        UUID invoiceId = UUID.randomUUID();
        UUID attackerTenant = UUID.randomUUID();
        when(invoiceRepository.findByIdAndTenantId(invoiceId, attackerTenant)).thenReturn(Mono.empty());

        StepVerifier.create(invoiceService.issueCreditNote(attackerTenant, invoiceId, "refund", UUID.randomUUID()))
                .expectError(InvoiceNotFoundException.class)
                .verify();

        verify(invoiceRepository).findByIdAndTenantId(invoiceId, attackerTenant);
        verify(invoiceRepository, never()).findById(invoiceId);
    }

    // ─── BIL-007 / D-358 — credit notes ───────────────────────────────────────

    private Invoice invoiceIn(InvoiceStatus status) {
        InvoiceLine line = InvoiceLine.of(1, "Standard delivery", 1.0, Money.xaf(15_000), BigDecimal.ZERO,
                LineItemType.DELIVERY_FEE);
        Invoice issued = Invoice.create(InvoiceNumber.generate("AGY001", 2026, 1), TENANT_ID, "AGY001", "CM",
                "MISSION-1", null, "CLIENT-1", List.of(line), List.of(), "XAF").issue(null);
        return status == InvoiceStatus.PAID ? issued.markPaid("PAY-1") : issued;
    }

    @Test
    void creditNote_ofAPaidInvoice_isNumbered_creditsTheInvoice_andIsJournalled() {
        Invoice paid = invoiceIn(InvoiceStatus.PAID);
        UUID admin = UUID.randomUUID();
        var journal = org.mockito.Mockito.mock(com.yowyob.tiibntick.common.audit.IAdminActionRecorder.class);
        when(journal.recordRequired(any())).thenReturn(Mono.empty());
        invoiceService.setJournal(journal);
        when(invoiceRepository.findByIdAndTenantId(paid.getId(), TENANT_ID)).thenReturn(Mono.just(paid));
        when(sequencePort.nextCreditNoteSequence(any(), anyInt())).thenReturn(Mono.just(7L));
        when(creditNoteRepository.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(invoiceRepository.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(eventPublisher.publishAll(any(), any())).thenReturn(Mono.empty());

        StepVerifier.create(invoiceService.issueCreditNote(TENANT_ID, paid.getId(), "  goods lost  ", admin))
                .assertNext(n -> {
                    assertThat(n.getNumber()).matches("AV-\\d{4}-000007");
                    assertThat(n.getAmount()).isEqualTo(paid.getNetAmount());
                    assertThat(n.getReason()).isEqualTo("goods lost");
                    assertThat(n.getIssuedBy()).isEqualTo(admin);
                }).verifyComplete();

        var saved = org.mockito.ArgumentCaptor.forClass(Invoice.class);
        verify(invoiceRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(InvoiceStatus.CREDITED);
        assertThat(saved.getValue().getCreditNoteRef()).startsWith("AV-");
        verify(eventPublisher).publishAll(org.mockito.ArgumentMatchers.argThat(l -> l.size() == 1
                && l.get(0) instanceof com.yowyob.tiibntick.core.billing.invoice.domain.event.InvoiceCredited), any());
        verify(journal).recordRequired(any());
    }

    /** D-378: the journal cannot be written, so the credit note fails with a 503 and the invoice is not changed. */
    @Test
    void creditNote_whenTheJournalCannotBeWritten_failsWith503_andChangesNothing() {
        Invoice paid = invoiceIn(InvoiceStatus.PAID);
        var journal = org.mockito.Mockito.mock(com.yowyob.tiibntick.common.audit.IAdminActionRecorder.class);
        when(journal.recordRequired(any())).thenReturn(Mono.error(
                new com.yowyob.tiibntick.common.audit.IAdminActionRecorder.JournalUnavailableException(
                        new IllegalStateException("db down"))));
        invoiceService.setJournal(journal);
        when(invoiceRepository.findByIdAndTenantId(paid.getId(), TENANT_ID)).thenReturn(Mono.just(paid));
        when(sequencePort.nextCreditNoteSequence(any(), anyInt())).thenReturn(Mono.just(9L));
        when(creditNoteRepository.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));

        StepVerifier.create(invoiceService.issueCreditNote(TENANT_ID, paid.getId(), "goods lost", UUID.randomUUID()))
                .expectErrorSatisfies(e -> assertThat(((org.springframework.web.server.ResponseStatusException) e)
                        .getStatusCode().value()).isEqualTo(503))
                .verify();
        verify(invoiceRepository, never()).save(any());
        verify(eventPublisher, never()).publishAll(any(), any());
    }

    @Test
    void creditNote_ofAnInvoiceNotPaid_orAlreadyCredited_isRefused() {
        Invoice issued = invoiceIn(InvoiceStatus.ISSUED);
        when(invoiceRepository.findByIdAndTenantId(issued.getId(), TENANT_ID)).thenReturn(Mono.just(issued));
        StepVerifier.create(invoiceService.issueCreditNote(TENANT_ID, issued.getId(), "why", UUID.randomUUID()))
                .expectError(com.yowyob.tiibntick.core.billing.invoice.domain.exception.InvoiceStateException.class)
                .verify();

        Invoice credited = invoiceIn(InvoiceStatus.PAID).credited("AV-2026-000001", "first");
        when(invoiceRepository.findByIdAndTenantId(credited.getId(), TENANT_ID)).thenReturn(Mono.just(credited));
        StepVerifier.create(invoiceService.issueCreditNote(TENANT_ID, credited.getId(), "again", UUID.randomUUID()))
                .expectError(com.yowyob.tiibntick.core.billing.invoice.domain.exception.InvoiceStateException.class)
                .verify();
        verify(creditNoteRepository, never()).save(any());
    }

    @Test
    void creditNote_withoutReason_isRefused_andARaceOnTheUniqueIndexIsAConflict() {
        StepVerifier.create(invoiceService.issueCreditNote(TENANT_ID, UUID.randomUUID(), "   ", UUID.randomUUID()))
                .expectError(IllegalArgumentException.class).verify();

        Invoice paid = invoiceIn(InvoiceStatus.PAID);
        when(invoiceRepository.findByIdAndTenantId(paid.getId(), TENANT_ID)).thenReturn(Mono.just(paid));
        when(sequencePort.nextCreditNoteSequence(any(), anyInt())).thenReturn(Mono.just(8L));
        when(creditNoteRepository.save(any())).thenReturn(Mono.error(new org.springframework.dao.DuplicateKeyException("dup")));
        StepVerifier.create(invoiceService.issueCreditNote(TENANT_ID, paid.getId(), "why", UUID.randomUUID()))
                .expectError(com.yowyob.tiibntick.core.billing.invoice.domain.exception.InvoiceStateException.class)
                .verify();
        verify(invoiceRepository, never()).save(any());
    }
}
