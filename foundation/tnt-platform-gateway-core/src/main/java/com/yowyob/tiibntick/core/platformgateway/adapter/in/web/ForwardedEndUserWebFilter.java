package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Optional;

/**
 * The end user behind a call of a platform backend (decision D-231).
 *
 * <p>A platform backend (Market, Link...) authenticates itself with {@code X-Client-Id}/{@code X-Api-Key}; the person
 * using its screens is a different thing. When the backend also forwards that person's access token
 * ({@code Authorization: Bearer ...}), this filter makes the person the authentication of the rest of the request, so
 * that {@code @CurrentUser}, the tenant and the permission checks all see them, exactly as on a direct call.
 *
 * <p>It runs <b>after</b> the authorization of the chain: the platform client's scope ({@code MARKET:*}...) has already
 * been checked against the client's own authentication, which this filter then replaces for the controllers. Only
 * {@code /api/v1/platform/**} is concerned. A token that is absent, invalid or expired leaves the request exactly as it
 * was (platform client only, no end user): the permission checks of the product then decide what a call without an end
 * user may do (see {@code MarketAccess}); the token is never trusted without its signature being verified.
 */
public class ForwardedEndUserWebFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(ForwardedEndUserWebFilter.class);
    private static final String PREFIX = "/api/v1/platform/";

    private final ReactiveJwtDecoder decoder;
    private final Converter<Jwt, ? extends Mono<? extends AbstractAuthenticationToken>> converter;

    public ForwardedEndUserWebFilter(ReactiveJwtDecoder decoder,
                                     Converter<Jwt, ? extends Mono<? extends AbstractAuthenticationToken>> converter) {
        this.decoder = decoder;
        this.converter = converter;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String header = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (!exchange.getRequest().getPath().value().startsWith(PREFIX)
                || header == null || header.length() < 8 || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return chain.filter(exchange);
        }
        String token = header.substring(7).trim();
        return decoder.decode(token)
                .flatMap(jwt -> Mono.from(converter.convert(jwt)))
                .<Optional<Authentication>>map(Optional::of)
                .onErrorResume(e -> {
                    log.warn("Forwarded end-user token ignored on {}: {}", exchange.getRequest().getPath().value(),
                            e.getClass().getSimpleName());
                    return Mono.just(Optional.empty());
                })
                .defaultIfEmpty(Optional.empty())
                .flatMap(user -> user.isPresent()
                        ? chain.filter(exchange).contextWrite(ReactiveSecurityContextHolder.withAuthentication(user.get()))
                        : chain.filter(exchange));
    }
}
