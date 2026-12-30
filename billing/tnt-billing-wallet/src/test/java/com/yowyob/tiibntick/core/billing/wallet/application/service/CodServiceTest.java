package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility;
import com.yowyob.tiibntick.core.auth.application.port.out.IMoneyRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import com.yowyob.tiibntick.core.auth.domain.model.MoneyRules;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CodCollection;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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

@DisplayName("D-373 — contre-remboursement")
class CodServiceTest {

    private final IMoneyBookRepository book = mock(IMoneyBookRepository.class);
    private final IPaymentMirrorRepository mirrors = mock(IPaymentMirrorRepository.class);
    private final IKernelSettlementPort kernel = mock(IKernelSettlementPort.class);
    private final IMoneyRulesPolicy policy = mock(IMoneyRulesPolicy.class);
    private final IAccountEligibility eligibility = mock(IAccountEligibility.class);
    private final UUID tenant = UUID.randomUUID();
    private final UUID delivery = UUID.randomUUID();
    private final UUID sender = UUID.randomUUID();
    private final UUID courier = UUID.randomUUID();
    private CodService service;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        ObjectProvider<IMoneyRulesPolicy> rules = mock(ObjectProvider.class);
        ObjectProvider<IAccountEligibility> check = mock(ObjectProvider.class);
        when(rules.getIfAvailable()).thenReturn(policy);
        when(check.getIfAvailable()).thenReturn(eligibility);
        when(policy.rulesOf(any())).thenReturn(Mono.just(MoneyRules.defaults()));
        when(eligibility.requireVerifiedIdentity(any(), any())).thenReturn(Mono.empty());
        service = new CodService(book, mirrors, kernel, rules, check);
        PaymentIntent intent = new PaymentIntent(UUID.randomUUID(), tenant, delivery, null, null,
                PaymentIntent.Mode.ESCROW, new BigDecimal("5000"), "XAF", null, sender, null, courier, null, null, null,
                null, Instant.now());
        when(mirrors.findIntentByDelivery(delivery)).thenReturn(Mono.just(intent));
        when(mirrors.findEscrow(any(), any())).thenReturn(Mono.empty());
        when(mirrors.findCashCollection(any())).thenReturn(Mono.empty());
        when(book.findCod(delivery)).thenReturn(Mono.empty());
        when(book.saveCod(any(), org.mockito.ArgumentMatchers.anyBoolean()))
                .thenAnswer(i -> Mono.just(i.getArgument(0)));
    }

    @Test
    @DisplayName("the sender announces an amount under the ceiling")
    void declared() {
        StepVerifier.create(service.declare(delivery, sender, new BigDecimal("150000")))
                .assertNext(c -> {
                    assertThat(c.status()).isEqualTo(CodCollection.Status.DECLARED);
                    assertThat(c.amount()).isEqualByComparingTo("150000");
                    assertThat(c.senderActorId()).isEqualTo(sender);
                }).verifyComplete();
        verify(eligibility).requireVerifiedIdentity(sender, IdentityScope.DELIVERY);
    }

    @Test
    @DisplayName("above the ceiling set by the administrator: 422")
    void aboveCeiling() {
        StepVerifier.create(service.declare(delivery, sender, new BigDecimal("200001")))
                .expectErrorSatisfies(e -> {
                    assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(422);
                    assertThat(((WalletSettlementException) e).getCode()).isEqualTo("COD_ABOVE_CEILING");
                }).verify();
        verify(book, never()).saveCod(any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    @DisplayName("without a verified identity the announcement is refused")
    void identityRequired() {
        when(eligibility.requireVerifiedIdentity(any(), any()))
                .thenReturn(Mono.error(new IdentityRequiredException(IdentityScope.DELIVERY)));
        StepVerifier.create(service.declare(delivery, sender, new BigDecimal("1000")))
                .expectError(IdentityRequiredException.class).verify();
        verify(book, never()).saveCod(any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    @DisplayName("only the payer of the delivery can announce; amount must be positive")
    void callerAndAmount() {
        StepVerifier.create(service.declare(delivery, UUID.randomUUID(), new BigDecimal("1000")))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(403))
                .verify();
        StepVerifier.create(service.declare(delivery, sender, BigDecimal.ZERO))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(400))
                .verify();
    }

    @Test
    @DisplayName("the remittance to the sender is refused until the courier's cash is closed")
    void remitNeedsClosure() {
        CodCollection collected = new CodCollection(UUID.randomUUID(), tenant, delivery, sender, courier,
                new BigDecimal("1000"), "XAF", CodCollection.Status.COLLECTED, UUID.randomUUID(), null, Instant.now(),
                Instant.now());
        when(book.findCod(delivery)).thenReturn(Mono.just(collected));
        StepVerifier.create(service.remitChallenge(delivery, courier))
                .expectErrorSatisfies(e -> {
                    assertThat(((WalletSettlementException) e).getCode()).isEqualTo("CASH_CLOSURE_REQUIRED");
                    assertThat(((WalletSettlementException) e).getHttpStatus()).isEqualTo(409);
                }).verify();
        verify(kernel, never()).remitChallenge(any());
    }

    @Test
    @DisplayName("a delivery already settled accepts no more cash on delivery")
    void tooLate() {
        when(mirrors.findEscrow(delivery, "DELIVERY")).thenReturn(Mono.just(new com.yowyob.tiibntick.core.billing.wallet
                .domain.model.EscrowMirror(UUID.randomUUID(), tenant, delivery, "DELIVERY", UUID.randomUUID(),
                com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror.Status.RELEASED,
                new BigDecimal("5000"), "XAF", null, null, Instant.now(), Instant.now())));
        StepVerifier.create(service.declare(delivery, sender, new BigDecimal("1000")))
                .expectErrorSatisfies(e -> assertThat(((WalletSettlementException) e).getCode())
                        .isEqualTo("COD_TOO_LATE")).verify();
    }
}
