package com.yowyob.tiibntick.core.billing.wallet.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/** D-421 — the Kernel wallet of the platform chosen by an administrator (the configured id, when set, always wins). */
public interface PlatformWalletStore {

    /** The chosen wallet, empty when none was chosen. */
    Mono<UUID> find();

    /** Replaces the chosen wallet. */
    Mono<Void> save(UUID walletId, UUID chosenBy);
}
