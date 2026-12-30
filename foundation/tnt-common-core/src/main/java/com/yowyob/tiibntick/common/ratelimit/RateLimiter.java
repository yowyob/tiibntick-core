package com.yowyob.tiibntick.common.ratelimit;

import java.time.Duration;

import reactor.core.publisher.Mono;

/**
 * The single rate-limit port of the Core (audit REA-026 / SEC-013). Fixed window: the first call of a
 * {@code (bucket, subject)} pair opens a window of {@code window}; at most {@code maxRequests} calls are
 * accepted until it closes.
 *
 * <p>Implementations: {@link InMemoryRateLimiter} (per instance, expiring, bounded) and
 * {@link RedisRateLimiter} (shared by all instances, falling back to memory when Redis fails). Callers pick
 * the {@code bucket} (what is limited: {@code "tracking"}, {@code "auth-login"}…), the {@code subject} (who:
 * a verified client address, {@code tenant:user}, a client id…) and their own thresholds, read from their own
 * configuration.
 */
public interface RateLimiter {

    /**
     * @param bucket      what is counted; the same subject has one counter per bucket
     * @param subject     who is counted; never an unverified header value
     * @param maxRequests calls accepted per window (at least 1)
     * @param window      length of the window
     * @return {@code true} when the call is within the limit, {@code false} when it must be refused (HTTP 429)
     */
    Mono<Boolean> tryAcquire(String bucket, String subject, int maxRequests, Duration window);

    /**
     * Whether the counter of {@code (bucket, subject)} has already reached {@code maxRequests} in its current
     * window, without counting a call. Used to lock out a caller <em>after</em> failures: the failures are counted
     * with {@link #tryAcquire}, and the next request asks here before doing any expensive work (a BCrypt check).
     */
    Mono<Boolean> isExhausted(String bucket, String subject, int maxRequests, Duration window);
}
