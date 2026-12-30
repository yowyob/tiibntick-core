package com.yowyob.tiibntick.bootstrap.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.http.codec.json.Jackson2JsonDecoder;
import org.springframework.http.codec.json.Jackson2JsonEncoder;
import org.springframework.web.reactive.config.EnableWebFlux;
import org.springframework.web.reactive.config.WebFluxConfigurer;
import org.springframework.web.server.WebFilter;
import reactor.core.publisher.Hooks;

import java.util.UUID;

/**
 * Global WebFlux configuration for TiiBnTick Core.
 * Configures codecs, ObjectMapper, WebSocket adapter and reactive Hooks.
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Configuration
@EnableWebFlux
public class TntWebFluxConfig implements WebFluxConfigurer {

    @Override
    public void configureHttpMessageCodecs(ServerCodecConfigurer configurer) {
        JsonMapper mapper = tntJsonMapper();
        // Jackson 2 codecs — application DTOs/proxies use com.fasterxml JsonNode, not tools.jackson.
        configurer.defaultCodecs().jackson2JsonEncoder(new Jackson2JsonEncoder(mapper));
        configurer.defaultCodecs().jackson2JsonDecoder(new Jackson2JsonDecoder(mapper));
        configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024);
    }

    /**
     * Configures the Jackson {@link JsonMapper} to be used by Spring WebFlux.
     * Disables FAIL_ON_EMPTY_BEANS to avoid serialization errors for empty beans.
     *
     * @return the configured {@link JsonMapper}
     */
    //@Primary
    @Bean
    public JsonMapper tntJsonMapper() {
        return JsonMapper.builder()
                .findAndAddModules()
                .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
                .visibility(PropertyAccessor.FIELD, Visibility.ANY)
                .visibility(PropertyAccessor.GETTER, Visibility.NONE)
                .visibility(PropertyAccessor.IS_GETTER, Visibility.NONE)
                .build();
    }


    /** A request id sent by a client is kept only when it is a short plain token (no line breaks, no spaces). */
    static final java.util.regex.Pattern SAFE_REQUEST_ID = java.util.regex.Pattern.compile("[A-Za-z0-9._-]{1,64}");

    static String requestIdFrom(String header) {
        return header != null && SAFE_REQUEST_ID.matcher(header).matches() ? header : UUID.randomUUID().toString();
    }

    /**
     * Gives every request an id (the client's when it is a safe token, else a new one), returns it in the response
     * and puts it in the Reactor context, from where it reaches the log lines (audit 2026-12-25, BOOT-015).
     */
    @Bean
    public WebFilter requestIdFilter() {
        return (exchange, chain) -> {
            String finalRequestId = requestIdFrom(exchange.getRequest().getHeaders().getFirst("X-Request-Id"));
            exchange.getResponse().getHeaders().set("X-Request-Id", finalRequestId);
            return chain.filter(exchange)
                    .contextWrite(ctx -> ctx.put("requestId", finalRequestId));
        };
    }

    /** Runs after Spring Security: the tenant of the authenticated caller goes into the context, hence the logs. */
    @Bean
    public WebFilter tenantLogContextFilter() {
        return (exchange, chain) -> org.springframework.security.core.context.ReactiveSecurityContextHolder.getContext()
                .map(c -> c.getAuthentication() == null ? "" : tenantOf(c.getAuthentication()))
                .defaultIfEmpty("")
                .flatMap(tenant -> tenant.isEmpty() ? chain.filter(exchange)
                        : chain.filter(exchange).contextWrite(ctx -> ctx.put("tenantId", tenant)));
    }

    static String tenantOf(org.springframework.security.core.Authentication auth) {
        return auth.getAuthorities().stream()
                .map(org.springframework.security.core.GrantedAuthority::getAuthority)
                .filter(a -> a != null && a.startsWith("TENANT_"))
                .map(a -> a.substring("TENANT_".length()))
                .findFirst().orElse("");
    }

    /**
     * Enable reactor automatic context propagation (e.g., for MDC via Micrometer Tracing).
     * Must be called once at startup.
     */
    static {
        // the two log keys cross from the Reactor context to the MDC around each operator (BOOT-015)
        for (String key : new String[]{"requestId", "tenantId"}) {
            io.micrometer.context.ContextRegistry.getInstance().registerThreadLocalAccessor(key,
                    () -> org.slf4j.MDC.get(key), v -> org.slf4j.MDC.put(key, v), () -> org.slf4j.MDC.remove(key));
        }
        Hooks.enableAutomaticContextPropagation();
    }
}
