package com.yowyob.tiibntick.core.linkback.domain.model.maas;

import java.util.Arrays;
import java.util.List;

/**
 * One operation of the Yowyob Location &amp; Maps API as the Core serves it (catalogue {@code maas/maas-endpoints.json},
 * generated from the MAAS OpenAPI). {@code path} is relative to {@code /maas-api/v1} and may hold {@code {name}} segments.
 */
public record MaasEndpoint(String id, String method, String path, String tag, MaasScope scope, List<String> query,
                           boolean body, MaasCacheScope cacheScope, int cacheTtlSeconds) {

    public MaasEndpoint {
        query = query == null ? List.of() : List.copyOf(query);
        cacheScope = cacheScope == null ? MaasCacheScope.NONE : cacheScope;
    }

    /** Can the answer to this operation be kept for later callers? Only a GET, and only when the catalogue says so. */
    public boolean cacheable() {
        return "GET".equalsIgnoreCase(method) && cacheScope != MaasCacheScope.NONE && cacheTtlSeconds > 0;
    }

    /** Segments of the template, without the leading slash. */
    public List<String> template() {
        return Arrays.asList(path.substring(1).split("/"));
    }

    /** Number of fixed segments: the more a template has, the more specific it is. */
    public int literals() {
        return (int) template().stream().filter(s -> !s.startsWith("{")).count();
    }

    /** Does {@code segments} (already decoded) fit this template? */
    public boolean matches(List<String> segments) {
        List<String> t = template();
        if (t.size() != segments.size()) return false;
        for (int i = 0; i < t.size(); i++) {
            String s = t.get(i);
            if (!s.startsWith("{") && !s.equals(segments.get(i))) return false;
            if (s.startsWith("{") && segments.get(i).isBlank()) return false;
        }
        return true;
    }
}
