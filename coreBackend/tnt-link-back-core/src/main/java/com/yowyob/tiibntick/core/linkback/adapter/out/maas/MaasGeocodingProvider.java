package com.yowyob.tiibntick.core.linkback.adapter.out.maas;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.geo.application.port.out.IGeocodingProvider;
import com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException;
import com.yowyob.tiibntick.core.geo.domain.model.AddressResult;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.IMaasGatewayPort;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasCall;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasReply;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Geocoding of the geo module through Yowyob Location &amp; Maps (D-237), in place of the public OpenStreetMap
 * Nominatim: same data the map screens use, one quota, and no coordinates invented when the service is out of reach.
 *
 * <p>It is called with the Kernel token of the user being served (the relay of {@link MaasGatewayAdapter}); a call made
 * without a user (an event listener) is refused by the relay and surfaces as an error, which the geo module answers
 * from its own points of interest or not at all. Active unless {@code tnt.geo.provider=nominatim}.</p>
 */
@Component
@ConditionalOnProperty(name = "tnt.geo.provider", havingValue = "maas", matchIfMissing = true)
public class MaasGeocodingProvider implements IGeocodingProvider {

    private static final double DEFAULT_CONFIDENCE = 0.5;

    private final IMaasGatewayPort gateway;
    private final ObjectMapper mapper;

    public MaasGeocodingProvider(IMaasGatewayPort gateway, ObjectMapper mapper) {
        this.gateway = gateway;
        this.mapper = mapper;
    }

    @Override
    public Mono<AddressResult> geocode(String address, String cityCode) {
        String query = cityCode == null || cityCode.isBlank() ? address : address + ", " + cityCode;
        return json(List.of("geocode", "forward"), Map.of("query", List.of(query)))
                .flatMap(root -> {
                    JsonNode best = null;
                    for (JsonNode n : root) {
                        if (point(n.path("location")) == null) continue;
                        if (best == null || n.path("confidence").asDouble(0) > best.path("confidence").asDouble(0)) best = n;
                    }
                    if (best == null) return Mono.<AddressResult>error(new GeoNotFoundException("address", query));
                    String shown = best.path("matchedAddress").asText(address);
                    return Mono.just(AddressResult.of(address, point(best.path("location")), shown,
                            cityCode == null || cityCode.isBlank() ? "UNKNOWN" : cityCode,
                            Math.min(1.0, best.path("confidence").asDouble(DEFAULT_CONFIDENCE))));
                });
    }

    @Override
    public Mono<AddressResult> reverseGeocode(GeoPoint point) {
        return json(List.of("geocode", "reverse"),
                Map.of("lat", List.of(String.valueOf(point.latitude())), "lon", List.of(String.valueOf(point.longitude()))))
                .flatMap(root -> {
                    String shown = root.path("nearestAddress").asText(null);
                    if (shown == null || shown.isBlank()) return Mono.<AddressResult>error(new GeoNotFoundException("address", point.toWkt()));
                    return Mono.just(AddressResult.of(point.toWkt(), point, shown, "UNKNOWN", 0.9));
                });
    }

    @Override
    public Flux<AddressResult> searchNearby(GeoPoint center, double radiusKm) {
        double meters = Math.min(20_000, Math.max(1, radiusKm * 1000));
        return json(List.of("places", "nearby"), Map.of("lat", List.of(String.valueOf(center.latitude())),
                "lon", List.of(String.valueOf(center.longitude())), "radiusMeters", List.of(String.valueOf(Math.round(meters)))))
                .flatMapMany(root -> Flux.fromIterable(root))
                .filter(n -> point(n.path("location")) != null)
                .map(n -> AddressResult.of(n.path("name").asText(""), point(n.path("location")), n.path("name").asText(""),
                        "UNKNOWN", n.path("verified").asBoolean(false) ? 0.9 : 0.6));
    }

    private static GeoPoint point(JsonNode location) {
        if (location == null || !location.has("lat") || !location.has("lon")) return null;
        double lat = location.path("lat").asDouble(Double.NaN);
        double lon = location.path("lon").asDouble(Double.NaN);
        if (!Double.isFinite(lat) || !Double.isFinite(lon) || Math.abs(lat) > 90 || Math.abs(lon) > 180) return null;
        return GeoPoint.of(lat, lon);
    }

    /** The JSON of a 200 answer; anything else is an error, never an empty success. */
    private Mono<JsonNode> json(List<String> segments, Map<String, List<String>> query) {
        return gateway.exchange(new MaasCall("GET", segments, query, null, null, Map.of())).flatMap(this::read);
    }

    private Mono<JsonNode> read(MaasReply reply) {
        return reply.body().reduce(new ByteArrayOutputStream(), (out, chunk) -> {
            out.writeBytes(chunk);
            return out;
        }).flatMap(out -> {
            if (reply.status() / 100 != 2) {
                return Mono.<JsonNode>error(new IllegalStateException("MAAS answered " + reply.status()));
            }
            try {
                return Mono.just(mapper.readTree(out.toByteArray()));
            } catch (IOException e) {
                return Mono.<JsonNode>error(new IllegalStateException("Unreadable MAAS answer", e));
            }
        });
    }
}
