package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowShares;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.WalletSettlement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** BIL-006 / BIL-M-005: money released by the Kernel with no settlement mirror is written again, once. */
@DisplayName("BIL-006 — rapprochement des règlements non enregistrés")
class SettlementReconciliationTest {

    private final IKernelSettlementPort kernel = mock(IKernelSettlementPort.class);
    private final IPaymentMirrorRepository mirrors = mock(IPaymentMirrorRepository.class);
    private final ISettlementUseCase settlements = mock(ISettlementUseCase.class);
    private final EscrowService service =
            new EscrowService(kernel, mirrors, settlements, UUID.randomUUID(), Clock.systemUTC());

    private final UUID tenant = UUID.randomUUID();

    private EscrowMirror released(UUID delivery) {
        return new EscrowMirror(UUID.randomUUID(), tenant, delivery, EscrowMirror.DELIVERY, UUID.randomUUID(),
                EscrowMirror.Status.RELEASED, new BigDecimal("1500"), "XAF", null, null, Instant.now(), Instant.now());
    }

    @Test
    @DisplayName("only the released escrows without settlement are recorded again")
    void recordsOnlyTheMissingOnes() {
        UUID recorded = UUID.randomUUID(), lost = UUID.randomUUID();
        when(mirrors.listEscrows(eq(EscrowMirror.Status.RELEASED), anyInt(), anyLong()))
                .thenReturn(Flux.just(released(recorded), released(lost)), Flux.empty());
        when(settlements.find(tenant, "DELIVERY", recorded)).thenReturn(Mono.just(mock(WalletSettlement.class)));
        when(settlements.find(tenant, "DELIVERY", lost)).thenReturn(Mono.empty());
        PaymentIntent intent = new PaymentIntent(UUID.randomUUID(), tenant, lost, null, null,
                PaymentIntent.Mode.ESCROW, new BigDecimal("1500"), "XAF", null, UUID.randomUUID(), null,
                UUID.randomUUID(), null, null, null, null, Instant.now());
        when(mirrors.findIntentByDelivery(lost)).thenReturn(Mono.just(intent));
        when(settlements.record(any())).thenReturn(Mono.empty());

        StepVerifier.create(service.reconcileSettlements(100, 2)).expectNext(1).verifyComplete();

        verify(settlements).record(any());
        verify(settlements, never()).find(tenant, "DELIVERY", UUID.randomUUID());
    }

    @Test
    @DisplayName("nothing to do when every released escrow has its settlement")
    void nothingToDo() {
        UUID d = UUID.randomUUID();
        when(mirrors.listEscrows(eq(EscrowMirror.Status.RELEASED), anyInt(), anyLong()))
                .thenReturn(Flux.just(released(d)), Flux.empty());
        when(settlements.find(tenant, "DELIVERY", d)).thenReturn(Mono.just(mock(WalletSettlement.class)));

        StepVerifier.create(service.reconcileSettlements(100, 2)).expectNext(0).verifyComplete();

        verify(settlements, never()).record(any());
    }
}
