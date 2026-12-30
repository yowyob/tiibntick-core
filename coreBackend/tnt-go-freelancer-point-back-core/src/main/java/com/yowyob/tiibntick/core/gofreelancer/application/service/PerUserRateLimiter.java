package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.ratelimit.InMemoryRateLimiter;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.UUID;

/**
 * One-minute window per user (D-349): quotes and code re-sends create addresses or messages, so one user
 * cannot fire more than {@code perMinute} of them. Counting is done by the shared {@link InMemoryRateLimiter}
 * of tnt-common-core (expiring counters, bounded: the former private map was never purged). It is per instance,
 * which is enough to stop a loop; it is not a billing-grade counter.
 */
final class PerUserRateLimiter {

    static final String RATE_LIMITED = "RATE_LIMITED";
    private static final String BUCKET = "gofp-per-user";
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final int perMinute;
    private final InMemoryRateLimiter limiter = new InMemoryRateLimiter();

    PerUserRateLimiter(int perMinute) {
        this.perMinute = perMinute;
    }

    /** Completes empty when the call may go on, errors with 429 {@code RATE_LIMITED} otherwise. */
    Mono<Void> check(UUID user) {
        if (user == null || allow(user)) {
            return Mono.empty();
        }
        return Mono.error(new CodedStatusException(HttpStatus.TOO_MANY_REQUESTS, RATE_LIMITED,
                "Trop de demandes, réessayez dans une minute"));
    }

    boolean allow(UUID user) {
        return limiter.tryAcquireNow(BUCKET, user.toString(), perMinute, WINDOW);
    }
}
