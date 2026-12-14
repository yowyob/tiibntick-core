package com.yowyob.tiibntick.core.linkback.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.platformgateway.application.service.PlatformClientAuditRecorder;
import com.yowyob.tiibntick.core.platformgateway.application.service.PlatformClientAuthenticationService;
import com.yowyob.tiibntick.core.platformgateway.domain.exception.TntPlatformGatewayException;
import com.yowyob.tiibntick.core.platformgateway.domain.model.Environment;
import com.yowyob.tiibntick.core.platformgateway.domain.model.PlatformClientApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.config.EnableWebFlux;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Proves the composition of {@link LinkSecurityConfig} inside a real reactive Spring Security chain — the part
 * the unit test of the key filter cannot show: that the end user's JWT, not the platform key, is the
 * authentication the controllers see ({@code @CurrentUser} reads it the same way), that the two public routes
 * stay public, and that the gateway's own {@code /api/v1/platform/**} chain (Market) is left alone.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = LinkSecurityChainTest.TestApp.class)
class LinkSecurityChainTest {

    private static final String BASE = "/api/v1/platform/link";
    private static final String TENANT = "7b1c1e0e-5f0a-4b7e-9d77-0c9f3f6a1111";
    private static final String ACTOR = "e5986c75-1147-4af6-baf1-c97e308a477e";

    @Autowired ApplicationContext context;
    @Autowired PlatformClientAuthenticationService authenticationService;

    private WebTestClient client;

    @BeforeEach
    void setUp() {
        Mockito.reset(authenticationService);
        client = WebTestClient.bindToApplicationContext(context).build();
        // "link-dev" holds the LINK scope, "auth-only" does not; any other pair is refused.
        // any() also matches null: the real service answers a missing header with an "unauthorized" error.
        when(authenticationService.authenticate(any(), any())).thenAnswer(invocation -> {
            String id = invocation.getArgument(0);
            String key = invocation.getArgument(1);
            if ("link-dev".equals(id) && "good-key".equals(key)) return Mono.just(platformClient("LINK:*"));
            if ("auth-only".equals(id) && "good-key".equals(key)) return Mono.just(platformClient("AUTH:*"));
            return Mono.error(TntPlatformGatewayException.unauthorized("Invalid X-Client-Id / X-Api-Key"));
        });
    }

    private static PlatformClientApplication platformClient(String... scopes) {
        return new PlatformClientApplication(UUID.randomUUID(), "link-dev", "LINK", Environment.DEV, Set.of(scopes));
    }

    private WebTestClient.RequestHeadersSpec<?> asLinkBackend(String path) {
        return client.get().uri(BASE + path).header("X-Client-Id", "link-dev").header("X-Api-Key", "good-key");
    }

    @Test
    void refusesARequestWithoutPlatformCredentials() {
        client.get().uri(BASE + "/health").exchange().expectStatus().isUnauthorized();
        client.get().uri(BASE + "/whoami").header("Authorization", "Bearer good-jwt").exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void refusesAWrongApiKeyEvenWithAValidUserToken() {
        client.get().uri(BASE + "/whoami")
                .header("X-Client-Id", "link-dev").header("X-Api-Key", "wrong")
                .header("Authorization", "Bearer good-jwt")
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void refusesAPlatformClientThatIsNotGrantedTheLinkScope() {
        client.get().uri(BASE + "/whoami")
                .header("X-Client-Id", "auth-only").header("X-Api-Key", "good-key")
                .header("Authorization", "Bearer good-jwt")
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void protectedEndpointNeedsTheUserTokenNotJustTheBackendKey() {
        asLinkBackend("/whoami").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void protectedEndpointRejectsAnInvalidUserToken() {
        asLinkBackend("/whoami").header("Authorization", "Bearer not-a-valid-jwt").exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void theUsersTokenIsTheIdentityTheControllersSee() {
        asLinkBackend("/whoami").header("Authorization", "Bearer good-jwt").exchange()
                .expectStatus().isOk()
                .expectBody()
                // The JWT's authentication, with the tenant and actor of the token...
                .jsonPath("$.type").isEqualTo("JwtAuthenticationToken")
                .jsonPath("$.name").isEqualTo(ACTOR)
                .jsonPath("$.authorities[?(@ == 'TENANT_" + TENANT + "')]").exists()
                .jsonPath("$.authorities[?(@ == 'ACTOR_" + ACTOR + "')]").exists()
                // ...and NOT the platform client's scopes leaking in as user authorities.
                .jsonPath("$.authorities[?(@ == 'LINK:*')]").doesNotExist();
    }

    @Test
    void healthAndParcelTrackingNeedOnlyTheBackendKey() {
        asLinkBackend("/health").exchange().expectStatus().isOk();
        asLinkBackend("/parcels/track/ABC123").exchange().expectStatus().isOk()
                .expectBody(String.class).isEqualTo("tracked:ABC123");
    }

    @Test
    void publicRoutesStillRequireTheBackendKey() {
        client.get().uri(BASE + "/parcels/track/ABC123").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void theGatewayChainOfOtherProductsIsNotCapturedByLinkSecurity() {
        // Stand-in for the gateway's @Order(10) /api/v1/platform/** chain: it must still answer for Market.
        client.get().uri("/api/v1/platform/market/ping").exchange().expectStatus().isOk()
                .expectBody(String.class).isEqualTo("market-chain");
    }

    // ── minimal application: Link security + stand-ins for what the real application provides ──

    @Configuration
    @EnableWebFlux
    @EnableWebFluxSecurity
    @Import(LinkSecurityConfig.class)
    static class TestApp {

        @Bean PlatformClientAuthenticationService authenticationService() {
            return mock(PlatformClientAuthenticationService.class);
        }

        @Bean PlatformClientAuditRecorder auditRecorder() {
            return mock(PlatformClientAuditRecorder.class);
        }

        @Bean("platformGatewayObjectMapper") ObjectMapper platformGatewayObjectMapper() {
            return new ObjectMapper();
        }

        /** Stands in for tnt-bootstrap's tntJwtAuthenticationConverter: authorities come from the token. */
        @Bean ReactiveJwtAuthenticationConverter tntJwtAuthenticationConverter() {
            ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
            converter.setJwtGrantedAuthoritiesConverter(jwt -> Flux.fromIterable(jwt.getClaimAsStringList("authorities"))
                    .<GrantedAuthority>map(SimpleGrantedAuthority::new));
            converter.setPrincipalClaimName("sub");
            return converter;
        }

        @Bean ReactiveJwtDecoder jwtDecoder() {
            return token -> {
                if (!"good-jwt".equals(token)) return Mono.error(new BadJwtException("invalid token"));
                Instant now = Instant.now();
                return Mono.just(Jwt.withTokenValue(token).header("alg", "none")
                        .subject(ACTOR)
                        .claim("authorities", List.of("TENANT_" + TENANT, "ACTOR_" + ACTOR))
                        .issuedAt(now).expiresAt(now.plusSeconds(600)).build());
            };
        }

        /** Stand-in for the gateway's @Order(10) chain, which must keep serving the other platforms. */
        @Bean
        @Order(10)
        SecurityWebFilterChain gatewayStandIn(ServerHttpSecurity http) {
            return http.securityMatcher(ServerWebExchangeMatchers.pathMatchers("/api/v1/platform/**"))
                    .csrf(ServerHttpSecurity.CsrfSpec::disable)
                    .authorizeExchange(ex -> ex.anyExchange().permitAll())
                    .build();
        }

        @Bean TestEndpoints testEndpoints() {
            return new TestEndpoints();
        }
    }

    @RestController
    static class TestEndpoints {

        @GetMapping(BASE + "/health")
        Mono<String> health() {
            return Mono.just("UP");
        }

        @GetMapping(BASE + "/parcels/track/{code}")
        Mono<String> track(@PathVariable String code) {
            return Mono.just("tracked:" + code);
        }

        @GetMapping(BASE + "/whoami")
        Mono<Map<String, Object>> whoami() {
            return ReactiveSecurityContextHolder.getContext().map(ctx -> Map.of(
                    "type", ctx.getAuthentication().getClass().getSimpleName(),
                    "name", ctx.getAuthentication().getName(),
                    "authorities", ctx.getAuthentication().getAuthorities().stream()
                            .map(GrantedAuthority::getAuthority).sorted().toList()));
        }

        @GetMapping("/api/v1/platform/market/ping")
        Mono<String> marketPing() {
            return Mono.just("market-chain");
        }
    }
}
