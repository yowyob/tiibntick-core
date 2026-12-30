package com.yowyob.tiibntick.bootstrap.bridge;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IWalletNotificationPort;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Tells a person that their cash-out was requested. Bridges tnt-billing-wallet (L5) and tnt-notify-core (L3) in the
 * assembly module, as {@link PlatformAdminAlerts} does for the roles. {@code CRITICAL} (it is money): inbox, live and
 * push to the person's own account. Nothing is sent to the mobile-money number itself — it is typed by the caller, so
 * messaging it would let anyone trigger a message to a stranger — and it is shown masked.
 */
@Slf4j
@Component
public class WalletNotificationBridge implements IWalletNotificationPort {

    static final String WITHDRAWAL_DONE = "notify.wallet.withdrawal.done";
    static final String INBOX_APPLICATION = "tiibntick-go";

    private final ObjectProvider<INotifyUserUseCase> notifier;

    public WalletNotificationBridge(ObjectProvider<INotifyUserUseCase> notifier) {
        this.notifier = notifier;
    }

    @Override
    public Mono<Void> withdrawalRequested(UUID tenantId, UUID userId, BigDecimal amount, String currency, String phone) {
        INotifyUserUseCase use = notifier.getIfAvailable();
        if (use == null || userId == null || amount == null) {
            return Mono.empty();
        }
        Map<String, Object> params = Map.of(
                "amount", amount.stripTrailingZeros().toPlainString(),
                "currency", currency == null ? "" : currency,
                "phone", mask(phone));
        return use.notifyUser(new UserNotification(tenantId == null ? null : tenantId.toString(), null, userId,
                        INBOX_APPLICATION, WITHDRAWAL_DONE, params, Kind.CRITICAL, Contact.NONE,
                        Map.of("type", WITHDRAWAL_DONE)))
                .then()
                .onErrorResume(e -> {
                    log.warn("Withdrawal of {} not notified: {}", userId, e.getMessage());
                    return Mono.empty();
                });
    }

    /** Keeps the last three digits: {@code 6•••••123}. */
    static String mask(String phone) {
        if (phone == null || phone.isBlank()) {
            return "";
        }
        String digits = phone.strip();
        return digits.length() <= 4 ? "••••" : "••••" + digits.substring(digits.length() - 3);
    }
}
