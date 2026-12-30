package com.yowyob.tiibntick.core.linkback.adapter.out.maas;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.IMaasGatewayPort;
import com.yowyob.tiibntick.core.linkback.domain.exception.RoadRouteUnavailableException;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasCall;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasReply;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Roads between nodes, drawn by MAAS")
class MaasRoadRouteTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("the road is read from the corridor points, with an ISO duration")
    void corridorPoints() {
        var parsed = MaasRouteParser.parse(MAPPER, bytes("""
                {"id":{"value":"r1"},"routes":[{"distanceMeters":4200.5,"duration":"PT7M30.5S",
                 "corridorPoints":[{"latitude":3.80,"longitude":11.50},{"latitude":3.81,"longitude":11.51},{"latitude":3.82,"longitude":11.52}]}]}
                """));
        assertThat(parsed.distanceMeters()).isEqualTo(4200.5);
        assertThat(parsed.durationSeconds()).isEqualTo(451);
        assertThat(parsed.path()).hasSize(3);
        assertThat(parsed.path().get(1)).isEqualTo(GeoPoint.of(3.81, 11.51));
    }

    @Test
    @DisplayName("without corridor points, the GeoJSON line kept as a string is used, longitude first")
    void encodedGeometry() {
        var parsed = MaasRouteParser.parse(MAPPER, bytes("""
                {"routes":[{"distanceMeters":1000,"duration":600,
                 "encodedGeometry":"{\\"type\\":\\"LineString\\",\\"coordinates\\":[[11.5,3.8],[11.6,3.9]]}"}]}
                """));
        assertThat(parsed.durationSeconds()).isEqualTo(600);
        assertThat(parsed.path()).containsExactly(GeoPoint.of(3.8, 11.5), GeoPoint.of(3.9, 11.6));
    }

    @Test
    @DisplayName("nothing usable (no route, no duration, one point, garbage) fails instead of being guessed")
    void unusableAnswersFail() {
        for (String json : new String[] {
                "{}", "{\"routes\":[]}", "not json",
                "{\"routes\":[{\"distanceMeters\":10,\"corridorPoints\":[{\"latitude\":1,\"longitude\":2},{\"latitude\":1,\"longitude\":3}]}]}",
                "{\"routes\":[{\"distanceMeters\":10,\"duration\":\"soon\",\"corridorPoints\":[{\"latitude\":1,\"longitude\":2},{\"latitude\":1,\"longitude\":3}]}]}",
                "{\"routes\":[{\"distanceMeters\":10,\"duration\":5,\"corridorPoints\":[{\"latitude\":1,\"longitude\":2}]}]}"}) {
            assertThatThrownBy(() -> MaasRouteParser.parse(MAPPER, bytes(json))).as(json)
                    .isInstanceOf(RoadRouteUnavailableException.class);
        }
    }

    private static MaasReply reply(int status, String body) {
        return new MaasReply(status, "application/json", null, Map.of(), Flux.just(bytes(body), bytes("")));
    }

    @Test
    @DisplayName("the adapter asks MAAS POST /routing/route with the two waypoints and the mode")
    void adapterSendsTheRightRequest() {
        AtomicReference<MaasCall> seen = new AtomicReference<>();
        IMaasGatewayPort gateway = call -> {
            seen.set(call);
            return Mono.just(reply(200, "{\"routes\":[{\"distanceMeters\":10,\"duration\":5,\"corridorPoints\":[{\"latitude\":1,\"longitude\":2},{\"latitude\":1,\"longitude\":3}]}]}"));
        };
        var adapter = new MaasRoadRouteAdapter(gateway, MAPPER);
        StepVerifier.create(adapter.route(GeoPoint.of(3.8, 11.5), GeoPoint.of(3.9, 11.6), "MOTORCYCLE"))
                .assertNext(road -> {
                    assertThat(road.mode()).isEqualTo("MOTORCYCLE");
                    assertThat(road.durationSeconds()).isEqualTo(5);
                }).verifyComplete();
        assertThat(seen.get().method()).isEqualTo("POST");
        assertThat(seen.get().segments()).containsExactly("routing", "route");
        String body = new String(seen.get().body(), StandardCharsets.UTF_8);
        assertThat(body).contains("\"lat\":3.8").contains("\"lon\":11.5").contains("\"lat\":3.9").contains("\"mode\":\"MOTORCYCLE\"");
    }

    @Test
    @DisplayName("an error from MAAS, or an unknown mode, never produces a road")
    void failuresAreFailures() {
        var adapter = new MaasRoadRouteAdapter(call -> Mono.just(reply(422, "{}")), MAPPER);
        StepVerifier.create(adapter.route(GeoPoint.of(3.8, 11.5), GeoPoint.of(3.9, 11.6), "CAR"))
                .expectError(RoadRouteUnavailableException.class).verify();
        StepVerifier.create(adapter.route(GeoPoint.of(3.8, 11.5), GeoPoint.of(3.9, 11.6), "TRAIN"))
                .expectError(IllegalArgumentException.class).verify();
    }
}
