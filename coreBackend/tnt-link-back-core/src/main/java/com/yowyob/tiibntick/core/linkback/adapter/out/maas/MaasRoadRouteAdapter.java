package com.yowyob.tiibntick.core.linkback.adapter.out.maas;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.IMaasGatewayPort;
import com.yowyob.tiibntick.core.linkback.application.port.out.IRoadRoutePort;
import com.yowyob.tiibntick.core.linkback.domain.exception.RoadRouteUnavailableException;
import com.yowyob.tiibntick.core.linkback.domain.model.RoadLink;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasCall;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Draws the road between two points with MAAS {@code POST /routing/route}, with the caller's own token. */
@Component
@RequiredArgsConstructor
public class MaasRoadRouteAdapter implements IRoadRoutePort {

    static final Set<String> MODES = Set.of("PEDESTRIAN", "BICYCLE", "MOTORCYCLE", "CAR");

    private final IMaasGatewayPort gateway;
    private final ObjectMapper mapper;

    @Override
    public Mono<RoadLink> route(GeoPoint from, GeoPoint to, String mode) {
        if (!MODES.contains(mode)) {
            return Mono.error(new IllegalArgumentException("Unknown travel mode: " + mode));
        }
        String body = "{\"waypoints\":[{\"lat\":" + from.latitude() + ",\"lon\":" + from.longitude()
                + "},{\"lat\":" + to.latitude() + ",\"lon\":" + to.longitude() + "}],\"mode\":\"" + mode + "\"}";
        MaasCall call = new MaasCall("POST", List.of("routing", "route"), Map.of(), body.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                "application/json", Map.of());
        return gateway.exchange(call).flatMap(reply -> {
            if (reply.status() != 200) {
                return Mono.error(new RoadRouteUnavailableException(
                        "The routing service answered " + reply.status() + " for this road"));
            }
            return reply.body().reduce(new ByteArrayOutputStream(), (out, chunk) -> {
                        out.writeBytes(chunk);
                        return out;
                    })
                    .map(ByteArrayOutputStream::toByteArray)
                    .map(bytes -> MaasRouteParser.parse(mapper, bytes))
                    .map(parsed -> new RoadLink(null, null, mode, parsed.distanceMeters(), parsed.durationSeconds(),
                            parsed.path()));
        });
    }
}
