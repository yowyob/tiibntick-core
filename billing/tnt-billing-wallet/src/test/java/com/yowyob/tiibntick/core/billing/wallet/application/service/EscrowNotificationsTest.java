package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IEscrowNotificationPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos.Escrow;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.EscrowOutcomePolicy;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The payer and the courier are told what happens to the money of their delivery — once, and never at the cost of the money. */
class EscrowNotificationsTest {

    private final IKernelSettlementPort kernel = mock(IKernelSettlementPort.class);
    private final IPaymentMirrorRepository mirrors = mock(IPaymentMirrorRepository.class);
    private final ISettlementUseCase settlements = mock(ISettlementUseCase.class);
    private final IEscrowNotificationPort notifications = mock(IEscrowNotificationPort.class);

    private final UUID tenant = UUID.randomUUID();
    private final UUID delivery = UUID.randomUUID();
    private final UUID payer = UUID.randomUUID();
    private final UUID courier = UUID.randomUUID();
    private final UUID escrowId = UUID.randomUUID();
    private EscrowService service;

    @BeforeEach
    void wire() {
        service = new EscrowService(kernel, mirrors, settlements, UUID.randomUUID(), Clock.systemUTC());
        service.setNotifications(notifications);
        when(notifications.notify(any(), any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        PaymentIntent intent = new PaymentIntent(UUID.randomUUID(), tenant, delivery, null, null,
                PaymentIntent.Mode.ESCROW, new BigDecimal("2500"), "XAF", null, payer, null, courier, null, null,
                null, null, Instant.now());
        when(mirrors.findIntentByDelivery(delivery)).thenReturn(Mono.just(intent));
        when(mirrors.saveEscrow(any(), eq(false))).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(settlements.record(any())).thenReturn(Mono.empty());
    }

    private EscrowMirror held() {
        return new EscrowMirror(UUID.randomUUID(), tenant, delivery, EscrowMirror.DELIVERY, escrowId,
                EscrowMirror.Status.HELD, new BigDecimal("2500"), "XAF", null, null, Instant.now(), Instant.now());
    }

    private Escrow kernelEscrow(String status) {
        return new Escrow(escrowId, "DELIVERY", delivery, null, null, new BigDecimal("2500"), null, "XAF", status,
                null, null, null, null, null);
    }

    @Test
    void aReleaseTellsThePayerAndTheCourier() {
        when(mirrors.findEscrow(delivery, EscrowMirror.DELIVERY)).thenReturn(Mono.just(held()));
        when(kernel.releaseEscrow(escrowId)).thenReturn(Mono.just(kernelEscrow("RELEASED")));

        StepVerifier.create(service.apply(delivery, EscrowOutcomePolicy.Action.RELEASE, "delivered"))
                .expectNextCount(1).verifyComplete();

        verify(notifications).notify(IEscrowNotificationPort.Event.RELEASED, tenant, delivery, payer, courier,
                new BigDecimal("2500"), "XAF");
    }

    @Test
    void aRefundAndAFreezeAreAnnouncedToo() {
        when(mirrors.findEscrow(delivery, EscrowMirror.DELIVERY)).thenReturn(Mono.just(held()));
        when(kernel.refundEscrow(eq(escrowId), any())).thenReturn(Mono.just(kernelEscrow("REFUNDED")));
        when(kernel.freezeEscrow(eq(escrowId), any())).thenReturn(Mono.just(kernelEscrow("FROZEN")));

        StepVerifier.create(service.apply(delivery, EscrowOutcomePolicy.Action.REFUND, "dispute"))
                .expectNextCount(1).verifyComplete();
        StepVerifier.create(service.apply(delivery, EscrowOutcomePolicy.Action.FREEZE, "incident"))
                .expectNextCount(1).verifyComplete();

        verify(notifications).notify(eq(IEscrowNotificationPort.Event.REFUNDED), any(), any(), any(), any(), any(), any());
        verify(notifications).notify(eq(IEscrowNotificationPort.Event.FROZEN), any(), any(), any(), any(), any(), any());
    }

    @Test
    void anUnchangedStateIsNotAnnouncedAgain() {
        EscrowMirror alreadyReleased = new EscrowMirror(UUID.randomUUID(), tenant, delivery, EscrowMirror.DELIVERY,
                escrowId, EscrowMirror.Status.RELEASED, new BigDecimal("2500"), "XAF", null, null, Instant.now(),
                Instant.now());
        when(mirrors.findEscrow(delivery, EscrowMirror.DELIVERY)).thenReturn(Mono.just(alreadyReleased));

        StepVerifier.create(service.apply(delivery, EscrowOutcomePolicy.Action.RELEASE, "replay"))
                .expectNextCount(1).verifyComplete();

        verify(notifications, never()).notify(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void aFailingNotificationNeverFailsTheMoneyOperation() {
        when(mirrors.findEscrow(delivery, EscrowMirror.DELIVERY)).thenReturn(Mono.just(held()));
        when(kernel.releaseEscrow(escrowId)).thenReturn(Mono.just(kernelEscrow("RELEASED")));
        when(notifications.notify(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Mono.error(new IllegalStateException("kernel down")));

        StepVerifier.create(service.apply(delivery, EscrowOutcomePolicy.Action.RELEASE, "delivered"))
                .assertNext(m -> org.assertj.core.api.Assertions.assertThat(m.status())
                        .isEqualTo(EscrowMirror.Status.RELEASED))
                .verifyComplete();
    }

    @Test
    void withoutAnImplementationNothingChanges() {
        EscrowService bare = new EscrowService(kernel, mirrors, settlements, UUID.randomUUID(), Clock.systemUTC());
        when(mirrors.findEscrow(delivery, EscrowMirror.DELIVERY)).thenReturn(Mono.just(held()));
        when(kernel.releaseEscrow(escrowId)).thenReturn(Mono.just(kernelEscrow("RELEASED")));

        StepVerifier.create(bare.apply(delivery, EscrowOutcomePolicy.Action.RELEASE, "delivered"))
                .expectNextCount(1).verifyComplete();
    }
}
