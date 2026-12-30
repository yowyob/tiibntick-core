package com.yowyob.tiibntick.core.geo.adapter.in.web;

import com.yowyob.tiibntick.core.geo.domain.exception.RelayClosedException;
import com.yowyob.tiibntick.core.geo.domain.exception.RelayFullException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * One answer for {@code RELAY_CLOSED} (D-374) and {@code RELAY_FULL} (D-379) in every module: 409 with the code and the
 * useful data at the root of the body. Runs before the module advisors whose catch-all would otherwise answer 500.
 */
@RestControllerAdvice
@Order(6)
public class RelayOpsExceptionHandler {

    @ExceptionHandler(RelayClosedException.class)
    public Mono<ResponseEntity<Map<String, Object>>> closed(RelayClosedException ex, ServerWebExchange exchange) {
        Map<String, Object> body = base(ex.getMessage(), RelayClosedException.CODE, exchange);
        body.put("relayId", ex.relayId());
        body.put("nextOpening", ex.nextOpening() != null ? ex.nextOpening().toString() : null);
        body.put("closedBecause", ex.closedBecause());
        return Mono.just(ResponseEntity.status(HttpStatus.CONFLICT).body(body));
    }

    @ExceptionHandler(RelayFullException.class)
    public Mono<ResponseEntity<Map<String, Object>>> full(RelayFullException ex, ServerWebExchange exchange) {
        Map<String, Object> body = base(ex.getMessage(), RelayFullException.CODE, exchange);
        body.put("relayId", ex.relayId());
        body.put("capacity", ex.capacity());
        List<Map<String, Object>> nearby = ex.nearby().stream().map(n -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("relayId", n.relayId());
            m.put("name", n.name());
            m.put("distanceKm", n.distanceKm());
            m.put("availableSlots", n.availableSlots());
            m.put("latitude", n.latitude());
            m.put("longitude", n.longitude());
            return m;
        }).toList();
        body.put("nearby", nearby);
        return Mono.just(ResponseEntity.status(HttpStatus.CONFLICT).body(body));
    }

    private static Map<String, Object> base(String message, String code, ServerWebExchange exchange) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", HttpStatus.CONFLICT.value());
        body.put("error", HttpStatus.CONFLICT.getReasonPhrase());
        body.put("message", message);
        body.put("path", exchange.getRequest().getPath().value());
        body.put("code", code);
        return body;
    }
}
