package com.yowyob.tiibntick.core.agency.org.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * HTTP client for platform cores (delivery, inventory, billing, resource, onboarding gateway).
 * Consumed by agency-back-core modules — never by the BFF directly.
 *
 * <p>{@code /api/v1/onboarding/**} requires platform {@code X-Client-Id}/{@code X-Api-Key}
 * with scope {@code ONBOARDING:*} (see {@code TntPlatformGatewaySecurityConfig}). The inbound
 * admin JWT is still forwarded for Kernel orchestration.
 *
 * <p>Important: {@code application.yml} often binds {@code tnt.agency.platform.api-key} to an
 * empty string when {@code TNT_AGENCY_PLATFORM_API_KEY} is unset. Spring {@code @Value} defaults
 * do not run for empty values — we resolve the first non-blank candidate via {@link Environment}.
 */
@Configuration
public class AgencyPlatformClientConfig {

    private static final Logger log = LoggerFactory.getLogger(AgencyPlatformClientConfig.class);

    /** Audit 2026-12-25 (LMA-027): the client had no timeout at all, so a stuck Core held the caller for ever. */
    static final int DEFAULT_CONNECT_TIMEOUT_MS = 3_000;
    static final int DEFAULT_RESPONSE_TIMEOUT_MS = 30_000;

    private final Environment env;

    public AgencyPlatformClientConfig(Environment env) {
        this.env = env;
    }

    @Bean("agencyPlatformWebClient")
    public WebClient agencyPlatformWebClient(WebClient.Builder builder) {
        // Prefer explicit env vars BEFORE yaml-bound properties:
        // - api-key yaml often resolves to "" (empty still "set" for @Value)
        // - client-id yaml defaults to literal "agency-back-core" which is NOT a real
        //   platform client → would 401 even when TNT_AGENCY_CLIENT_ID is present
        String baseUrl = firstNonBlank(
                env.getProperty("TNT_AGENCY_PLATFORM_BASE_URL"),
                env.getProperty("tnt.agency.platform.base-url"),
                env.getProperty("tnt.core.base-url"),
                "http://localhost:8080");
        String apiKey = firstNonBlank(
                env.getProperty("TNT_AGENCY_PLATFORM_API_KEY"),
                env.getProperty("TNT_AGENCY_API_KEY"),
                env.getProperty("tnt.agency.platform.api-key"),
                env.getProperty("tnt.agency.api-key"),
                env.getProperty("tnt.core.api-key"));
        String clientId = firstNonBlank(
                env.getProperty("TNT_AGENCY_PLATFORM_CLIENT_ID"),
                env.getProperty("TNT_AGENCY_CLIENT_ID"),
                ignoreDefault(env.getProperty("tnt.agency.platform.client-id"), "agency-back-core"),
                env.getProperty("tnt.agency.client-id"),
                ignoreDefault(env.getProperty("tnt.core.client-id"), "agency-back-core"));

        if (apiKey.isBlank()) {
            log.error(
                    "No platform API key resolved (tnt.agency.platform.api-key / "
                            + "TNT_AGENCY_PLATFORM_API_KEY / TNT_AGENCY_API_KEY). "
                            + "POST /api/v1/onboarding/agency/** will return 401 (scope ONBOARDING).");
        } else {
            log.info(
                    "agencyPlatformWebClient ready baseUrl={} clientId={} apiKey=***{}",
                    normalizeBaseUrl(baseUrl),
                    clientId.isBlank() ? "(blank)" : clientId,
                    apiKey.length() <= 4 ? "****" : apiKey.substring(apiKey.length() - 4));
        }

        WebClient.Builder configured = builder
                .clone()
                .clientConnector(connector(
                        env.getProperty("tnt.agency.platform.connect-timeout-ms", Integer.class, DEFAULT_CONNECT_TIMEOUT_MS),
                        env.getProperty("tnt.agency.platform.response-timeout-ms", Integer.class, DEFAULT_RESPONSE_TIMEOUT_MS)))
                .baseUrl(normalizeBaseUrl(baseUrl))
                .filter(propagateBearerToken());
        if (!apiKey.isBlank()) {
            configured = configured.defaultHeader("X-Api-Key", apiKey);
        }
        if (!clientId.isBlank()) {
            configured = configured.defaultHeader("X-Client-Id", clientId);
        }
        return configured.build();
    }

    /** Connection, response and idle read/write limits shared by every Agency call to the Core. */
    static ReactorClientHttpConnector connector(int connectTimeoutMs, int responseTimeoutMs) {
        int connect = Math.max(100, connectTimeoutMs);
        int response = Math.max(1_000, responseTimeoutMs);
        int idleSeconds = Math.max(1, (response + 999) / 1_000);
        return new ReactorClientHttpConnector(HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connect)
                .responseTimeout(Duration.ofMillis(response))
                .doOnConnected(c -> c
                        .addHandlerLast(new ReadTimeoutHandler(idleSeconds, TimeUnit.SECONDS))
                        .addHandlerLast(new WriteTimeoutHandler(idleSeconds, TimeUnit.SECONDS))));
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }

    /** Treat yaml placeholder defaults as unset so real TNT_AGENCY_* env can win. */
    private static String ignoreDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.equals(defaultValue) ? null : trimmed;
    }

    private static ExchangeFilterFunction propagateBearerToken() {
        return (request, next) -> ReactiveSecurityContextHolder.getContext()
                .mapNotNull(ctx -> {
                    Authentication auth = ctx.getAuthentication();
                    if (auth instanceof JwtAuthenticationToken jwt) {
                        return jwt.getToken().getTokenValue();
                    }
                    return null;
                })
                .map(token -> ClientRequest.from(request)
                        .headers(h -> h.setBearerAuth(token))
                        .build())
                .defaultIfEmpty(request)
                .flatMap(next::exchange);
    }

    private static String normalizeBaseUrl(String url) {
        if (url == null || url.isBlank()) {
            return "http://localhost:8080";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
