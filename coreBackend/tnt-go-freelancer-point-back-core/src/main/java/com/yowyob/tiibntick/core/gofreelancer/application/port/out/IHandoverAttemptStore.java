package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Wrong-code counters per delivery and step (D-269). Never holds a code, only counts. */
public interface IHandoverAttemptStore {

    /** One row of the counters. */
    record Attempt(UUID deliveryId, HandoverStep step, int failures, int cumulative, Instant blockedUntil,
                   Instant alertedAt, Instant lastFailureAt) { }

    /** What one more wrong code did: the new counters and whether it just reached the alert threshold. */
    record Failure(int failures, int cumulative, Instant blockedUntil, boolean alertRaised) { }

    /** The instant until which the step is blocked, empty when it is not. */
    Mono<Instant> blockedUntil(UUID deliveryId, HandoverStep step);

    /**
     * Counts one wrong code, atomically. A block that has run out starts a new series. The step is blocked when the
     * series reaches {@code maxAttempts}; the alert is raised once, when the cumulative count reaches {@code alertThreshold}.
     */
    Mono<Failure> recordFailure(UUID deliveryId, HandoverStep step, int maxAttempts, Duration blockFor, int alertThreshold);

    /** A right code ends the series (the cumulative count stays, for the administrator). */
    Mono<Void> recordSuccess(UUID deliveryId, HandoverStep step);

    /** The administrator lifts a block: the series restarts at zero (the cumulative count stays). {@code true} when a row existed. */
    Mono<Boolean> unblock(UUID deliveryId, HandoverStep step);

    /** Steps whose cumulative count reached the alert threshold, the latest first. */
    Flux<Attempt> alerted(int limit);
}
