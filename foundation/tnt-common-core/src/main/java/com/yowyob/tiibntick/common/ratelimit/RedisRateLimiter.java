package com.yowyob.tiibntick.common.ratelimit;

import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;

import reactor.core.publisher.Mono;

/**
 * Fixed-window limiter shared by every instance: an {@code INCR} on a key per bucket, subject and window,
 * expired with the window. A Redis failure must not turn into an outage of the routes it protects, nor
 * into an unlimited route: the call is then counted by a local {@link InMemoryRateLimiter} (logged once per
 * failure, never with the subject).
 */
public final class RedisRateLimiter implements RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RedisRateLimiter.class);
    private static final String KEY_PREFIX = "tnt:ratelimit:";

    private final ReactiveStringRedisTemplate redis;
    private final InMemoryRateLimiter fallback;

    public RedisRateLimiter(ReactiveStringRedisTemplate redis) {
        this(redis, new InMemoryRateLimiter());
    }

    RedisRateLimiter(ReactiveStringRedisTemplate redis, InMemoryRateLimiter fallback) {
        this.redis = redis;
        this.fallback = fallback;
    }

    @Override
    public Mono<Boolean> tryAcquire(String bucket, String subject, int maxRequests, Duration window) {
        long windowSeconds = Math.max(1L, window.toSeconds());
        String key = key(bucket, subject, windowSeconds);
        return Mono.defer(() -> redis.opsForValue().increment(key)
                        .flatMap(count -> {
                            Mono<Boolean> expiry = count == 1L
                                    ? redis.expire(key, Duration.ofSeconds(windowSeconds))
                                    : Mono.just(Boolean.TRUE);
                            return expiry.thenReturn(count <= maxRequests);
                        }))
                .onErrorResume(e -> {
                    log.warn("Rate limit store unavailable for bucket {} ({}): counting locally", bucket,
                            e.getClass().getSimpleName());
                    return fallback.tryAcquire(bucket, subject, maxRequests, window);
                });
    }

    @Override
    public Mono<Boolean> isExhausted(String bucket, String subject, int maxRequests, Duration window) {
        String key = key(bucket, subject, Math.max(1L, window.toSeconds()));
        return Mono.defer(() -> redis.opsForValue().get(key))
                .map(value -> Long.parseLong(value) >= maxRequests)
                .defaultIfEmpty(false)
                .onErrorResume(e -> fallback.isExhausted(bucket, subject, maxRequests, window));
    }

    private static String key(String bucket, String subject, long windowSeconds) {
        long index = Instant.now().getEpochSecond() / windowSeconds;
        return KEY_PREFIX + bucket + ':' + (subject == null || subject.isBlank() ? "unknown" : subject) + ':' + index;
    }
}
