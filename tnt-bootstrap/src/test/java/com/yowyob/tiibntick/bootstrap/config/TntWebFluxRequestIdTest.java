package com.yowyob.tiibntick.bootstrap.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("BOOT-015 — request id and tenant reach the log context")
class TntWebFluxRequestIdTest {

    private final TntWebFluxConfig config = new TntWebFluxConfig();

    @Test
    @DisplayName("an unsafe X-Request-Id is replaced; a safe one is kept; the id is returned in the response")
    void requestIdIsSanitisedAndReturned() {
        assertThat(TntWebFluxConfig.requestIdFrom("abc-123_X.9")).isEqualTo("abc-123_X.9");
        assertThat(TntWebFluxConfig.requestIdFrom("evil\nINFO fake line")).isNotEqualTo("evil\nINFO fake line").hasSize(36);
        assertThat(TntWebFluxConfig.requestIdFrom("x".repeat(65))).hasSize(36);
        assertThat(TntWebFluxConfig.requestIdFrom(null)).hasSize(36);

        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/x").header("X-Request-Id", "abc-1"));
        StepVerifier.create(config.requestIdFilter().filter(exchange, e -> Mono.empty())).verifyComplete();
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Request-Id")).isEqualTo("abc-1");
    }

    @Test
    @DisplayName("requestId and tenantId written in the Reactor context are visible in the MDC downstream")
    void contextReachesTheMdc() {
        UUID tenant = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken("u", "n/a", List.of(new SimpleGrantedAuthority("TENANT_" + tenant)));
        AtomicReference<String> seenRequest = new AtomicReference<>(), seenTenant = new AtomicReference<>();
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/x").header("X-Request-Id", "req-42"));

        Mono<Void> chain = config.requestIdFilter().filter(exchange, e ->
                config.tenantLogContextFilter().filter(e, e2 -> Mono.fromRunnable(() -> {
                    seenRequest.set(MDC.get("requestId"));
                    seenTenant.set(MDC.get("tenantId"));
                })));
        StepVerifier.create(chain.contextWrite(ReactiveSecurityContextHolder.withSecurityContext(
                Mono.just(new SecurityContextImpl(auth))))).verifyComplete();

        assertThat(seenRequest.get()).isEqualTo("req-42");
        assertThat(seenTenant.get()).isEqualTo(tenant.toString());
    }
}
