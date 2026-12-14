package com.yowyob.tiibntick.core.agency.org.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * HTTP client for platform cores (delivery, inventory, billing, resource, onboarding gateway).
 * Consumed by agency-back-core modules — never by the BFF directly.
 *
 * <p>{@code /api/v1/onboarding/**} requires platform {@code X-Client-Id}/{@code X-Api-Key}
 * with scope {@code ONBOARDING:*} (see {@code TntPlatformGatewaySecurityConfig}). The inbound
 * admin JWT is still forwarded for Kernel orchestration.
 */
@Configuration
public class AgencyPlatformClientConfig {

    private static final Logger log = LoggerFactory.getLogger(AgencyPlatformClientConfig.class);

    @Value("${tnt.agency.platform.base-url:${tnt.core.base-url:http://localhost:8080}}")
    private String platformBaseUrl;

    /** Prefer platform-specific key, then the Agency gateway pair already used in docker-compose. */
    @Value("${tnt.agency.platform.api-key:${TNT_AGENCY_API_KEY:${tnt.core.api-key:}}}")
    private String apiKey;

    @Value("${tnt.agency.platform.client-id:${TNT_AGENCY_CLIENT_ID:${tnt.core.client-id:agency-back-core}}}")
    private String clientId;

    @Bean("agencyPlatformWebClient")
    public WebClient agencyPlatformWebClient(WebClient.Builder builder) {
        String key = apiKey == null ? "" : apiKey.trim();
        String id = clientId == null ? "" : clientId.trim();
        if (key.isBlank()) {
            log.error(
                    "tnt.agency.platform.api-key / TNT_AGENCY_API_KEY is empty — "
                            + "POST /api/v1/onboarding/agency/** will return 401 (scope ONBOARDING). "
                            + "Set TNT_AGENCY_PLATFORM_API_KEY or TNT_AGENCY_API_KEY on the Core.");
        } else {
            log.info(
                    "agencyPlatformWebClient ready baseUrl={} clientId={} apiKey=***{}",
                    normalizeBaseUrl(platformBaseUrl),
                    id.isBlank() ? "(blank)" : id,
                    key.length() <= 4 ? "****" : key.substring(key.length() - 4));
        }

        WebClient.Builder configured = builder
                .clone()
                .baseUrl(normalizeBaseUrl(platformBaseUrl))
                .filter(propagateBearerToken());
        if (!key.isBlank()) {
            configured = configured.defaultHeader("X-Api-Key", key);
        }
        if (!id.isBlank()) {
            configured = configured.defaultHeader("X-Client-Id", id);
        }
        return configured.build();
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
