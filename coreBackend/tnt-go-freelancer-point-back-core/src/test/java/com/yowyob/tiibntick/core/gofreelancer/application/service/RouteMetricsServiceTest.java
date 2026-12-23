package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.vo.Address;
import com.yowyob.tiibntick.common.vo.GeoCoordinates;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IMapsPort;
import com.yowyob.tiibntick.core.gofreelancer.config.GofpMapsProperties;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.GeocodeMatch;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.MapTile;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.PlaceSuggestion;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.ReverseGeocode;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.RouteEstimate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

/** D-226 — the Core, not the browser, decides the distance a price is computed on. */
@DisplayName("Distance and duration decided by the Core")
class RouteMetricsServiceTest {

    // Yaoundé: Bastos to Mvan, about 7 km in a straight line
    private static final Address BASTOS = at(3.8940, 11.5109);
    private static final Address MVAN = at(3.8226, 11.5163);

    private static Address at(double lat, double lon) {
        return Address.builder().street("x").city("Yaoundé").country("CM").coordinates(GeoCoordinates.of(lat, lon)).build();
    }

    /** A MAAS stand-in whose answer to a route request is given by {@code route}. */
    private static RouteMetricsService with(Function<List<LatLon>, Mono<RouteEstimate>> route, List<String> modes) {
        IMapsPort port = new IMapsPort() {
            public Flux<PlaceSuggestion> autocomplete(String p, Double a, Double b) { return Flux.empty(); }
            public Flux<PlaceSuggestion> search(String q, Double a, Double b, String c, Double r) { return Flux.empty(); }
            public Flux<PlaceSuggestion> nearby(double a, double b, double r) { return Flux.empty(); }
            public Flux<GeocodeMatch> geocode(String q) { return Flux.empty(); }
            public Mono<ReverseGeocode> reverse(double a, double b) { return Mono.empty(); }
            public Mono<RouteEstimate> route(List<LatLon> w, String mode) { modes.add(mode); return route.apply(w); }
            public Mono<String> style(String n) { return Mono.empty(); }
            public Mono<MapTile> tile(String t, int z, int x, int y) { return Mono.empty(); }
        };
        return new RouteMetricsService(new MapsService(port, new GofpMapsProperties()));
    }

    private static Function<List<LatLon>, Mono<RouteEstimate>> answers(double meters, long seconds) {
        return w -> Mono.just(new RouteEstimate(meters, seconds, new ObjectMapper().createObjectNode()));
    }

    @Test
    @DisplayName("what MAAS computes replaces what the browser sent, even a 0 km")
    void maasWins() {
        List<String> modes = new ArrayList<>();
        RouteMetricsService svc = with(answers(9_420.0, 1_080), modes);
        StepVerifier.create(svc.resolve(BASTOS, MVAN, 0.0, 1, "bike")).assertNext(m -> {
            assertThat(m.source()).isEqualTo("MAAS");
            assertThat(m.distanceKm()).isEqualTo(9.42);
            assertThat(m.durationMinutes()).isEqualTo(18);
        }).verifyComplete();
        assertThat(modes).containsExactly("BICYCLE");
    }

    @Test
    @DisplayName("a route shorter than the straight line is not believed")
    void neverShorterThanTheStraightLine() {
        RouteMetricsService svc = with(answers(100.0, 60), new ArrayList<>());
        StepVerifier.create(svc.resolve(BASTOS, MVAN, null, null, null)).assertNext(m ->
                assertThat(m.distanceKm()).isGreaterThan(7.0)).verifyComplete();
    }

    @Test
    @DisplayName("MAAS down (503), refusing (403) or silent: the browser's figure is kept but floored at the straight line")
    void fallbackIsFloored() {
        for (Mono<RouteEstimate> failure : List.of(
                Mono.<RouteEstimate>error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE)),
                Mono.<RouteEstimate>error(new ResponseStatusException(HttpStatus.FORBIDDEN)),
                Mono.<RouteEstimate>empty())) {
            RouteMetricsService svc = with(w -> failure, new ArrayList<>());
            StepVerifier.create(svc.resolve(BASTOS, MVAN, 0.0, 15, "car")).assertNext(m -> {
                assertThat(m.source()).isEqualTo("CLIENT");
                assertThat(m.distanceKm()).isBetween(7.5, 8.5); // 0 km sent, the straight line is used
                assertThat(m.durationMinutes()).isEqualTo(15);
            }).verifyComplete();
            StepVerifier.create(svc.resolve(BASTOS, MVAN, 12.0, 15, "car")).assertNext(m ->
                    assertThat(m.distanceKm()).isEqualTo(12.0)).verifyComplete();
        }
    }

    @Test
    @DisplayName("without coordinates there is nothing to compute: sensible figures stay, absurd ones go")
    void withoutCoordinates() {
        RouteMetricsService svc = with(answers(1.0, 1), new ArrayList<>());
        Address noPosition = Address.builder().street("x").city("Yaoundé").country("CM").build();
        StepVerifier.create(svc.resolve(noPosition, MVAN, 8.0, 20, "car")).assertNext(m -> {
            assertThat(m.distanceKm()).isEqualTo(8.0);
            assertThat(m.durationMinutes()).isEqualTo(20);
        }).verifyComplete();
        StepVerifier.create(svc.resolve(noPosition, MVAN, -3.0, -5, "car")).assertNext(m -> {
            assertThat(m.distanceKm()).isNull();
            assertThat(m.durationMinutes()).isNull();
            assertThat(m.source()).isEqualTo("NONE");
        }).verifyComplete();
        StepVerifier.create(svc.resolve(noPosition, MVAN, 1e9, Integer.MAX_VALUE, "car")).assertNext(m ->
                assertThat(m.distanceKm()).isNull()).verifyComplete();
    }

    @Test
    @DisplayName("the (0, 0) placeholder is not a position")
    void zeroZeroIsNoPosition() {
        RouteMetricsService svc = with(answers(1.0, 1), new ArrayList<>());
        StepVerifier.create(svc.resolve(at(0, 0), MVAN, 5.0, null, "car")).assertNext(m ->
                assertThat(m.source()).isEqualTo("CLIENT")).verifyComplete();
    }
}
