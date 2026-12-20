package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import com.yowyob.tiibntick.core.platformgateway.application.port.in.ProxyKernelAuthUseCase;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelApiEnvelope;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelAuthResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.codec.json.Jackson2JsonDecoder;
import org.springframework.http.codec.json.Jackson2JsonEncoder;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The {@code X-Tenant-Id} a platform backend sends on {@code /api/v1/auth/*} reaches the use case, so that it can be
 * relayed to the Kernel (lot C-63). Goes through the real WebFlux request binding, not a direct method call.
 */
class PlatformAuthControllerTenantHeaderTest {

    private static final String TENANT = "0b8f5c1e-3a7d-4e2b-9c61-2f4d8a7e1b30";

    private final ProxyKernelAuthUseCase useCase = mock(ProxyKernelAuthUseCase.class);
    private WebTestClient client;

    @BeforeEach
    void bind() {
        when(useCase.callAuth(any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(new KernelAuthResult(200, new KernelApiEnvelope(true, null, "ok", null, null))));
        client = WebTestClient.bindToController(new PlatformAuthController(useCase))
                .httpMessageCodecs(c -> {
                    c.defaultCodecs().jackson2JsonDecoder(new Jackson2JsonDecoder());
                    c.defaultCodecs().jackson2JsonEncoder(new Jackson2JsonEncoder());
                })
                .build();
    }

    @Test
    void theTenantHeaderReachesTheUseCaseOnEveryPublicAuthRoute() {
        for (String route : List.of("otp", "otp/verify", "identify", "login", "discover-contexts", "select-context",
                "sign-up", "login/mfa/confirm", "register", "refresh")) {
            client.post().uri("/api/v1/auth/" + route)
                    .header("X-Tenant-Id", TENANT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"k\":\"v\"}")
                    .exchange()
                    .expectStatus().isOk();
            verify(useCase).callAuth(eq(HttpMethod.POST), eq("/api/auth/" + route), any(), isNull(), eq(TENANT));
        }
    }

    @Test
    void theTenantHeaderTravelsWithTheBearerOnAuthenticatedRoutes() {
        client.get().uri("/api/v1/auth/me/memberships")
                .header("Authorization", "Bearer a")
                .header("X-Tenant-Id", TENANT)
                .exchange()
                .expectStatus().isOk();

        verify(useCase).callAuth(eq(HttpMethod.GET), eq("/api/auth/me/memberships"), isNull(), eq("Bearer a"), eq(TENANT));
    }

    @Test
    void withoutTheHeaderTheUseCaseReceivesNoTenant() {
        client.post().uri("/api/v1/auth/otp")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"k\":\"v\"}")
                .exchange()
                .expectStatus().isOk();

        verify(useCase).callAuth(eq(HttpMethod.POST), eq("/api/auth/otp"), any(), isNull(), isNull());
    }
}
