package com.yowyob.tiibntick.core.linkback.application.port.out;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.UUID;

/**
 * Who is held out of Link because their account is suspended or banned (D-320). A person is "held" from the moment the
 * sanction starts until it is lifted; nothing they published is deleted, queries simply skip what they own.
 */
public interface StandingHoldRepository {

    /** Holds the person (or records the new sanction level); true when they were not held before. */
    Mono<Boolean> hold(UUID userId, String standing);

    /** Lifts the hold; true when the person was held. */
    Mono<Boolean> release(UUID userId);

    Mono<Boolean> isHeld(UUID userId);

    /** Those of the given people who are held (empty input, empty output). */
    Flux<UUID> heldAmong(Collection<UUID> userIds);
}
