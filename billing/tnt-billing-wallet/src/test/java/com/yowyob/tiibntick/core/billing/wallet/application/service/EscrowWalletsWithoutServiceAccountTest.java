package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IEscrowUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.WalletDirectory;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos.Challenge;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelWalletDto;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * D-427 — opening a payment never asks the Kernel service account for a wallet: the payer's wallet is read with the
 * payer's own bearer, the courier's comes from the directory their own calls filled, else from the Kernel asked with
 * the caller's bearer. The Kernel service account was refused (403) on the dev platform, which blocked every payment.
 */
@DisplayName("Escrow wallets without the Kernel service account")
class EscrowWalletsWithoutServiceAccountTest {

    private final IKernelSettlementPort kernel = mock(IKernelSettlementPort.class);
    private final IPaymentMirrorRepository mirrors = mock(IPaymentMirrorRepository.class);
    private final WalletDirectory directory = mock(WalletDirectory.class);
    private final UUID payer = UUID.randomUUID();
    private final UUID courier = UUID.randomUUID();
    private final UUID payerWallet = UUID.randomUUID();
    private final UUID courierWallet = UUID.randomUUID();
    private final UUID platformWallet = UUID.randomUUID();
    private EscrowService service;

    @BeforeEach
    void wire() {
        service = new EscrowService(kernel, mirrors, mock(ISettlementUseCase.class), platformWallet, Clock.systemUTC());
        service.setDirectory(directory);
        when(mirrors.findIntentByDelivery(any())).thenReturn(Mono.empty());
        when(mirrors.saveIntent(any(), anyBoolean())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(directory.remember(any(), any())).thenReturn(Mono.empty());
        when(directory.find(any())).thenReturn(Mono.empty());
        when(kernel.escrowChallenge(any())).thenReturn(Mono.just(new Challenge("token", 300L, "12****")));
        when(kernel.myWallet()).thenReturn(Mono.just(dto(payerWallet, payer)));
    }

    private static KernelWalletDto dto(UUID wallet, UUID owner) {
        return new KernelWalletDto(wallet, owner, "USER", "x", BigDecimal.TEN, Instant.now(), Instant.now());
    }

    private IEscrowUseCase.IntentRequest request() {
        return new IEscrowUseCase.IntentRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                PaymentIntent.Mode.ESCROW, new BigDecimal("2500"), "XAF", new BigDecimal("0.05"), List.of(), payer,
                courier, Duration.ofMinutes(10));
    }

    private static WebClientResponseException refused(int status) {
        return WebClientResponseException.create(status, "refused", HttpHeaders.EMPTY, new byte[0], null);
    }

    private static int statusOf(Throwable e) {
        return ((WalletSettlementException) e).getHttpStatus();
    }

    @Test
    @DisplayName("payer from their own bearer, courier from the directory: the service account is never called")
    void neverTheServiceAccount() {
        when(directory.find(courier)).thenReturn(Mono.just(courierWallet));

        StepVerifier.create(service.createIntent(request())).assertNext(ic -> {
            assertThat(ic.intent().payerWalletId()).isEqualTo(payerWallet);
            assertThat(ic.intent().courierWalletId()).isEqualTo(courierWallet);
            assertThat(ic.challengeToken()).isEqualTo("token");
        }).verifyComplete();

        verify(kernel, never()).walletOfOwner(any());
        verify(kernel, never()).walletOfOwnerAsCaller(any());
        verify(directory).remember(payer, payerWallet);
    }

    @Test
    @DisplayName("the escrow is opened on TiiBnTick's own subject type: the Kernel reserves DELIVERY to its delivery module")
    void subjectTypeIsNotTheReservedOne() {
        when(directory.find(courier)).thenReturn(Mono.just(courierWallet));
        StepVerifier.create(service.createIntent(request())).expectNextCount(1).verifyComplete();

        var captor = org.mockito.ArgumentCaptor.forClass(
                com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos.EscrowHoldRequest.class);
        verify(kernel).escrowChallenge(captor.capture());
        assertThat(captor.getValue().subjectType()).isEqualTo("TNT_DELIVERY").isNotEqualTo("DELIVERY");
    }

    @Test
    @DisplayName("a courier unknown to the directory is asked to the Kernel with the caller's bearer, then remembered")
    void courierAskedWithTheCallersBearer() {
        when(kernel.walletOfOwnerAsCaller(courier)).thenReturn(Mono.just(dto(courierWallet, courier)));

        StepVerifier.create(service.createIntent(request()))
                .assertNext(ic -> assertThat(ic.intent().courierWalletId()).isEqualTo(courierWallet))
                .verifyComplete();

        verify(kernel, never()).walletOfOwner(any());
        verify(directory).remember(courier, courierWallet);
    }

    @Test
    @DisplayName("a courier the Kernel refuses to show (403) or does not know: 409 WALLET_MISSING, nothing is held")
    void courierWithoutKnownWallet() {
        when(kernel.walletOfOwnerAsCaller(courier)).thenReturn(Mono.error(refused(403)));

        StepVerifier.create(service.createIntent(request())).expectErrorSatisfies(e -> {
            assertThat(statusOf(e)).isEqualTo(409);
            assertThat(((WalletSettlementException) e).getCode()).isEqualTo(WalletSettlementException.WALLET_MISSING);
            assertThat(e.getMessage()).contains("opens their wallet");
        }).verify();

        when(kernel.walletOfOwnerAsCaller(courier)).thenReturn(Mono.empty());
        StepVerifier.create(service.createIntent(request())).expectErrorSatisfies(e -> assertThat(statusOf(e)).isEqualTo(409))
                .verify();
        verify(kernel, never()).escrowChallenge(any());
    }

    @Test
    @DisplayName("a Kernel that is down (5xx) is a 503, not a missing wallet")
    void kernelDown() {
        when(kernel.walletOfOwnerAsCaller(courier)).thenReturn(Mono.error(refused(503)));
        StepVerifier.create(service.createIntent(request())).expectErrorSatisfies(e -> assertThat(statusOf(e)).isEqualTo(503))
                .verify();
    }

    @Test
    @DisplayName("a payer without wallet gets a clear 409, and a refused read of their wallet is the Kernel's refusal")
    void payerWithoutWallet() {
        when(kernel.myWallet()).thenReturn(Mono.empty());
        StepVerifier.create(service.createIntent(request())).expectErrorSatisfies(e -> {
            assertThat(statusOf(e)).isEqualTo(409);
            assertThat(e.getMessage()).contains("has no Kernel wallet");
        }).verify();

        when(kernel.myWallet()).thenReturn(Mono.error(refused(403)));
        StepVerifier.create(service.createIntent(request())).expectErrorSatisfies(e -> assertThat(statusOf(e)).isEqualTo(409))
                .verify();
    }

    @Test
    @DisplayName("a directory that fails never blocks the payment")
    void directoryFailureIsHarmless() {
        when(directory.find(courier)).thenReturn(Mono.error(new IllegalStateException("db down")));
        when(directory.remember(any(), any())).thenReturn(Mono.error(new IllegalStateException("db down")));
        when(kernel.walletOfOwnerAsCaller(courier)).thenReturn(Mono.just(dto(courierWallet, courier)));

        StepVerifier.create(service.createIntent(request()))
                .assertNext(ic -> assertThat(ic.intent().courierWalletId()).isEqualTo(courierWallet))
                .verifyComplete();
    }
}
