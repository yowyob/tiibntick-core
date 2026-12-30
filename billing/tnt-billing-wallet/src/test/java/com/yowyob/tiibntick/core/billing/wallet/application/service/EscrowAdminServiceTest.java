package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IEscrowUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelPaymentGatewayPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelWalletDto;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.EscrowOutcomePolicy.Action;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings("unchecked")
class EscrowAdminServiceTest {

    private final IEscrowUseCase escrow = mock(IEscrowUseCase.class);
    private final IPaymentMirrorRepository mirrors = mock(IPaymentMirrorRepository.class);
    private final IKernelPaymentGatewayPort kernel = mock(IKernelPaymentGatewayPort.class);
    private final ObjectProvider<IKernelPaymentGatewayPort> gateway = mock(ObjectProvider.class);
    private final IAdminActionRecorder journal = mock(IAdminActionRecorder.class);
    private final UUID delivery = UUID.randomUUID();
    private final UUID admin = UUID.randomUUID();
    private EscrowAdminService service;

    @BeforeEach
    void wire() {
        when(gateway.getIfAvailable()).thenReturn(kernel);
        when(journal.record(any())).thenReturn(Mono.empty());
        service = new EscrowAdminService(escrow, mirrors, gateway, "");
        service.setJournal(journal);
    }

    private EscrowMirror mirror(EscrowMirror.Status s) {
        return new EscrowMirror(UUID.randomUUID(), UUID.randomUUID(), delivery, EscrowMirror.DELIVERY,
                UUID.randomUUID(), s, new BigDecimal("2500"), "XAF", null, null, Instant.now(), Instant.now());
    }

    @Test
    void aHeldEscrowIsReleasedWithAReasonAndJournaled() {
        EscrowMirror held = mirror(EscrowMirror.Status.HELD);
        when(mirrors.findEscrow(delivery, EscrowMirror.DELIVERY)).thenReturn(Mono.just(held));
        when(escrow.apply(eq(delivery), eq(Action.RELEASE), any()))
                .thenReturn(Mono.just(held.with(EscrowMirror.Status.RELEASED, "ADMIN: stuck", Instant.now())));

        StepVerifier.create(service.settle(delivery, Action.RELEASE, admin, "courier delivered, app crashed"))
                .assertNext(m -> assertThat(m).containsEntry("status", "RELEASED")).verifyComplete();

        ArgumentCaptor<IAdminActionRecorder.AdminAction> a = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(a.capture());
        assertThat(a.getValue().action()).isEqualTo("ESCROW_RELEASE");
        assertThat(a.getValue().actorUserId()).isEqualTo(admin);
        assertThat(a.getValue().reason()).isEqualTo("courier delivered, app crashed");
        assertThat(a.getValue().details()).containsEntry("previousStatus", "HELD");
    }

    @Test
    void aFrozenEscrowIsThawedBeforeItIsRefunded() {
        EscrowMirror frozen = mirror(EscrowMirror.Status.FROZEN);
        when(mirrors.findEscrow(delivery, EscrowMirror.DELIVERY)).thenReturn(Mono.just(frozen));
        when(escrow.apply(eq(delivery), eq(Action.UNFREEZE), any())).thenReturn(Mono.just(mirror(EscrowMirror.Status.HELD)));
        when(escrow.apply(eq(delivery), eq(Action.REFUND), any()))
                .thenReturn(Mono.just(mirror(EscrowMirror.Status.REFUNDED)));

        StepVerifier.create(service.settle(delivery, Action.REFUND, admin, "dispute won by the payer"))
                .assertNext(m -> assertThat(m).containsEntry("status", "REFUNDED")).verifyComplete();

        InOrder order = inOrder(escrow);
        order.verify(escrow).apply(eq(delivery), eq(Action.UNFREEZE), any());
        order.verify(escrow).apply(eq(delivery), eq(Action.REFUND), any());
    }

    @Test
    void anAlreadySettledEscrowAnswers409AndMovesNothing() {
        when(mirrors.findEscrow(delivery, EscrowMirror.DELIVERY)).thenReturn(Mono.just(mirror(EscrowMirror.Status.RELEASED)));

        StepVerifier.create(service.settle(delivery, Action.REFUND, admin, "payer already refunded"))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(409))
                .verify();

        verify(escrow, never()).apply(any(), any(), any());
        verify(journal, never()).record(any());
    }

    @Test
    void aReasonIsMandatoryAndOnlyReleaseOrRefundAreAllowed() {
        StepVerifier.create(service.settle(delivery, Action.RELEASE, admin, "  "))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(400))
                .verify();
        StepVerifier.create(service.settle(delivery, Action.FREEZE, admin, "x"))
                .expectError(IllegalArgumentException.class).verify();
    }

    @Test
    void aOneWordReasonIsRefusedBeforeAnythingMoves() {
        StepVerifier.create(service.settle(delivery, Action.RELEASE, admin, "oops"))
                .expectErrorSatisfies(e -> {
                    assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(400);
                    assertThat(((WalletSettlementException) e).getCode()).isEqualTo("ADMIN_REASON_TOO_SHORT");
                })
                .verify();
        verify(escrow, never()).apply(any(), any(), any());
    }

    @Test
    void withoutTheJournalNoMoneyMoves() {
        EscrowAdminService unjournaled = new EscrowAdminService(escrow, mirrors, gateway, "");

        StepVerifier.create(unjournaled.settle(delivery, Action.RELEASE, admin, "courier delivered, app crashed"))
                .expectErrorSatisfies(e -> {
                    assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(503);
                    assertThat(((WalletSettlementException) e).getCode()).isEqualTo("ADMIN_JOURNAL_UNAVAILABLE");
                })
                .verify();
        verify(escrow, never()).apply(any(), any(), any());
        verify(mirrors, never()).findEscrow(any(), any());
    }

    @Test
    void anUnknownEscrowIs404() {
        when(mirrors.findEscrow(delivery, EscrowMirror.DELIVERY)).thenReturn(Mono.empty());
        StepVerifier.create(service.get(delivery))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(404))
                .verify();
    }

    @Test
    void theListIsPagedAndFilteredByStatus() {
        when(mirrors.listEscrows(any(), org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyLong()))
                .thenReturn(Flux.just(mirror(EscrowMirror.Status.FROZEN)));

        StepVerifier.create(service.list("frozen", 2, 1000)).assertNext(l -> assertThat(l).hasSize(1)).verifyComplete();

        verify(mirrors).listEscrows(EscrowMirror.Status.FROZEN, 100, 200L);
        StepVerifier.create(service.list("nonsense", 0, 10))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(400))
                .verify();
    }

    @Test
    void anUnsetPlatformWalletIsReportedWithTheFix() {
        StepVerifier.create(service.platformWallet()).assertNext(m -> {
            assertThat(m).containsEntry("configured", false);
            assertThat((String) m.get("hint")).contains("TNT_PAYMENTS_PLATFORM_WALLET_ID");
        }).verifyComplete();
    }

    @Test
    void aConfiguredPlatformWalletShowsItsBalanceAndANonUuidIsFlagged() {
        UUID id = UUID.randomUUID();
        when(kernel.getWallet(id)).thenReturn(Mono.just(new KernelWalletDto(id, UUID.randomUUID(), "ORGANIZATION",
                "TiiBnTick", new BigDecimal("12000"), Instant.now(), Instant.now())));
        EscrowAdminService ok = new EscrowAdminService(escrow, mirrors, gateway, id.toString());
        StepVerifier.create(ok.platformWallet()).assertNext(m -> assertThat(m).containsEntry("configured", true)
                .containsEntry("found", true).containsEntry("balance", new BigDecimal("12000"))).verifyComplete();

        EscrowAdminService bad = new EscrowAdminService(escrow, mirrors, gateway, "not-a-uuid");
        StepVerifier.create(bad.platformWallet()).assertNext(m -> assertThat(m).containsEntry("valid", false))
                .verifyComplete();

        when(kernel.getWallet(id)).thenReturn(Mono.error(new IllegalStateException("401")));
        StepVerifier.create(ok.platformWallet()).assertNext(m -> assertThat(m).containsEntry("found", false)
                .containsKey("kernelError")).verifyComplete();
    }
}
