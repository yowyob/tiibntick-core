package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IMapsPort;
import com.yowyob.tiibntick.core.gofreelancer.config.GofpMapsProperties;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.GeocodeMatch;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.MapTile;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.PlaceSuggestion;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.ReverseGeocode;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.RouteEstimate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-237: the typed route caches what is the same for everybody, but never shares a PRIVATE place of one tenant with
 * another: suggestions and geocodes are kept per tenant, and a token without tenant is not served from the cache.
 */
@DisplayName("MapsService — suggestions are cached per tenant, never shared between tenants")
class MapsServiceCacheTest {

    private final AtomicInteger calls = new AtomicInteger();
    private MapsService service;

    @BeforeEach
    void setUp() {
        IMapsPort port = new IMapsPort() {
            public Flux<PlaceSuggestion> autocomplete(String p, Double lat, Double lon) { return one(); }
            public Flux<PlaceSuggestion> search(String q, Double lat, Double lon, String c, Double r) { return one(); }
            public Flux<PlaceSuggestion> nearby(double lat, double lon, double r) { return one(); }
            public Flux<GeocodeMatch> geocode(String q) { return Flux.empty(); }
            public Mono<ReverseGeocode> reverse(double lat, double lon) { return Mono.empty(); }
            public Mono<RouteEstimate> route(List<LatLon> w, String m) { return Mono.empty(); }
            public Mono<String> style(String n) { return Mono.empty(); }
            public Mono<MapTile> tile(String t, int z, int x, int y) { return Mono.empty(); }

            private Flux<PlaceSuggestion> one() {
                int n = calls.incrementAndGet();
                return Flux.just(new PlaceSuggestion("place-" + n, "ref" + n, 3.86, 11.5, "OTHER", null));
            }
        };
        service = new MapsService(port, new GofpMapsProperties());
    }

    private static <T> Mono<T> as(Mono<T> pipeline, String tenant) {
        Jwt.Builder b = Jwt.withTokenValue("t").header("alg", "none").subject("u")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600));
        if (tenant != null) b.claim("tid", tenant);
        return pipeline.contextWrite(ReactiveSecurityContextHolder.withAuthentication(new JwtAuthenticationToken(b.build(), List.of())));
    }

    private String nearbyLabel(String tenant) {
        return as(service.nearby(3.86, 11.51, null).next().map(PlaceSuggestion::label), tenant).block();
    }

    @Test
    @DisplayName("the same tenant is served from the cache")
    void sameTenantHits() {
        assertThat(nearbyLabel("a")).isEqualTo("place-1");
        assertThat(nearbyLabel("a")).isEqualTo("place-1");
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("another tenant never gets what was found for the first one")
    void tenantsDoNotShare() {
        assertThat(nearbyLabel("a")).isEqualTo("place-1");
        assertThat(nearbyLabel("b")).isEqualTo("place-2");
        assertThat(nearbyLabel("a")).isEqualTo("place-1");
        assertThat(calls.get()).isEqualTo(2);
    }

    @Test
    @DisplayName("a token without tenant is answered by MAAS every time, and nothing of it is kept for the others")
    void noTenantNoCache() {
        assertThat(nearbyLabel(null)).isEqualTo("place-1");
        assertThat(nearbyLabel(null)).isEqualTo("place-2");
        assertThat(nearbyLabel("a")).isEqualTo("place-3");
        assertThat(calls.get()).isEqualTo(3);
    }
}
