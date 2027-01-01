package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IEscrowUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelPaymentGatewayPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.PlatformWalletStore;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelWalletDto;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * D-421 — the platform wallet is chosen by an administrator with their OWN account (their bearer), never by a service
 * account: no call of this path touches the service-account client.
 */
@SuppressWarnings("unchecked")
@DisplayName("Platform wallet chosen by an administrator")
class ChosenPlatformWalletTest {

    private final IKernelSettlementPort kernel = mock(IKernelSettlementPort.class);
    private final PlatformWalletStore store = mock(PlatformWalletStore.class);
    private final IPaymentMirrorRepository mirrors = mock(IPaymentMirrorRepository.class);
    private final IAdminActionRecorder journal = mock(IAdminActionRecorder.class);
    private final ObjectProvider<IKernelPaymentGatewayPort> gateway = mock(ObjectProvider.class);
    private final UUID admin = UUID.randomUUID();
    private final UUID wallet = UUID.randomUUID();

    @BeforeEach
    void wire() {
        when(gateway.getIfAvailable()).thenReturn(null);
        when(journal.record(any())).thenReturn(Mono.empty());
        when(store.save(any(), any())).thenReturn(Mono.empty());
        when(store.find()).thenReturn(Mono.empty());
    }

    private EscrowAdminService admin(String configured) {
        EscrowAdminService s = new EscrowAdminService(mock(IEscrowUseCase.class), mirrors, gateway, configured);
        s.setJournal(journal);
        s.setChosenWalletSupport(store, kernel);
        return s;
    }

    private KernelWalletDto walletDto() {
        return new KernelWalletDto(wallet, admin, "USER", "Admin", BigDecimal.ZERO, Instant.now(), Instant.now());
    }

    @Test
    @DisplayName("the administrator's own wallet is created when they have none, stored and journaled")
    void createdWhenMissing() {
        when(kernel.myWallet()).thenReturn(Mono.empty());
        when(kernel.createMyWallet(anyString())).thenReturn(Mono.just(walletDto()));
        when(store.find()).thenReturn(Mono.just(wallet));   // read back after the save

        StepVerifier.create(admin("").adoptPlatformWallet(admin)).assertNext(m -> {
            assertThat(m).containsEntry("source", "CHOSEN").containsEntry("walletId", wallet.toString());
        }).verifyComplete();
        verify(store).save(wallet, admin);
        verify(journal).record(any());
    }

    @Test
    @DisplayName("their existing wallet is reused, none is created")
    void reusedWhenPresent() {
        when(kernel.myWallet()).thenReturn(Mono.just(walletDto()));
        when(store.find()).thenReturn(Mono.just(wallet));
        StepVerifier.create(admin("").adoptPlatformWallet(admin)).expectNextCount(1).verifyComplete();
        verify(kernel, never()).createMyWallet(any());
        verify(store).save(wallet, admin);
    }

    @Test
    @DisplayName("an id set in the environment always wins: choosing another is refused, 409")
    void configuredWins() {
        StepVerifier.create(admin(UUID.randomUUID().toString()).adoptPlatformWallet(admin))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(409)).verify();
        verify(store, never()).save(any(), any());
    }

    @Test
    @DisplayName("the report says where the wallet comes from, and NONE with a hint when nobody chose one")
    void report() {
        StepVerifier.create(admin("").platformWallet()).assertNext(m -> {
            assertThat(m).containsEntry("source", "NONE").containsEntry("configured", false);
            assertThat((String) m.get("hint")).contains("POST /api/v1/admin/payments/platform-wallet");
        }).verifyComplete();
        when(store.find()).thenReturn(Mono.just(wallet));
        StepVerifier.create(admin("").platformWallet()).assertNext(m ->
                assertThat(m).containsEntry("source", "CHOSEN").containsEntry("walletId", wallet.toString())).verifyComplete();
    }

    private IEscrowUseCase.IntentRequest request() {
        return new IEscrowUseCase.IntentRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                PaymentIntent.Mode.ESCROW, new BigDecimal("2500"), "XAF", new BigDecimal("0.05"), List.of(),
                UUID.randomUUID(), UUID.randomUUID(), Duration.ofMinutes(10));
    }

    @Test
    @DisplayName("without configured nor chosen wallet a payment answers 503 PLATFORM_WALLET_MISSING and nothing is held")
    void paymentRefusedWithoutAnyWallet() {
        EscrowService service = new EscrowService(kernel, mirrors, mock(com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase.class),
                (UUID) null, Clock.systemUTC());
        service.setChosenWallet(store);
        StepVerifier.create(service.createIntent(request()))
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(WalletSettlementException.class);
                    assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(503);
                }).verify();
        verify(kernel, never()).escrowChallenge(any());
    }
}
