package com.yowyob.tiibntick.bootstrap.bridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.billing.wallet.adapter.in.web.KernelWalletController;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IKernelWalletUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IWalletNotificationPort;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * Matrix line « retrait d'argent » (LA-2): a cash-out is told to the person on their own account, CRITICAL, through the
 * REAL notification engine; the number typed by the caller is never messaged and appears masked; a failing message
 * never turns an accepted withdrawal into an error.
 */
@DisplayName("Withdrawal notification (wallet → notify)")
class WalletNotificationBridgeTest {

    private final EngineKit kit = new EngineKit();
    private final UUID tenant = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T bean) {
        ObjectProvider<T> p = mock(ObjectProvider.class);
        when(p.getIfAvailable()).thenReturn(bean);
        return p;
    }

    @Test
    @DisplayName("through the real engine: CRITICAL, own account only (inbox, live, push), masked number")
    void throughTheEngine() {
        new WalletNotificationBridge(provider(kit.engine))
                .withdrawalRequested(tenant, user, new BigDecimal("15000.00"), "XAF", "677123456").block();

        var sent = kit.notifier.only();
        assertThat(sent.notification().userId()).isEqualTo(user);
        assertThat(sent.notification().kind()).isEqualTo(Kind.CRITICAL);
        assertThat(sent.notification().templateKey()).isEqualTo("notify.wallet.withdrawal.done");
        assertThat(sent.notification().params()).containsEntry("amount", "15000").containsEntry("currency", "XAF")
                .containsEntry("phone", "••••456");
        assertThat(sent.notification().params().values()).noneMatch(v -> String.valueOf(v).contains("677123456"));
        assertThat(sent.channels()).as("no address given: nothing goes to the typed number or to an e-mail")
                .containsExactly("IN_APP", "WEBSOCKET", "PUSH");
    }

    @Test
    @DisplayName("without the notification module, or without a person, nothing happens")
    void absentCollaborators() {
        StepVerifier.create(new WalletNotificationBridge(provider(null))
                .withdrawalRequested(tenant, user, BigDecimal.TEN, "XAF", "677")).verifyComplete();
        StepVerifier.create(new WalletNotificationBridge(provider(kit.engine))
                .withdrawalRequested(tenant, null, BigDecimal.TEN, "XAF", "677")).verifyComplete();
        assertThat(kit.notifier.sent).isEmpty();
    }

    @Test
    @DisplayName("a failing sending system is swallowed by the bridge")
    void failingSender() {
        INotifyUserUseCase broken = new INotifyUserUseCase() {
            @Override public Mono<List<String>> notifyAddress(AddressNotification n) {
                return Mono.error(new IllegalStateException("down"));
            }
            @Override public Mono<List<String>> notifyUser(UserNotification n) {
                return Mono.error(new IllegalStateException("down"));
            }
        };
        StepVerifier.create(new WalletNotificationBridge(provider(broken))
                .withdrawalRequested(tenant, user, BigDecimal.TEN, "XAF", "677123456")).verifyComplete();
    }

    @Test
    @DisplayName("the masked number never reveals a short number")
    void masking() {
        assertThat(WalletNotificationBridge.mask("6771")).isEqualTo("••••");
        assertThat(WalletNotificationBridge.mask(" ")).isEmpty();
        assertThat(WalletNotificationBridge.mask(null)).isEmpty();
    }

    // ── the controller: told after the Kernel accepted, best effort ─────────────────────────────────

    private KernelWalletController.WithdrawalBody body() {
        return new KernelWalletController.WithdrawalBody(new BigDecimal("5000"), "XAF", "677123456", "MOBILE_MONEY",
                null, "challenge", "123456");
    }

    private TntSecurityContext ctx() {
        return TntSecurityContext.builder().userId(user).tenantId(tenant).authenticated(true).build();
    }

    @Test
    @DisplayName("controller: the person is told once the Kernel accepted the withdrawal")
    void controllerTellsAfterAcceptance() {
        IKernelWalletUseCase useCase = mock(IKernelWalletUseCase.class);
        when(useCase.withdraw(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(JsonNodeFactory.instance.objectNode().put("id", "w1")));
        KernelWalletController controller = new KernelWalletController(useCase);
        controller.setNotifications(new WalletNotificationBridge(provider(kit.engine)));

        StepVerifier.create(controller.withdraw(body(), ctx())).expectNextCount(1).verifyComplete();

        assertThat(kit.notifier.only().notification().userId()).isEqualTo(user);
        assertThat(kit.notifier.only().notification().params()).containsEntry("amount", "5000");
    }

    @Test
    @DisplayName("controller: a refused withdrawal tells nothing; a failing message does not fail the answer")
    void controllerBestEffort() {
        IKernelWalletUseCase refused = mock(IKernelWalletUseCase.class);
        when(refused.withdraw(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Mono.error(new IllegalStateException("kernel refused")));
        IWalletNotificationPort port = mock(IWalletNotificationPort.class);
        KernelWalletController c1 = new KernelWalletController(refused);
        c1.setNotifications(port);
        StepVerifier.create(c1.withdraw(body(), ctx())).expectError(IllegalStateException.class).verify();
        verify(port, never()).withdrawalRequested(any(), any(), any(), any(), any());

        IKernelWalletUseCase accepted = mock(IKernelWalletUseCase.class);
        when(accepted.withdraw(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(JsonNodeFactory.instance.objectNode().put("id", "w2")));
        IWalletNotificationPort failing = mock(IWalletNotificationPort.class);
        when(failing.withdrawalRequested(any(), any(), any(), any(), any()))
                .thenReturn(Mono.error(new IllegalStateException("notify down")));
        KernelWalletController c2 = new KernelWalletController(accepted);
        c2.setNotifications(failing);
        StepVerifier.create(c2.withdraw(body(), ctx())).expectNextCount(1).verifyComplete();
    }
}
