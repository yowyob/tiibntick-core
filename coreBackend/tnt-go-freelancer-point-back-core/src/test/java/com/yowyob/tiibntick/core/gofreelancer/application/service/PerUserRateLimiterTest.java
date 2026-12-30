package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PerUserRateLimiterTest {

    @Test
    @DisplayName("D-349: the 31st call of a minute is refused with 429 RATE_LIMITED, another user is not affected")
    void limitsOneUserOnly() {
        PerUserRateLimiter limiter = new PerUserRateLimiter(30);
        UUID busy = UUID.randomUUID();
        for (int i = 0; i < 30; i++) {
            StepVerifier.create(limiter.check(busy)).verifyComplete();
        }
        StepVerifier.create(limiter.check(busy)).expectErrorSatisfies(e -> {
            assertThat(e).isInstanceOf(CodedStatusException.class);
            assertThat(((CodedStatusException) e).getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
            assertThat(((CodedStatusException) e).getCode()).isEqualTo("RATE_LIMITED");
        }).verify();
        StepVerifier.create(limiter.check(UUID.randomUUID())).verifyComplete();
    }
}
