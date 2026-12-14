package com.yowyob.tiibntick.core.linkback.adapter.in.web.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.platformgateway.application.service.PlatformClientAuditRecorder;
import com.yowyob.tiibntick.core.platformgateway.application.service.PlatformClientAuthenticationService;
import com.yowyob.tiibntick.core.platformgateway.domain.exception.TntPlatformGatewayException;
import com.yowyob.tiibntick.core.platformgateway.domain.model.AuditOutcome;
import com.yowyob.tiibntick.core.platformgateway.domain.model.Environment;
import com.yowyob.tiibntick.core.platformgateway.domain.model.PlatformClientApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The Link platform-key filter: valid key + LINK scope passes and records the client without touching the
 * security context; everything else is refused and audited; an error raised further down the chain is never
 * mistaken for a credential failure.
 */
@ExtendWith(MockitoExtension.class)
class LinkPlatformKeyWebFilterTest {

    private static final String PATH = "/api/v1/platform/link/nodes/nearby";

    @Mock PlatformClientAuthenticationService authenticationService;
    @Mock PlatformClientAuditRecorder auditRecorder;

    private LinkPlatformKeyWebFilter filter;

    @BeforeEach
    void setUp() {
        filter = new LinkPlatformKeyWebFilter(authenticationService, auditRecorder, new ObjectMapper());
    }

    private static PlatformClientApplication client(String... scopes) {
        return new PlatformClientApplication(UUID.randomUUID(), "link-dev-test", "LINK", Environment.DEV, Set.of(scopes));
    }

    private static MockServerWebExchange exchange(MockServerHttpRequest.BaseBuilder<?> request) {
        return MockServerWebExchange.from(request.build());
    }

    private static MockServerHttpRequest.BaseBuilder<?> get() {
        return MockServerHttpRequest.get(PATH).header("X-Client-Id", "link-dev-test").header("X-Api-Key", "secret");
    }

    @Test
    void letsAValidLinkClientThroughAndRecordsItWithoutTouchingTheSecurityContext() {
        PlatformClientApplication linkClient = client("LINK:*");
        when(authenticationService.authenticate("link-dev-test", "secret")).thenReturn(Mono.just(linkClient));
        MockServerWebExchange exchange = exchange(get());
        AtomicBoolean chainCalled = new AtomicBoolean();
        WebFilterChain chain = ex -> Mono.fromRunnable(() -> chainCalled.set(true));

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(chainCalled).isTrue();
        assertThat(exchange.<PlatformClientApplication>getAttribute(LinkPlatformKeyWebFilter.CLIENT_ATTRIBUTE))
                .isSameAs(linkClient);
        verify(auditRecorder).record(eq(linkClient.id()), eq("link-dev-test"), eq(PATH), eq("GET"),
                eq(AuditOutcome.SUCCESS), any(), any());
    }

    @Test
    void acceptsTheGlobalWildcardScopeEveryLivePlatformClientHasToday() {
        when(authenticationService.authenticate("link-dev-test", "secret")).thenReturn(Mono.just(client("*")));
        AtomicBoolean chainCalled = new AtomicBoolean();

        StepVerifier.create(filter.filter(exchange(get()), ex -> Mono.fromRunnable(() -> chainCalled.set(true))))
                .verifyComplete();

        assertThat(chainCalled).isTrue();
    }

    @Test
    void refusesAValidClientThatIsNotGrantedTheLinkScope() {
        PlatformClientApplication other = client("AUTH:*", "SSO:*");
        when(authenticationService.authenticate("link-dev-test", "secret")).thenReturn(Mono.just(other));
        MockServerWebExchange exchange = exchange(get());
        AtomicBoolean chainCalled = new AtomicBoolean();

        StepVerifier.create(filter.filter(exchange, ex -> Mono.fromRunnable(() -> chainCalled.set(true))))
                .verifyComplete();

        assertThat(chainCalled).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verify(auditRecorder).record(eq(other.id()), eq("link-dev-test"), eq(PATH), eq("GET"),
                eq(AuditOutcome.FORBIDDEN_SCOPE), any(), any());
    }

    @Test
    void refusesAnInvalidKeyWith401AndAuditsIt() {
        when(authenticationService.authenticate("link-dev-test", "secret"))
                .thenReturn(Mono.error(TntPlatformGatewayException.unauthorized("Invalid X-Client-Id / X-Api-Key")));
        MockServerWebExchange exchange = exchange(get());
        AtomicBoolean chainCalled = new AtomicBoolean();

        StepVerifier.create(filter.filter(exchange, ex -> Mono.fromRunnable(() -> chainCalled.set(true))))
                .verifyComplete();

        assertThat(chainCalled).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(auditRecorder).record(isNull(), eq("link-dev-test"), eq(PATH), eq("GET"),
                eq(AuditOutcome.INVALID_KEY), any(), any());
    }

    @Test
    void refusesARequestWithoutAnyClientIdAndAuditsItAsUnknownClient() {
        when(authenticationService.authenticate(isNull(), isNull()))
                .thenReturn(Mono.error(TntPlatformGatewayException.unauthorized("Missing X-Client-Id / X-Api-Key")));
        MockServerWebExchange exchange = exchange(MockServerHttpRequest.get(PATH));

        StepVerifier.create(filter.filter(exchange, ex -> Mono.error(new AssertionError("must not be reached"))))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(auditRecorder).record(isNull(), isNull(), eq(PATH), eq("GET"),
                eq(AuditOutcome.UNKNOWN_CLIENT), any(), any());
    }

    @Test
    void doesNotAuthenticateACorsPreflight() {
        MockServerWebExchange exchange = exchange(MockServerHttpRequest.options(PATH));
        AtomicBoolean chainCalled = new AtomicBoolean();

        StepVerifier.create(filter.filter(exchange, ex -> Mono.fromRunnable(() -> chainCalled.set(true))))
                .verifyComplete();

        assertThat(chainCalled).isTrue();
        verifyNoInteractions(authenticationService, auditRecorder);
    }

    @Test
    void anErrorRaisedFurtherDownTheChainIsNotTurnedIntoA401() {
        when(authenticationService.authenticate("link-dev-test", "secret")).thenReturn(Mono.just(client("LINK:*")));
        MockServerWebExchange exchange = exchange(get());
        TntPlatformGatewayException downstream = TntPlatformGatewayException.unauthorized("raised by a controller");

        StepVerifier.create(filter.filter(exchange, ex -> Mono.error(downstream)))
                .expectErrorMatches(error -> error == downstream)
                .verify();

        verify(auditRecorder, never()).record(any(), any(), any(), any(), eq(AuditOutcome.INVALID_KEY), any(), any());
        assertThat(exchange.getResponse().getStatusCode()).isNotEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
