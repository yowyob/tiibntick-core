package com.yowyob.tiibntick.core.auth.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * One answer for {@code IDENTITY_REQUIRED} in every module (D-332): 403 with {@code code} and {@code scope} at the root of
 * the body, where the apps read them. The same two values stay under {@code properties} (where some modules put them
 * before), so no client written for the old shape breaks. Runs before the module advisors that handle
 * {@code ResponseStatusException} and would otherwise drop the code.
 */
@RestControllerAdvice
@Order(5)
public class IdentityRequiredExceptionHandler {

    public static final String CODE = "IDENTITY_REQUIRED";

    @ExceptionHandler(IdentityRequiredException.class)
    public Mono<ResponseEntity<Map<String, Object>>> handle(IdentityRequiredException ex, ServerWebExchange exchange) {
        return Mono.just(ResponseEntity.status(HttpStatus.FORBIDDEN).body(body(ex, exchange.getRequest().getPath().value())));
    }

    @ExceptionHandler(com.yowyob.tiibntick.core.auth.domain.exception.TermsRequiredException.class)
    public Mono<ResponseEntity<Map<String, Object>>> handleTerms(
            com.yowyob.tiibntick.core.auth.domain.exception.TermsRequiredException ex, ServerWebExchange exchange) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", HttpStatus.FORBIDDEN.value());
        body.put("error", HttpStatus.FORBIDDEN.getReasonPhrase());
        body.put("message", ex.getReason());
        body.put("path", exchange.getRequest().getPath().value());
        body.put("code", "TERMS_REQUIRED");
        body.put("termsVersion", ex.termsVersion());
        body.put("properties", Map.of("code", "TERMS_REQUIRED", "termsVersion", ex.termsVersion()));
        return Mono.just(ResponseEntity.status(HttpStatus.FORBIDDEN).body(body));
    }

    static Map<String, Object> body(IdentityRequiredException ex, String path) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", HttpStatus.FORBIDDEN.value());
        body.put("error", HttpStatus.FORBIDDEN.getReasonPhrase());
        body.put("message", ex.getReason());
        body.put("path", path);
        body.put("code", CODE);
        body.put("scope", ex.scope().name());
        body.put("properties", Map.of("code", CODE, "scope", ex.scope().name()));
        return body;
    }
}
