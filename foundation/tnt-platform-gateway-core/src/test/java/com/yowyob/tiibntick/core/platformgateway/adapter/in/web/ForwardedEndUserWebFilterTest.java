package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * D-231: the person behind a platform backend's call. A valid forwarded token becomes the authentication of the
 * controllers; an absent, invalid or irrelevant one leaves the platform client in place, never a guess.
 */
@DisplayName("ForwardedEndUserWebFilter — the end user forwarded by a platform backend")
class ForwardedEndUserWebFilterTest {

    private final ReactiveJwtDecoder decoder = mock(ReactiveJwtDecoder.class);
    private final AbstractAuthenticationToken user = new TestingAuthenticationToken("user-42", "n/a", "ROLE_CLIENT");
    private final ForwardedEndUserWebFilter filter = new ForwardedEndUserWebFilter(decoder, jwt -> Mono.just(user));
    private final Authentication platform = new TestingAuthenticationToken("platform-client", "n/a", "MARKET:*");

    @BeforeEach
    void authenticated() {
        user.setAuthenticated(true);
        platform.setAuthenticated(true);
    }

    private Authentication seenBy(MockServerHttpRequest request) {
        AtomicReference<Authentication> seen = new AtomicReference<>();
        filter.filter(MockServerWebExchange.from(request), ex -> ReactiveSecurityContextHolder.getContext()
                        .map(SecurityContext::getAuthentication).doOnNext(seen::set).then())
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(platform)).block();
        return seen.get();
    }

    private static Jwt jwt() {
        return Jwt.withTokenValue("t").header("alg", "none").subject("user-42")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
    }

    @Test
    @DisplayName("a valid forwarded token becomes the authentication of the platform route")
    void validTokenIsTheUser() {
        when(decoder.decode("good")).thenReturn(Mono.just(jwt()));
        assertThat(seenBy(MockServerHttpRequest.post("/api/v1/platform/market/orders")
                .header("Authorization", "Bearer good").build())).isSameAs(user);
    }

    @Test
    @DisplayName("an invalid or expired token is ignored: the platform client stays, nobody is guessed")
    void invalidTokenIsIgnored() {
        when(decoder.decode(anyString())).thenReturn(Mono.error(new BadJwtException("expired")));
        assertThat(seenBy(MockServerHttpRequest.post("/api/v1/platform/market/orders")
                .header("Authorization", "Bearer forged").build())).isSameAs(platform);
    }

    @Test
    @DisplayName("no token, or a token that is not a Bearer one: untouched, the decoder is not even called")
    void noTokenNoChange() {
        assertThat(seenBy(MockServerHttpRequest.get("/api/v1/platform/market/search").build())).isSameAs(platform);
        assertThat(seenBy(MockServerHttpRequest.get("/api/v1/platform/market/search")
                .header("Authorization", "Basic abc").build())).isSameAs(platform);
        verify(decoder, never()).decode(anyString());
    }

    @Test
    @DisplayName("only /api/v1/platform/** is concerned: the auth, sso and onboarding blocks keep their own identity")
    void otherBlocksAreUntouched() {
        assertThat(seenBy(MockServerHttpRequest.post("/api/v1/auth/logout").header("Authorization", "Bearer good").build()))
                .isSameAs(platform);
        verify(decoder, never()).decode(anyString());
    }
}
