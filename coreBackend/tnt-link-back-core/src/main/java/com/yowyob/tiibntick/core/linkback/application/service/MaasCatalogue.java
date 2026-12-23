package com.yowyob.tiibntick.core.linkback.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasCacheScope;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasEndpoint;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasScope;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The operations of Yowyob Location &amp; Maps the Core serves (D-236), read once from {@code maas/maas-endpoints.json}.
 * To follow a new version of MAAS, regenerate that file with {@code scripts/maas/generate-catalogue.py}.
 */
@Component
public class MaasCatalogue {

    static final String RESOURCE = "/maas/maas-endpoints.json";

    private final List<MaasEndpoint> operations;

    public MaasCatalogue() {
        this.operations = load();
    }

    public List<MaasEndpoint> all() {
        return operations;
    }

    public List<MaasEndpoint> of(MaasScope scope) {
        return operations.stream().filter(o -> o.scope() == scope).toList();
    }

    /** The most specific operation with this method and these decoded segments ({@code /places/search} beats {@code /places/{ref}}). */
    public Optional<MaasEndpoint> resolve(String method, List<String> segments) {
        return operations.stream()
                .filter(o -> o.method().equalsIgnoreCase(method) && o.matches(segments))
                .max(Comparator.comparingInt(MaasEndpoint::literals));
    }

    private static List<MaasEndpoint> load() {
        try (InputStream in = MaasCatalogue.class.getResourceAsStream(RESOURCE)) {
            if (in == null) throw new IllegalStateException("Catalogue MAAS introuvable : " + RESOURCE);
            JsonNode root = new ObjectMapper().readTree(in);
            List<MaasEndpoint> out = new ArrayList<>();
            for (JsonNode n : root.path("operations")) {
                List<String> query = new ArrayList<>();
                n.path("query").forEach(q -> query.add(q.asText()));
                out.add(new MaasEndpoint(n.path("id").asText(), n.path("method").asText(), n.path("path").asText(),
                        n.path("tag").asText(), MaasScope.valueOf(n.path("scope").asText()), query, n.path("body").asBoolean(),
                        MaasCacheScope.valueOf(n.path("cacheScope").asText("NONE")), n.path("cacheTtlSeconds").asInt(0)));
            }
            return List.copyOf(out);
        } catch (IOException e) {
            throw new IllegalStateException("Catalogue MAAS illisible", e);
        }
    }
}
