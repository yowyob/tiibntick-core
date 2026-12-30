package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.ratelimit.InMemoryRateLimiter;
import com.yowyob.tiibntick.core.platformgateway.config.TntPlatformGatewayProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/** SEC-013: the authentication routes proxied to the Kernel have a ceiling per (platform client, caller address). */
class PlatformAuthRateLimitWebFilterTest {

    private final AtomicInteger reached = new AtomicInteger();
    private final WebFilterChain chain = ex -> {
        reached.incrementAndGet();
        return Mono.empty();
    };

    private PlatformAuthRateLimitWebFilter filter(int sensitive, int credential) {
        TntPlatformGatewayProperties.RateLimit rl = new TntPlatformGatewayProperties.RateLimit();
        rl.setSensitivePerMinute(sensitive);
        rl.setCredentialPerMinute(credential);
        return new PlatformAuthRateLimitWebFilter(new InMemoryRateLimiter(), rl, new ObjectMapper().findAndRegisterModules());
    }

    private MockServerWebExchange post(String path, String clientId) {
        return MockServerWebExchange.from(MockServerHttpRequest.post(path)
                .header("X-Client-Id", clientId)
                .remoteAddress(new java.net.InetSocketAddress("10.0.0.5", 4000)).build());
    }

    @Test
    void thirdOtpRequestOfTheMinuteAnswers429WithRetryAfterAndNeverReachesTheController() {
        PlatformAuthRateLimitWebFilter filter = filter(2, 100);
        filter.filter(post("/api/v1/auth/otp", "bff"), chain).block();
        filter.filter(post("/api/v1/auth/otp", "bff"), chain).block();
        MockServerWebExchange third = post("/api/v1/auth/otp", "bff");
        filter.filter(third, chain).block();

        assertThat(reached.get()).isEqualTo(2);
        assertThat(third.getResponse().getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(third.getResponse().getHeaders().getFirst("Retry-After")).isEqualTo("60");
        assertThat(third.getResponse().getBodyAsString().block()).contains("RATE_LIMITED");
    }

    @Test
    void anotherClientIsNotAffectedAndSendAndCheckRoutesHaveSeparateBudgets() {
        PlatformAuthRateLimitWebFilter filter = filter(1, 1);
        filter.filter(post("/api/v1/auth/otp", "bff-a"), chain).block();
        MockServerWebExchange sameClient = post("/api/v1/auth/otp", "bff-a");
        filter.filter(sameClient, chain).block();
        assertThat(sameClient.getResponse().getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);

        MockServerWebExchange other = post("/api/v1/auth/otp", "bff-b");
        filter.filter(other, chain).block();
        MockServerWebExchange login = post("/api/v1/auth/login", "bff-a");
        filter.filter(login, chain).block();

        assertThat(other.getResponse().getStatusCode()).isNull();
        assertThat(login.getResponse().getStatusCode()).isNull();
        assertThat(reached.get()).isEqualTo(3);
    }

    @Test
    void routesOutsideTheListAndNonPostCallsAreNotCounted() {
        PlatformAuthRateLimitWebFilter filter = filter(1, 1);
        for (int i = 0; i < 5; i++) {
            filter.filter(post("/api/v1/auth/logout", "bff"), chain).block();
            filter.filter(MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/auth/me/workspaces")
                    .header("X-Client-Id", "bff").build()), chain).block();
        }
        assertThat(reached.get()).isEqualTo(10);
    }

    @Test
    void disabledFilterLetsEverythingThrough() {
        TntPlatformGatewayProperties.RateLimit rl = new TntPlatformGatewayProperties.RateLimit();
        rl.setEnabled(false);
        rl.setSensitivePerMinute(1);
        PlatformAuthRateLimitWebFilter filter = new PlatformAuthRateLimitWebFilter(new InMemoryRateLimiter(), rl, new ObjectMapper().findAndRegisterModules());
        for (int i = 0; i < 4; i++) {
            filter.filter(post("/api/v1/auth/otp", "bff"), chain).block();
        }
        assertThat(reached.get()).isEqualTo(4);
    }
}
