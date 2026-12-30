package com.yowyob.tiibntick.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import reactor.test.StepVerifier;

class InMemoryRateLimiterTest {

    private static final Duration MINUTE = Duration.ofMinutes(1);

    @Test
    void refusesTheCallBeyondTheLimitOfOneSubjectOnly() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter();
        for (int i = 0; i < 3; i++) {
            StepVerifier.create(limiter.tryAcquire("b", "alice", 3, MINUTE)).expectNext(true).verifyComplete();
        }
        StepVerifier.create(limiter.tryAcquire("b", "alice", 3, MINUTE)).expectNext(false).verifyComplete();
        StepVerifier.create(limiter.tryAcquire("b", "bob", 3, MINUTE)).expectNext(true).verifyComplete();
    }

    @Test
    void buckets_doNotShareTheirCounters() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter();
        assertThat(limiter.tryAcquireNow("a", "x", 1, MINUTE)).isTrue();
        assertThat(limiter.tryAcquireNow("a", "x", 1, MINUTE)).isFalse();
        assertThat(limiter.tryAcquireNow("b", "x", 1, MINUTE)).isTrue();
    }

    @Test
    void aBlankSubjectIsCountedTogetherNotIgnored() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter();
        assertThat(limiter.tryAcquireNow("a", null, 1, MINUTE)).isTrue();
        assertThat(limiter.tryAcquireNow("a", " ", 1, MINUTE)).isFalse();
    }

    @Test
    void theWindowClosesAndTheCounterStartsAgain() throws InterruptedException {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter();
        Duration shortWindow = Duration.ofMillis(150);
        assertThat(limiter.tryAcquireNow("a", "x", 1, shortWindow)).isTrue();
        assertThat(limiter.tryAcquireNow("a", "x", 1, shortWindow)).isFalse();
        Thread.sleep(300);
        assertThat(limiter.tryAcquireNow("a", "x", 1, shortWindow)).isTrue();
    }

    @Test
    void theNumberOfCountersIsBounded() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter(100);
        for (int i = 0; i < 5_000; i++) {
            limiter.tryAcquireNow("a", "subject-" + i, 1, MINUTE);
        }
        assertThat(limiter.size()).isLessThanOrEqualTo(200);
    }

    @Test
    void isExhaustedLooksWithoutCounting() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter();
        StepVerifier.create(limiter.isExhausted("f", "ip", 2, MINUTE)).expectNext(false).verifyComplete();
        limiter.tryAcquireNow("f", "ip", 2, MINUTE);
        StepVerifier.create(limiter.isExhausted("f", "ip", 2, MINUTE)).expectNext(false).verifyComplete();
        limiter.tryAcquireNow("f", "ip", 2, MINUTE);
        StepVerifier.create(limiter.isExhausted("f", "ip", 2, MINUTE)).expectNext(true).verifyComplete();
        StepVerifier.create(limiter.isExhausted("f", "other", 2, MINUTE)).expectNext(false).verifyComplete();
    }
}
