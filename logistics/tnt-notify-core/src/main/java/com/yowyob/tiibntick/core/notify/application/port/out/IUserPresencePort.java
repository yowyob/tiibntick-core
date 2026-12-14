package com.yowyob.tiibntick.core.notify.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Whether a person is using the app right now (a live session seen very recently), so a mobile push, which
 * would only duplicate what they are already looking at, can be skipped. Optional: without an implementation
 * the push is always sent.
 */
public interface IUserPresencePort {

    /** {@code true} when the person was seen online within the last couple of minutes; empty or an error means unknown. */
    Mono<Boolean> isActiveNow(String tenantId, UUID userId);
}
