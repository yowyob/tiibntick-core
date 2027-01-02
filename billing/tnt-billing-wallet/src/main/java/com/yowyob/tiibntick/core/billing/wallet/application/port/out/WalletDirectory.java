package com.yowyob.tiibntick.core.billing.wallet.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * D-427 — the Kernel wallet of a user, remembered from what the Kernel answered to the owner's own bearer. Lets a payment
 * find the courier's wallet without the Kernel service account.
 */
public interface WalletDirectory {

    /** The remembered wallet of the owner, empty when it was never seen. */
    Mono<UUID> find(UUID ownerId);

    /** Remembers (or replaces) the wallet of the owner. Never fails the flow that reports it. */
    Mono<Void> remember(UUID ownerId, UUID walletId);
}
