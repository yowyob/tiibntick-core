package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.MoneyRules;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.StatementLine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("D-369 — relevés mensuels et contrôle quotidien Core↔Kernel")
class StatementAndBoardTest {

    private final IMoneyBookRepository book = mock(IMoneyBookRepository.class);
    private final UUID party = UUID.randomUUID();

    @Test
    @DisplayName("the statement sums paid and unpaid apart; the month is UTC and must be YYYY-MM")
    void statement() {
        Instant d = Instant.parse("2026-11-10T08:00:00Z");
        when(book.statementLines(eq(party), eq(Instant.parse("2026-11-01T00:00:00Z")),
                eq(Instant.parse("2026-12-01T00:00:00Z")))).thenReturn(Flux.just(
                new StatementLine(UUID.randomUUID(), "RELAY_DEPOSIT", UUID.randomUUID(), new BigDecimal("1500"),
                        new BigDecimal("75"), "XAF", "CASH", "CASH_COLLECTED", d),
                new StatementLine(UUID.randomUUID(), "RELAY_DEPOSIT", UUID.randomUUID(), new BigDecimal("800"),
                        BigDecimal.ZERO, "XAF", "WALLET_TRANSFER", "UNPAID", d)));
        StatementService service = new StatementService(book);
        StepVerifier.create(service.statement(party, "2026-11")).assertNext(s -> {
            assertThat(s.paid()).isEqualByComparingTo("1500");
            assertThat(s.unpaid()).isEqualByComparingTo("800");
            assertThat(s.commission()).isEqualByComparingTo("75");
            String csv = StatementService.toCsv(s);
            assertThat(csv).startsWith("date,type,reference,method,status,amount,commission,currency\n");
            assertThat(csv).contains("TOTAL_PAID,,,,,1500,75,XAF").contains("TOTAL_UNPAID,,,,,800,,XAF");
        }).verifyComplete();
        StepVerifier.create(service.statement(party, "november")).expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("a CSV cell cannot start a formula and is quoted when it holds a comma")
    void csvCell() {
        assertThat(StatementService.cell("=SUM(A1)")).isEqualTo("'=SUM(A1)");
        assertThat(StatementService.cell("a,b")).isEqualTo("\"a,b\"");
        assertThat(StatementService.cell(null)).isEmpty();
    }

    @Test
    @DisplayName("the same Core/Kernel gap is reported with a stable reference; a matching object is not")
    void reconciliation() {
        IPaymentMirrorRepository mirrors = mock(IPaymentMirrorRepository.class);
        IKernelSettlementPort kernel = mock(IKernelSettlementPort.class);
        WalletExceptionService exceptions = mock(WalletExceptionService.class);
        when(exceptions.report(any(), any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        UUID tenant = UUID.randomUUID();
        UUID kHeld = UUID.randomUUID(), kOk = UUID.randomUUID();
        EscrowMirror drift = new EscrowMirror(UUID.randomUUID(), tenant, UUID.randomUUID(), "DELIVERY", kHeld,
                EscrowMirror.Status.HELD, new BigDecimal("1000"), "XAF", null, null, Instant.now(), Instant.now());
        EscrowMirror fine = new EscrowMirror(UUID.randomUUID(), tenant, UUID.randomUUID(), "DELIVERY", kOk,
                EscrowMirror.Status.HELD, new BigDecimal("2000"), "XAF", null, null, Instant.now(), Instant.now());
        when(mirrors.listEscrows(any(), anyInt(), anyLong())).thenReturn(Flux.empty());
        when(mirrors.listEscrows(eq(EscrowMirror.Status.HELD), anyInt(), eq(0L))).thenReturn(Flux.just(drift, fine));
        when(mirrors.listCashCollections(any(), anyInt(), anyLong())).thenReturn(Flux.empty());
        when(book.paidSettlementsWithoutReleasedEscrow(anyInt())).thenReturn(Flux.empty());
        when(kernel.getEscrow(kHeld)).thenReturn(Mono.just(kernelEscrow(kHeld, "RELEASED", "1000")));
        when(kernel.getEscrow(kOk)).thenReturn(Mono.just(kernelEscrow(kOk, "HELD", "2000")));
        ReconciliationService service = new ReconciliationService(mirrors, kernel, book, exceptions);
        StepVerifier.create(service.run()).assertNext(r -> {
            assertThat(r.escrowsChecked()).isEqualTo(2);
            assertThat(r.gaps()).isEqualTo(1);
        }).verifyComplete();
        verify(exceptions).report(eq(tenant), eq(ReconciliationService.CASE_ESCROW), eq(kHeld + ":HELD>RELEASED"),
                eq(drift.deliveryId()), any(), eq("XAF"), any());
        verify(exceptions, never()).report(any(), any(), eq(kOk + ":HELD>HELD"), any(), any(), any(), any());
    }

    private static KernelSettlementDtos.Escrow kernelEscrow(UUID id, String status, String amount) {
        return new KernelSettlementDtos.Escrow(id, "DELIVERY", UUID.randomUUID(), null, null, new BigDecimal(amount),
                null, "XAF", status, null, null, null, null, null);
    }

    @Test
    @DisplayName("default rules: 500 XAF, 48 h, 10 %, 200 000 XAF, 20 %, 7 days")
    void defaults() {
        MoneyRules d = MoneyRules.defaults();
        assertThat(d.cashVarianceThreshold()).isEqualByComparingTo("500");
        assertThat(d.cashRemitDeadlineHours()).isEqualTo(48);
        assertThat(d.agencySharePercent()).isEqualByComparingTo("10");
        assertThat(d.codMaxAmount()).isEqualByComparingTo("200000");
        assertThat(d.cancellationFeePercent()).isEqualByComparingTo("20");
        assertThat(d.unpaidReminderDays()).isEqualTo(7);
    }
}
