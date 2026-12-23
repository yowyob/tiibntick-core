package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.linkback.application.service.MaasGatewayService;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasScope;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.PathContainer;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shared reading of a relayed request and writing of the MAAS answer (D-236). */
abstract class MaasRelaySupport {

    private final MaasGatewayService gateway;
    private final String prefix;
    private final MaasScope scope;

    MaasRelaySupport(MaasGatewayService gateway, String prefix, MaasScope scope) {
        this.gateway = gateway;
        this.prefix = prefix;
        this.scope = scope;
    }

    Mono<Void> relay(ServerWebExchange exchange) {
        List<String> segments = segmentsAfterPrefix(exchange);
        Map<String, List<String>> query = new LinkedHashMap<>();
        exchange.getRequest().getQueryParams().forEach((k, v) -> query.put(k, List.copyOf(v)));
        String method = exchange.getRequest().getMethod().name();
        String contentType = exchange.getRequest().getHeaders().getFirst(HttpHeaders.CONTENT_TYPE);
        // Only what makes a download resumable or revalidated goes on to MAAS.
        Map<String, String> headers = new LinkedHashMap<>();
        for (String name : List.of(HttpHeaders.RANGE, HttpHeaders.IF_NONE_MATCH, HttpHeaders.IF_MODIFIED_SINCE)) {
            String v = exchange.getRequest().getHeaders().getFirst(name);
            if (v != null && !v.isBlank()) headers.put(name, v);
        }

        return DataBufferUtils.join(exchange.getRequest().getBody(), MaasGatewayService.bodyLimit())
                .map(MaasRelaySupport::bytes)
                .onErrorMap(DataBufferLimitException.class,
                        e -> new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Corps trop volumineux"))
                .defaultIfEmpty(new byte[0])
                .flatMap(body -> gateway.relay(scope, method, segments, query, body, contentType, headers))
                .flatMap(reply -> {
                    var response = exchange.getResponse();
                    response.setRawStatusCode(reply.status());
                    if (reply.contentType() != null) response.getHeaders().set(HttpHeaders.CONTENT_TYPE, reply.contentType());
                    response.getHeaders().set(HttpHeaders.CACHE_CONTROL, reply.cacheControl() == null ? "no-store" : reply.cacheControl());
                    reply.headers().forEach((k, v) -> response.getHeaders().set(k, v));
                    return response.writeWith(reply.body().map(response.bufferFactory()::wrap));
                });
    }

    private List<String> segmentsAfterPrefix(ServerWebExchange exchange) {
        List<String> out = new ArrayList<>();
        boolean after = false;
        int skip = (int) java.util.Arrays.stream(prefix.substring(1).split("/")).count();
        int seen = 0;
        for (PathContainer.Element e : exchange.getRequest().getPath().pathWithinApplication().elements()) {
            if (e instanceof PathContainer.PathSegment s) {
                if (seen++ < skip) continue;
                out.add(s.valueToMatch());
            }
        }
        return out;
    }

    private static byte[] bytes(DataBuffer buffer) {
        byte[] b = new byte[buffer.readableByteCount()];
        buffer.read(b);
        DataBufferUtils.release(buffer);
        return b;
    }
}
