package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.auth.application.port.out.IMoneyRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.MoneyRules;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IDebtUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository.CashLine;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CashClosure;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.WalletDebt;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.CashVariancePolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("D-361 — clôture de caisse du livreur")
class CashClosureServiceTest {

    private final IMoneyBookRepository book = mock(IMoneyBookRepository.class);
    private final IDebtUseCase debts = mock(IDebtUseCase.class);
    private final IMoneyRulesPolicy policy = mock(IMoneyRulesPolicy.class);
    private final WalletExceptionService exceptions = mock(WalletExceptionService.class);
    private final Instant now = Instant.parse("2026-12-25T12:00:00Z");
    private final UUID tenant = UUID.randomUUID();
    private final UUID courier = UUID.randomUUID();
    private CashClosureService service;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        ObjectProvider<IMoneyRulesPolicy> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(policy);
        when(policy.rulesOf(any())).thenReturn(Mono.just(MoneyRules.defaults()));
        service = new CashClosureService(book, debts, provider, Clock.fixed(now, ZoneOffset.UTC));
        service.setExceptions(exceptions);
        when(exceptions.report(any(), any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(book.saveClosure(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(book.attachLines(any(), eq(courier))).thenReturn(Mono.just(2L));
    }

    private CashLine line(String kind, String amount, Instant at) {
        return new CashLine(kind, UUID.randomUUID(), tenant, UUID.randomUUID(), courier, new BigDecimal(amount), "XAF",
                at);
    }

    private void open(CashLine... lines) {
        when(book.openCashLines(courier)).thenReturn(Flux.just(lines));
    }

    @Test
    @DisplayName("a gap within the threshold is only noted: no case, no debt")
    void noted() {
        open(line("CASH", "6000", now), line("COD", "4000", now));
        StepVerifier.create(service.close(tenant, courier, new BigDecimal("9700"), null, courier))
                .assertNext(c -> {
                    assertThat(c.kind()).isEqualTo(CashVariancePolicy.Kind.NOTED);
                    assertThat(c.status()).isEqualTo(CashClosure.Status.NOTED);
                    assertThat(c.expected()).isEqualByComparingTo("10000");
                    assertThat(c.variance()).isEqualByComparingTo("300");
                    assertThat(c.linesCount()).isEqualTo(2);
                }).verifyComplete();
        verify(debts, never()).record(any());
        verify(exceptions, never()).report(any(), any(), any(), any(), any(), any(), any());
        verify(book).attachLines(any(), eq(courier));
    }

    @Test
    @DisplayName("a shortage beyond the threshold opens a money case and a debt in the courier's name")
    void shortageOpensDebt() {
        open(line("CASH", "10000", now));
        UUID debtId = UUID.randomUUID();
        when(debts.record(any())).thenAnswer(i -> {
            IDebtUseCase.NewDebt d = i.getArgument(0);
            return Mono.just(new WalletDebt(debtId, d.tenantId(), d.debtorType(), d.debtorId(), d.reason(), d.reference(),
                    d.deliveryId(), d.amount(), d.currency(), WalletDebt.Status.OPEN, null, null, null, now, now));
        });
        StepVerifier.create(service.close(tenant, courier, new BigDecimal("9000"), "short", courier))
                .assertNext(c -> {
                    assertThat(c.kind()).isEqualTo(CashVariancePolicy.Kind.SHORT);
                    assertThat(c.status()).isEqualTo(CashClosure.Status.CASE_OPENED);
                    assertThat(c.debtId()).isEqualTo(debtId);
                }).verifyComplete();
        ArgumentCaptor<IDebtUseCase.NewDebt> debt = ArgumentCaptor.forClass(IDebtUseCase.NewDebt.class);
        verify(debts).record(debt.capture());
        assertThat(debt.getValue().debtorType()).isEqualTo(WalletDebt.DebtorType.COURIER);
        assertThat(debt.getValue().debtorId()).isEqualTo(courier);
        assertThat(debt.getValue().reason()).isEqualTo(WalletDebt.Reason.CASH_VARIANCE);
        assertThat(debt.getValue().amount()).isEqualByComparingTo("1000");
        verify(exceptions).report(eq(tenant), eq(CashClosureService.CASE_VARIANCE), any(), any(), eq(new BigDecimal("1000")),
                eq("XAF"), any());
    }

    @Test
    @DisplayName("a surplus beyond the threshold opens a case but no debt")
    void surplusOpensCaseOnly() {
        open(line("CASH", "10000", now));
        StepVerifier.create(service.close(tenant, courier, new BigDecimal("11000"), null, courier))
                .assertNext(c -> assertThat(c.kind()).isEqualTo(CashVariancePolicy.Kind.SURPLUS)).verifyComplete();
        verify(debts, never()).record(any());
        verify(exceptions).report(eq(tenant), eq(CashClosureService.CASE_SURPLUS), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("the threshold is the one the administrator set")
    void adjustableThreshold() {
        open(line("CASH", "10000", now));
        when(policy.rulesOf(any())).thenReturn(Mono.just(new MoneyRules(new BigDecimal("2000"), 48,
                new BigDecimal("10"), new BigDecimal("200000"), new BigDecimal("20"), 7)));
        StepVerifier.create(service.close(tenant, courier, new BigDecimal("9000"), null, courier))
                .assertNext(c -> assertThat(c.kind()).isEqualTo(CashVariancePolicy.Kind.NOTED)).verifyComplete();
        verify(debts, never()).record(any());
    }

    @Test
    @DisplayName("nothing to close: 409; negative amount: 400")
    void refusals() {
        when(book.openCashLines(courier)).thenReturn(Flux.empty());
        StepVerifier.create(service.close(tenant, courier, BigDecimal.TEN, null, courier))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getCode())
                        .isEqualTo("NOTHING_TO_CLOSE")).verify();
        StepVerifier.create(service.close(tenant, courier, new BigDecimal("-1"), null, courier))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(400))
                .verify();
    }

    @Test
    @DisplayName("cash kept past the deadline is raised once per line to the administrator")
    void overdueAlert() {
        CashLine old = line("CASH", "5000", now.minus(Duration.ofHours(60)));
        when(book.overdueLines(any(), anyInt())).thenReturn(Flux.just(old));
        when(book.markAlerted(any(), any(), any())).thenReturn(Mono.empty());
        StepVerifier.create(service.alertOverdue()).expectNext(1).verifyComplete();
        ArgumentCaptor<Instant> before = ArgumentCaptor.forClass(Instant.class);
        verify(book).overdueLines(before.capture(), anyInt());
        assertThat(before.getValue()).isEqualTo(now.minus(Duration.ofHours(48)));
        verify(exceptions).report(any(), eq(CashClosureService.CASE_OVERDUE), eq("CASH:" + old.id()), any(), any(), any(),
                any());
        verify(book).markAlerted("CASH", old.id(), now);
    }
}
