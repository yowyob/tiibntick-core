package com.yowyob.tiibntick.core.linkback.domain.model.maas;

import java.util.List;
import java.util.Map;

/**
 * A call to relay to MAAS: decoded path segments, checked query parameters, optional body, and the few request headers
 * that make a download resumable or revalidated ({@code Range}, {@code If-None-Match}, {@code If-Modified-Since}).
 */
public record MaasCall(String method, List<String> segments, Map<String, List<String>> query, byte[] body,
                       String contentType, Map<String, String> headers) {

    public MaasCall {
        headers = headers == null ? Map.of() : Map.copyOf(headers);
    }
}
