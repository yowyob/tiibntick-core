package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.api.ApiResponse;
import com.yowyob.tiibntick.common.api.ErrorDetail;
import com.yowyob.tiibntick.common.net.ClientAddress;
import com.yowyob.tiibntick.common.ratelimit.RateLimiter;
import com.yowyob.tiibntick.core.platformgateway.config.TntPlatformGatewayProperties;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;

/**
 * Throttles the authentication routes the platform backends proxy to the Kernel (audit SEC-013): login, OTP,
 * password reset, verifications. The Kernel limits per account, but every call reaches it with the BFF's key, so
 * without a ceiling here a loop or a flood is paid in SMS/e-mails and in Kernel load.
 *
 * <p>Two budgets, per (platform client, caller address) — see {@link TntPlatformGatewayProperties.RateLimit}:
 * routes that <b>send</b> something (cost) and routes that <b>check</b> a secret. Runs after
 * {@link PlatformApiKeyWebFilter} (the platform client is authenticated), so unauthenticated floods are handled by
 * the key-failure lockout there. Answers {@code 429 RATE_LIMITED} with {@code Retry-After}.
 */
public class PlatformAuthRateLimitWebFilter implements WebFilter {

    static final String BUCKET_SENSITIVE = "platform-auth-send";
    static final String BUCKET_CREDENTIAL = "platform-auth-check";
    private static final Duration WINDOW = Duration.ofMinutes(1);

    /** Routes that send a code or a message. */
    private static final Set<String> SENSITIVE = Set.of(
            "/api/v1/auth/otp", "/api/v1/auth/forgot-password", "/api/v1/auth/password-reset/issue",
            "/api/v1/auth/phone-verification/request", "/api/v1/auth/email-verification/request",
            "/api/v1/auth/email-verification/resend", "/api/v1/auth/identity-migration/challenge",
            "/api/v1/auth/mfa/disable/challenge", "/api/v1/auth/sign-up", "/api/v1/auth/register");
    /** Routes that check a secret or a code. */
    private static final Set<String> CREDENTIAL = Set.of(
            "/api/v1/auth/login", "/api/v1/auth/login/mfa/confirm", "/api/v1/auth/otp/verify",
            "/api/v1/auth/reset-password", "/api/v1/auth/identify", "/api/v1/auth/discover-contexts",
            "/api/v1/auth/phone-verification/confirm", "/api/v1/auth/email-verification/confirm",
            "/api/v1/auth/mfa/confirm", "/api/v1/auth/change-password", "/api/v1/auth/refresh",
            "/api/v1/auth/identity-migration/confirm", "/api/v1/auth/captcha/verify");

    private final RateLimiter limiter;
    private final TntPlatformGatewayProperties.RateLimit properties;
    private final ObjectMapper objectMapper;

    public PlatformAuthRateLimitWebFilter(RateLimiter limiter, TntPlatformGatewayProperties.RateLimit properties,
                                          ObjectMapper objectMapper) {
        this.limiter = limiter;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (!properties.isEnabled() || exchange.getRequest().getMethod() != HttpMethod.POST) {
            return chain.filter(exchange);
        }
        String path = exchange.getRequest().getPath().value();
        String bucket;
        int max;
        if (SENSITIVE.contains(path)) {
            bucket = BUCKET_SENSITIVE;
            max = properties.getSensitivePerMinute();
        } else if (CREDENTIAL.contains(path)) {
            bucket = BUCKET_CREDENTIAL;
            max = properties.getCredentialPerMinute();
        } else {
            return chain.filter(exchange);
        }
        String clientId = exchange.getRequest().getHeaders().getFirst("X-Client-Id");
        String subject = (clientId == null ? "-" : clientId) + '|' + ClientAddress.resolve(exchange.getRequest());
        return limiter.tryAcquire(bucket, subject, max, WINDOW)
                .flatMap(allowed -> allowed ? chain.filter(exchange) : tooMany(exchange));
    }

    private Mono<Void> tooMany(ServerWebExchange exchange) {
        ApiResponse<Void> body = ApiResponse.error(
                ErrorDetail.of("RATE_LIMITED", "Too many attempts, retry in a minute"), null);
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (Exception e) {
            bytes = "{\"status\":\"ERROR\"}".getBytes(StandardCharsets.UTF_8);
        }
        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        exchange.getResponse().getHeaders().set("Retry-After", String.valueOf(WINDOW.toSeconds()));
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        DataBufferFactory bufferFactory = exchange.getResponse().bufferFactory();
        return exchange.getResponse().writeWith(Mono.just(bufferFactory.wrap(bytes)));
    }
}
