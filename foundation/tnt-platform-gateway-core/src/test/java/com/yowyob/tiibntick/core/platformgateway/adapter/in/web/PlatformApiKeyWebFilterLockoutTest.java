package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.ratelimit.InMemoryRateLimiter;
import com.yowyob.tiibntick.core.platformgateway.application.service.PlatformClientAuditRecorder;
import com.yowyob.tiibntick.core.platformgateway.application.service.PlatformClientAuthenticationService;
import com.yowyob.tiibntick.core.platformgateway.config.TntPlatformGatewayProperties;
import com.yowyob.tiibntick.core.platformgateway.domain.exception.TntPlatformGatewayException;
import com.yowyob.tiibntick.core.platformgateway.domain.model.Environment;
import com.yowyob.tiibntick.core.platformgateway.domain.model.PlatformClientApplication;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * IDF-006 / SEC-013: a caller that keeps presenting rejected keys is answered 429 before any BCrypt work, an honest
 * client of the same address with another client id is not affected, and a valid key keeps working.
 */
class PlatformApiKeyWebFilterLockoutTest {

    private final PlatformClientAuthenticationService authentication = mock(PlatformClientAuthenticationService.class);
    private final PlatformClientAuditRecorder audit = mock(PlatformClientAuditRecorder.class);
    private final WebFilterChain chain = ex -> Mono.empty();

    private PlatformApiKeyWebFilter filter(int failuresPerMinute) {
        TntPlatformGatewayProperties.RateLimit rl = new TntPlatformGatewayProperties.RateLimit();
        rl.setKeyFailuresPerMinute(failuresPerMinute);
        return new PlatformApiKeyWebFilter(authentication, audit, new ObjectMapper(), new InMemoryRateLimiter(), rl);
    }

    private MockServerWebExchange request(String clientId, String key) {
        return MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/auth/me/workspaces")
                .header("X-Client-Id", clientId).header("X-Api-Key", key)
                .remoteAddress(new java.net.InetSocketAddress("10.0.0.9", 5000)).build());
    }

    @Test
    void afterTheCeilingOfFailuresTheAttemptIsRefusedWithoutCheckingTheKeyAgain() {
        when(authentication.authenticate(eq("evil"), any()))
                .thenReturn(Mono.error(TntPlatformGatewayException.unauthorized("bad")));
        PlatformApiKeyWebFilter filter = filter(2);

        MockServerWebExchange first = request("evil", "k1");
        MockServerWebExchange second = request("evil", "k2");
        MockServerWebExchange third = request("evil", "k3");
        filter.filter(first, chain).block();
        filter.filter(second, chain).block();
        filter.filter(third, chain).block();

        assertThat(first.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(second.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(third.getResponse().getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        verify(authentication, times(2)).authenticate(eq("evil"), any());
    }

    @Test
    void anotherClientIdFromTheSameAddressAndValidKeysAreNotLockedOut() {
        when(authentication.authenticate(eq("evil"), any()))
                .thenReturn(Mono.error(TntPlatformGatewayException.unauthorized("bad")));
        when(authentication.authenticate(eq("honest"), eq("good")))
                .thenReturn(Mono.just(new PlatformClientApplication(UUID.randomUUID(), "honest", "GO",
                        Environment.PROD, Set.of("AUTH:*"))));
        PlatformApiKeyWebFilter filter = filter(1);

        filter.filter(request("evil", "k1"), chain).block();
        MockServerWebExchange lockedOut = request("evil", "k2");
        filter.filter(lockedOut, chain).block();
        MockServerWebExchange honest = request("honest", "good");
        filter.filter(honest, chain).block();

        assertThat(lockedOut.getResponse().getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(honest.getResponse().getStatusCode()).isNull();
    }
}
