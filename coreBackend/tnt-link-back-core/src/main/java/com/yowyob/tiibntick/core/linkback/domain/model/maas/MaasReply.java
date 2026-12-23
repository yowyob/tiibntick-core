package com.yowyob.tiibntick.core.linkback.domain.model.maas;

import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * The answer of MAAS to relay: status, type, cache hint, the few response headers worth keeping ({@code ETag},
 * {@code Last-Modified}, {@code Content-Range}, {@code Accept-Ranges}, {@code Content-Disposition}) and the body as it
 * streams in: nothing is held in memory unless the operation is cached.
 */
public record MaasReply(int status, String contentType, String cacheControl, Map<String, String> headers, Flux<byte[]> body) {

    public MaasReply {
        headers = headers == null ? Map.of() : Map.copyOf(headers);
    }

    public MaasReply withCacheControl(String value) {
        return new MaasReply(status, contentType, value, headers, body);
    }

    public MaasReply withBody(Flux<byte[]> replacement) {
        return new MaasReply(status, contentType, cacheControl, headers, replacement);
    }
}
