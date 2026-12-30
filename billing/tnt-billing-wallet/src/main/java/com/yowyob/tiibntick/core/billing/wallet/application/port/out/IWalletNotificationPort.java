package com.yowyob.tiibntick.core.billing.wallet.application.port.out;

import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Outbound port: tells a person that money left their wallet by their own request (a cash-out). Owned by the wallet
 * module, implemented by a higher layer that knows how to reach people; optional — without an implementation the
 * withdrawal works the same and nobody is notified. The implementation never fails the caller.
 */
public interface IWalletNotificationPort {

    /**
     * @param phone the mobile-money number the money was sent to (the implementation shows it masked, and never
     *              sends anything to it: only the person's own account is told)
     */
    Mono<Void> withdrawalRequested(UUID tenantId, UUID userId, BigDecimal amount, String currency, String phone);
}
