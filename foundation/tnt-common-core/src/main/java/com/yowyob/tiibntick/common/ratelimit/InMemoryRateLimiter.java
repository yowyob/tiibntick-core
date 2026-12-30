package com.yowyob.tiibntick.common.ratelimit;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;

import reactor.core.publisher.Mono;

/**
 * Per-instance fixed-window limiter. Counters expire with their own window (nothing accumulates: the old
 * hand-written maps were never purged) and the number of live counters is bounded, so a flood of distinct
 * subjects cannot grow the heap. With several instances the real limit is multiplied by the instance count:
 * use {@link RedisRateLimiter} where that matters.
 */
public final class InMemoryRateLimiter implements RateLimiter {

    /** Upper bound of live counters; the least recently written ones are evicted beyond it. */
    public static final int DEFAULT_MAX_COUNTERS = 100_000;

    private static final class Counter {
        final AtomicInteger hits = new AtomicInteger();
        final long windowNanos;

        Counter(long windowNanos) {
            this.windowNanos = windowNanos;
        }
    }

    private final Cache<String, Counter> counters;

    public InMemoryRateLimiter() {
        this(DEFAULT_MAX_COUNTERS);
    }

    public InMemoryRateLimiter(int maxCounters) {
        this.counters = Caffeine.newBuilder()
                .maximumSize(maxCounters)
                .expireAfter(new Expiry<String, Counter>() {
                    @Override
                    public long expireAfterCreate(String key, Counter value, long currentTime) {
                        return value.windowNanos;
                    }

                    @Override
                    public long expireAfterUpdate(String key, Counter value, long currentTime, long currentDuration) {
                        return currentDuration;
                    }

                    @Override
                    public long expireAfterRead(String key, Counter value, long currentTime, long currentDuration) {
                        return currentDuration;
                    }
                })
                .build();
    }

    @Override
    public Mono<Boolean> tryAcquire(String bucket, String subject, int maxRequests, Duration window) {
        return Mono.fromSupplier(() -> tryAcquireNow(bucket, subject, maxRequests, window));
    }

    /** Synchronous form, for code that is not reactive. Never blocks: a counter lookup only. */
    public boolean tryAcquireNow(String bucket, String subject, int maxRequests, Duration window) {
        String key = key(bucket, subject);
        long nanos = Math.max(1L, window.toNanos());
        return counters.get(key, k -> new Counter(nanos)).hits.incrementAndGet() <= maxRequests;
    }

    @Override
    public Mono<Boolean> isExhausted(String bucket, String subject, int maxRequests, Duration window) {
        return Mono.fromSupplier(() -> {
            Counter counter = counters.getIfPresent(key(bucket, subject));
            return counter != null && counter.hits.get() >= maxRequests;
        });
    }

    private static String key(String bucket, String subject) {
        return bucket + '\u0000' + (subject == null || subject.isBlank() ? "unknown" : subject);
    }

    /** Number of live counters (tests, metrics). */
    public long size() {
        counters.cleanUp();
        return counters.estimatedSize();
    }
}
