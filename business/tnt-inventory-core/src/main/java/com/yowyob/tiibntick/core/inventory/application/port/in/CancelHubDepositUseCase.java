package com.yowyob.tiibntick.core.inventory.application.port.in;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Cancels a hub deposit that never happened physically (D-189): the entry written for a deposit whose next step
 * (the delivery transition) was refused. The entry is removed — only while it was never picked up.
 */
public interface CancelHubDepositUseCase {

    /**
     * Removes the entry when it was never picked up.
     *
     * @return completes when removed; errors with
     *         {@link com.yowyob.tiibntick.core.inventory.domain.exception.HubPackageNotFoundException} when unknown and
     *         {@link IllegalStateException} when the entry was already picked up (it is then left untouched)
     */
    Mono<Void> cancelDeposit(UUID entryId);
}
