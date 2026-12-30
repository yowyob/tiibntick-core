package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IDebtUseCase;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.WalletDebt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** BIL-016: a debt is named or written off with a reason and a line in the immutable journal, never silently. */
@SuppressWarnings("unchecked")
class DebtAdminServiceTest {

    private final IDebtUseCase debts = mock(IDebtUseCase.class);
    private final IAdminActionRecorder journal = mock(IAdminActionRecorder.class);
    private final ObjectProvider<IAdminActionRecorder> provider = mock(ObjectProvider.class);
    private final UUID admin = UUID.randomUUID();
    private final UUID debtId = UUID.randomUUID();
    private DebtAdminService service;

    private WalletDebt debt() {
        return new WalletDebt(debtId, UUID.randomUUID(), WalletDebt.DebtorType.COURIER, UUID.randomUUID(),
                WalletDebt.Reason.DISPUTE_COMPENSATION, "DISPUTE:1", null, new BigDecimal("15000"), "XAF",
                WalletDebt.Status.CANCELLED, null, null, "WRITTEN_OFF", Instant.now(), Instant.now());
    }

    @BeforeEach
    void wire() {
        when(provider.getIfAvailable()).thenReturn(journal);
        when(journal.record(any())).thenReturn(Mono.empty());
        service = new DebtAdminService(debts, provider);
    }

    @Test
    void aWriteOffIsExplainedAndJournaled() {
        when(debts.writeOff(debtId, "debtor insolvent, court order")).thenReturn(Mono.just(debt()));

        StepVerifier.create(service.writeOff(admin, debtId, " debtor insolvent, court order "))
                .expectNextCount(1).verifyComplete();

        ArgumentCaptor<IAdminActionRecorder.AdminAction> a = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(a.capture());
        assertThat(a.getValue().action()).isEqualTo("DEBT_WRITE_OFF");
        assertThat(a.getValue().objectId()).isEqualTo(debtId.toString());
        assertThat(a.getValue().actorUserId()).isEqualTo(admin);
        assertThat(a.getValue().reason()).isEqualTo("debtor insolvent, court order");
    }

    @Test
    void assigningADebtorIsJournaledToo() {
        UUID debtor = UUID.randomUUID();
        when(debts.assign(debtId, debtor)).thenReturn(Mono.just(debt()));

        StepVerifier.create(service.assign(admin, debtId, debtor, "relay owner identified by the agency"))
                .expectNextCount(1).verifyComplete();

        ArgumentCaptor<IAdminActionRecorder.AdminAction> a = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(a.capture());
        assertThat(a.getValue().action()).isEqualTo("DEBT_ASSIGN");
        assertThat(a.getValue().details()).containsEntry("debtorId", debtor.toString());
    }

    @Test
    void aMissingOrShortReasonChangesNothing() {
        StepVerifier.create(service.writeOff(admin, debtId, null))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getCode())
                        .isEqualTo("ADMIN_REASON_REQUIRED")).verify();
        StepVerifier.create(service.writeOff(admin, debtId, "no"))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getCode())
                        .isEqualTo("ADMIN_REASON_TOO_SHORT")).verify();
        verify(debts, never()).writeOff(any(), any());
        verify(journal, never()).record(any());
    }

    @Test
    void withoutTheJournalTheDebtIsLeftAlone() {
        when(provider.getIfAvailable()).thenReturn(null);

        StepVerifier.create(service.writeOff(admin, debtId, "debtor insolvent, court order"))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(503))
                .verify();
        verify(debts, never()).writeOff(any(), any());
    }
}
