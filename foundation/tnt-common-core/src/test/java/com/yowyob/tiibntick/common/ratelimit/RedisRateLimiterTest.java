package com.yowyob.tiibntick.common.ratelimit;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class RedisRateLimiterTest {

    private static final Duration MINUTE = Duration.ofMinutes(1);

    @SuppressWarnings("unchecked")
    @Test
    void countsInRedisAndRefusesBeyondTheLimit() {
        ReactiveStringRedisTemplate redis = mock(ReactiveStringRedisTemplate.class);
        ReactiveValueOperations<String, String> ops = mock(ReactiveValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        when(ops.increment(anyString())).thenReturn(Mono.just(1L), Mono.just(2L), Mono.just(3L));
        when(redis.expire(anyString(), org.mockito.ArgumentMatchers.any(Duration.class))).thenReturn(Mono.just(true));

        RedisRateLimiter limiter = new RedisRateLimiter(redis);
        StepVerifier.create(limiter.tryAcquire("b", "s", 2, MINUTE)).expectNext(true).verifyComplete();
        StepVerifier.create(limiter.tryAcquire("b", "s", 2, MINUTE)).expectNext(true).verifyComplete();
        StepVerifier.create(limiter.tryAcquire("b", "s", 2, MINUTE)).expectNext(false).verifyComplete();
    }

    @SuppressWarnings("unchecked")
    @Test
    void aRedisFailureFallsBackToLocalCountingInsteadOfOpeningOrClosingTheRoute() {
        ReactiveStringRedisTemplate redis = mock(ReactiveStringRedisTemplate.class);
        ReactiveValueOperations<String, String> ops = mock(ReactiveValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        when(ops.increment(anyString())).thenReturn(Mono.error(new IllegalStateException("redis down")));

        RedisRateLimiter limiter = new RedisRateLimiter(redis);
        StepVerifier.create(limiter.tryAcquire("b", "s", 1, MINUTE)).expectNext(true).verifyComplete();
        StepVerifier.create(limiter.tryAcquire("b", "s", 1, MINUTE)).expectNext(false).verifyComplete();
    }
}
