package com.yowyob.tiibntick.core.gofreelancer.application.service;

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
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

/** D-237: an address typed without a map pick is located when the shipment is published, never invented. */
@DisplayName("AddressLocator — coordinates from the map service at publication, never made up")
class AddressLocatorTest {

    private final AtomicInteger calls = new AtomicInteger();

    private AddressLocator locator(Function<String, Flux<GeocodeMatch>> geocoder) {
        IMapsPort port = new IMapsPort() {
            public Flux<PlaceSuggestion> autocomplete(String p, Double a, Double o) { return Flux.empty(); }
            public Flux<PlaceSuggestion> search(String q, Double a, Double o, String c, Double r) { return Flux.empty(); }
            public Flux<PlaceSuggestion> nearby(double a, double o, double r) { return Flux.empty(); }
            public Flux<GeocodeMatch> geocode(String q) { calls.incrementAndGet(); return geocoder.apply(q); }
            public Mono<ReverseGeocode> reverse(double a, double o) { return Mono.empty(); }
            public Mono<RouteEstimate> route(List<LatLon> w, String m) { return Mono.empty(); }
            public Mono<String> style(String n) { return Mono.empty(); }
            public Mono<MapTile> tile(String t, int z, int x, int y) { return Mono.empty(); }
        };
        return new AddressLocator(new MapsService(port, new GofpMapsProperties()));
    }

    private static Address typed() {
        return Address.builder().street("Rue Joseph Mballa Eloumden").quarter("Bastos").city("Yaoundé").country("CM").build();
    }

    @Test
    @DisplayName("an address with coordinates is left alone and MAAS is not asked")
    void alreadyLocated() {
        Address a = typed().withCoordinates(GeoCoordinates.of(3.9, 11.5));
        Address out = locator(q -> Flux.empty()).located(a).block();
        assertThat(out).isSameAs(a);
        assertThat(calls.get()).isZero();
    }

    @Test
    @DisplayName("an address without coordinates gets those of the best match, the rest of it unchanged")
    void locatedFromTheBestMatch() {
        Address out = locator(q -> Flux.just(new GeocodeMatch("far", 4.05, 9.7, 0.4), new GeocodeMatch("Bastos", 3.89, 11.51, 0.8)))
                .located(typed()).block();
        assertThat(out.getCoordinates()).isPresent();
        assertThat(out.getCoordinates().get().getLatitude()).isEqualTo(3.89);
        assertThat(out.getCoordinates().get().getLongitude()).isEqualTo(11.51);
        assertThat(out.getStreet()).contains("Rue Joseph Mballa Eloumden");
        assertThat(out.getQuarter()).contains("Bastos");
        assertThat(out.getCity()).isEqualTo("Yaoundé");
    }

    @Test
    @DisplayName("nothing found, a guess below the confidence floor, a null island or an error: no coordinates are made up")
    void neverInvented() {
        Address a = typed();
        assertThat(locator(q -> Flux.empty()).located(a).block().getCoordinates()).isEmpty();
        assertThat(locator(q -> Flux.just(new GeocodeMatch("x", 3.0, 11.0, 0.1))).located(a).block().getCoordinates()).isEmpty();
        assertThat(locator(q -> Flux.just(new GeocodeMatch("x", 0.0, 0.0, 0.9))).located(a).block().getCoordinates()).isEmpty();
        assertThat(locator(q -> Flux.just(new GeocodeMatch("x", Double.NaN, 11.0, 0.9))).located(a).block().getCoordinates()).isEmpty();
        assertThat(locator(q -> Flux.error(new IllegalStateException("MAAS down"))).located(a).block()).isSameAs(a);
    }
}
