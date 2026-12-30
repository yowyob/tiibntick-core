package com.yowyob.tiibntick.core.notify.application.port.out;

import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Remembers which events a notify consumer has already turned into a message. The sending engine only merges two
 * identical messages sent within a few seconds; this port makes a redelivery or a manual replay hours later harmless.
 */
public interface IConsumedEventsPort {

    /** {@code true} when the event was already handled. */
    Mono<Boolean> alreadyHandled(UUID eventId);

    /** Records the event as handled; recording it twice is not an error. */
    Mono<Void> markHandled(UUID eventId, String topic);
}
