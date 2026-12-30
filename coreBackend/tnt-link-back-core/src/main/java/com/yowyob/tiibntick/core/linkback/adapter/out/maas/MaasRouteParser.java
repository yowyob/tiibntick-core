package com.yowyob.tiibntick.core.linkback.adapter.out.maas;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.exception.RoadRouteUnavailableException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads a MAAS route proposal ({@code POST /routing/route}): the first route's distance, its ISO-8601 duration
 * and the path, from the corridor points or from the GeoJSON line kept as a string. Fails instead of filling in
 * anything it cannot read.
 */
final class MaasRouteParser {

    record Parsed(double distanceMeters, long durationSeconds, List<GeoPoint> path) { }

    private MaasRouteParser() {
    }

    static Parsed parse(ObjectMapper mapper, byte[] json) {
        JsonNode root;
        try {
            root = mapper.readTree(json);
        } catch (Exception e) {
            throw new RoadRouteUnavailableException("The routing service answered something unreadable", e);
        }
        JsonNode route = root.path("routes").path(0);
        if (route.isMissingNode() || route.isNull()) {
            throw new RoadRouteUnavailableException("The routing service found no road between these points");
        }
        double distance = route.path("distanceMeters").asDouble(-1);
        long seconds = durationSeconds(route.path("duration"));
        List<GeoPoint> path = path(mapper, route);
        if (distance < 0 || seconds < 0 || path.size() < 2) {
            throw new RoadRouteUnavailableException("The routing service answered without a usable road");
        }
        return new Parsed(distance, seconds, path);
    }

    private static long durationSeconds(JsonNode node) {
        if (node.isNumber()) {
            return Math.round(node.asDouble());
        }
        if (node.isTextual()) {
            try {
                return Math.round(Duration.parse(node.asText()).toMillis() / 1000.0);
            } catch (Exception ignored) {
                return -1;
            }
        }
        return -1;
    }

    private static List<GeoPoint> path(ObjectMapper mapper, JsonNode route) {
        List<GeoPoint> out = new ArrayList<>();
        JsonNode corridor = route.path("corridorPoints");
        if (corridor.isArray() && !corridor.isEmpty()) {
            corridor.forEach(p -> out.add(GeoPoint.of(p.path("latitude").asDouble(), p.path("longitude").asDouble())));
            return out;
        }
        String geometry = route.path("encodedGeometry").asText(null);
        if (geometry == null || geometry.isBlank()) {
            return out;
        }
        try {
            // A GeoJSON LineString kept as a string: [longitude, latitude] pairs.
            mapper.readTree(geometry).path("coordinates")
                    .forEach(c -> out.add(GeoPoint.of(c.path(1).asDouble(), c.path(0).asDouble())));
        } catch (Exception ignored) {
            out.clear();
        }
        return out;
    }
}
