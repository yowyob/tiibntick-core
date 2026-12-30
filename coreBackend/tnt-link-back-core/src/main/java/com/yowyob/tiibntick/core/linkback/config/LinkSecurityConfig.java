package com.yowyob.tiibntick.core.linkback.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.security.LinkPlatformKeyWebFilter;
import com.yowyob.tiibntick.core.platformgateway.application.service.PlatformClientAuditRecorder;
import com.yowyob.tiibntick.core.platformgateway.application.service.PlatformClientAuthenticationService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;

/**
 * Security chain of the Link Core Backend: {@code /api/v1/platform/link/**}, registered at
 * {@code @Order(9)} so it is evaluated before the platform gateway's {@code /api/v1/platform/**} chain
 * ({@code @Order(10)}, which stays untouched and keeps serving Market).
 *
 * <h3>Why Link needs its own chain</h3>
 * The gateway chain authenticates the calling <em>backend</em> only (Client-Id / API key) and never reads a
 * user token. On Link endpoints that left {@code @CurrentUser TntUserIdentity} with a {@code null} tenant and
 * user: tenant-scoped queries came back empty, {@code notifications/me} failed with a 500, and nobody could be
 * recorded as the author of an alert, a bid or a vote (verified live on 2026-11-27: even a bogus bearer token
 * was ignored).
 *
 * <h3>What it enforces</h3>
 * <ol>
 *   <li><b>The platform backend</b> — every request must carry a valid Client-Id / API key granted
 *       {@code LINK:*} ({@link LinkPlatformKeyWebFilter}, which delegates to the gateway's own
 *       {@link PlatformClientAuthenticationService}).</li>
 *   <li><b>The end user</b> — every endpoint except the public ones below needs a valid Kernel JWT, read
 *       with the same {@code tntJwtAuthenticationConverter} bean as the application's main JWT chain (injected
 *       by type, so this module never depends on {@code tnt-bootstrap}). {@code @CurrentUser} then sees the
 *       tenant, actor and user of the token, and no controller needs to change.</li>
 * </ol>
 *
 * <p>Public (backend credentials only, no user token): {@code GET /health}, the
 * {@code GET /public/**} map for visitors and {@code GET /parcels/track/{code}} — the parcel tracking endpoint is public by design, masked and rate
 * limited per IP. A caller must NOT send a bearer token to those two routes: the JWT filter would reject an
 * invalid or expired one even though the route itself needs none.
 *
 * <p>Same pattern as {@code GofpSecurityConfig} (a product Core Backend owning the security chain of its own
 * paths) and as the gateway's {@code @Order(11)} dual-authentication chain, whose converter injection it reuses.
 *
 * @author MANFOUO Braun
 */
@Configuration
@EnableWebFluxSecurity
public class LinkSecurityConfig {

    static final String LINK_BASE_PATH = "/api/v1/platform/link";

    @Bean
    @Order(9)
    public SecurityWebFilterChain linkSecurityWebFilterChain(
            ServerHttpSecurity http,
            PlatformClientAuthenticationService authenticationService,
            PlatformClientAuditRecorder auditRecorder,
            @Qualifier("platformGatewayObjectMapper") ObjectMapper objectMapper,
            ReactiveJwtAuthenticationConverter jwtAuthenticationConverter) {
        return http
                .securityMatcher(ServerWebExchangeMatchers.pathMatchers(LINK_BASE_PATH + "/**"))
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers(HttpMethod.GET, LINK_BASE_PATH + "/health").permitAll()
                        .pathMatchers(HttpMethod.GET, LINK_BASE_PATH + "/parcels/track/*").permitAll()
                        .pathMatchers(HttpMethod.GET, LINK_BASE_PATH + "/public/**").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .addFilterBefore(
                        new LinkPlatformKeyWebFilter(authenticationService, auditRecorder, objectMapper),
                        SecurityWebFiltersOrder.AUTHENTICATION)
                .build();
    }
}
