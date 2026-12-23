package com.yowyob.tiibntick.core.gofreelancer.adapter.out.maps;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.gofreelancer.application.service.MapsService;
import com.yowyob.tiibntick.core.gofreelancer.config.GofpMapsConfig;
import com.yowyob.tiibntick.core.gofreelancer.config.GofpMapsProperties;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okio.Buffer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-226 — the Yowyob Location &amp; Maps adapter and its service, against a fake MAAS: the caller's own token is the one
 * sent, MAAS errors keep their meaning, the shared quota is spared by the caches, and the style gets its tile
 * addresses pointed at the Core.
 */
@DisplayName("Yowyob Location & Maps — adapter and service (D-226)")
class MaasMapsAdapterTest {

    private MockWebServer maas;
    private MapsService service;

    @BeforeEach
    void start() throws IOException {
        maas = new MockWebServer();
        maas.start();
        GofpMapsProperties props = new GofpMapsProperties();
        props.setBaseUrl(maas.url("/maas-api/v1").toString().replaceAll("/$", ""));
        MaasMapsAdapter adapter = new MaasMapsAdapter(new GofpMapsConfig().maasWebClient(props), new ObjectMapper());
        service = new MapsService(adapter, props);
    }

    @AfterEach
    void stop() throws IOException {
        maas.shutdown();
    }

    /** Runs the pipeline as a signed-in user whose Kernel token is {@code token}. */
    private static <T> Mono<T> asUser(Mono<T> pipeline, String token) {
        Jwt jwt = Jwt.withTokenValue(token).header("alg", "none").subject("u").claim("tid", "tenant-a")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).build();
        return pipeline.contextWrite(ReactiveSecurityContextHolder.withAuthentication(new JwtAuthenticationToken(jwt, List.of())));
    }

    private static MockResponse json(String body) {
        return new MockResponse().setHeader("Content-Type", "application/json").setBody(body);
    }

    @Test
    @DisplayName("every MAAS call carries the Kernel client credentials next to the user's token")
    void sendsTheClientCredentials() throws Exception {
        GofpMapsProperties withClient = new GofpMapsProperties();
        withClient.setBaseUrl(maas.url("/maas-api/v1").toString().replaceAll("/$", ""));
        withClient.setClientId("client-x");
        withClient.setApiKey("key-y");
        MapsService withCreds = new MapsService(
                new MaasMapsAdapter(new GofpMapsConfig().maasWebClient(withClient), new ObjectMapper()), withClient);
        maas.enqueue(json("[]"));

        StepVerifier.create(asUser(withCreds.autocomplete("ab", null, null).collectList(), "user-token-9"))
                .assertNext(l -> assertThat(l).isEmpty()).verifyComplete();

        okhttp3.mockwebserver.RecordedRequest sent = maas.takeRequest();
        assertThat(sent.getHeader("X-Client-Id")).isEqualTo("client-x");
        assertThat(sent.getHeader("X-Api-Key")).isEqualTo("key-y");
        assertThat(sent.getHeader("Authorization")).isEqualTo("Bearer user-token-9");
    }

    @Test
    @DisplayName("search and nearby follow the MAAS contract, with the user's token, and are cached")
    void searchAndNearby() throws Exception {
        maas.enqueue(json("[{\"label\":\"Pharmacie du Centre\",\"ref\":\"osm:p1\",\"location\":{\"lat\":3.87,\"lon\":11.52},"
                + "\"category\":\"PHARMACY\",\"address\":\"Rue 1.2, Yaoundé\"}]"));
        maas.enqueue(json("[{\"id\":{\"value\":\"yow:9\"},\"name\":\"Marché Mokolo\",\"category\":\"MARKET\","
                + "\"location\":{\"lat\":3.87,\"lon\":11.50},\"verified\":true}]"));

        StepVerifier.create(asUser(service.search("pharmacie", 3.866, 11.516, "pharmacy", 2000.0).collectList(), "tok-s"))
                .assertNext(l -> {
                    assertThat(l).hasSize(1);
                    assertThat(l.get(0).label()).isEqualTo("Pharmacie du Centre");
                    assertThat(l.get(0).address()).isEqualTo("Rue 1.2, Yaoundé");
                }).verifyComplete();
        RecordedRequest s = maas.takeRequest();
        assertThat(s.getPath()).startsWith("/maas-api/v1/places/search?").contains("query=pharmacie")
                .contains("category=PHARMACY").contains("radiusMeters=2000.0").contains("lat=3.866");
        assertThat(s.getHeader("Authorization")).isEqualTo("Bearer tok-s");

        StepVerifier.create(asUser(service.nearby(3.866, 11.516, null).collectList(), "tok-n"))
                .assertNext(l -> {
                    assertThat(l).hasSize(1);
                    assertThat(l.get(0).label()).isEqualTo("Marché Mokolo");
                    assertThat(l.get(0).ref()).isEqualTo("yow:9");
                    assertThat(l.get(0).category()).isEqualTo("MARKET");
                }).verifyComplete();
        RecordedRequest n = maas.takeRequest();
        assertThat(n.getPath()).startsWith("/maas-api/v1/places/nearby?").contains("radiusMeters=1000.0");

        // second identical calls: answered by the cache, MAAS is not called again
        StepVerifier.create(asUser(service.nearby(3.866, 11.516, null).collectList(), "tok-n")).expectNextCount(1).verifyComplete();
        assertThat(maas.getRequestCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("search and nearby refuse a short query, an unknown category and an oversized radius without calling MAAS")
    void searchAndNearbyValidation() {
        StepVerifier.create(asUser(service.search("a", null, null, null, null).collectList(), "t")).expectError().verify();
        StepVerifier.create(asUser(service.search("pharmacie", null, null, "CASTLE", null).collectList(), "t")).expectError().verify();
        StepVerifier.create(asUser(service.nearby(3.8, 11.5, 90_000.0).collectList(), "t")).expectError().verify();
        StepVerifier.create(asUser(service.nearby(95.0, 11.5, null).collectList(), "t")).expectError().verify();
        assertThat(maas.getRequestCount()).isZero();
    }

    @Test
    @DisplayName("autocomplete sends the user's own token, maps the answer, and the second identical call is cached")
    void autocompleteUsesTheUsersTokenAndIsCached() throws Exception {
        maas.enqueue(json("[{\"label\":\"Marché\",\"ref\":\"osm:a1\",\"location\":{\"lat\":3.87,\"lon\":11.54},"
                + "\"category\":\"MARKET\",\"address\":null}]"));

        StepVerifier.create(asUser(service.autocomplete("marche", 3.866, 11.516).collectList(), "user-token-1"))
                .assertNext(l -> {
                    assertThat(l).hasSize(1);
                    assertThat(l.get(0).label()).isEqualTo("Marché");
                    assertThat(l.get(0).ref()).isEqualTo("osm:a1");
                    assertThat(l.get(0).lat()).isEqualTo(3.87);
                    assertThat(l.get(0).address()).isNull();
                }).verifyComplete();

        RecordedRequest req = maas.takeRequest();
        assertThat(req.getHeader("Authorization")).isEqualTo("Bearer user-token-1");
        assertThat(req.getPath()).startsWith("/maas-api/v1/places/autocomplete?prefix=marche&lat=3.866&lon=11.516");

        // same text, same area: no second call to MAAS (the quota is shared by every user)
        StepVerifier.create(asUser(service.autocomplete("Marche", 3.866, 11.516).collectList(), "user-token-2"))
                .expectNextCount(1).verifyComplete();
        assertThat(maas.getRequestCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("without a user token nothing is sent to MAAS and the answer is 401")
    void noTokenNoCall() {
        StepVerifier.create(service.autocomplete("marche", null, null).collectList())
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED)).verify();
        assertThat(maas.getRequestCount()).isZero();
    }

    @Test
    @DisplayName("a route keeps distance, duration and the GeoJSON line; the frontends' mode names are understood")
    void routeMapsTheProposal() throws Exception {
        maas.enqueue(json("{\"routes\":[{\"distanceMeters\":2810.295,\"duration\":\"PT3M0.571S\","
                + "\"encodedGeometry\":\"{\\\"type\\\":\\\"LineString\\\",\\\"coordinates\\\":[[11.5169,3.8668],[11.51,3.889]]}\"}]}"));

        StepVerifier.create(asUser(service.route(List.of(new LatLon(3.8667, 11.5167), new LatLon(3.889, 11.51)), "bike"), "t"))
                .assertNext(r -> {
                    assertThat(r.distanceKm()).isEqualTo(2.810295);
                    assertThat(r.durationSeconds()).isEqualTo(181);
                    assertThat(r.geometry().get("type").asText()).isEqualTo("LineString");
                    assertThat(r.geometry().get("coordinates")).hasSize(2);
                }).verifyComplete();

        RecordedRequest req = maas.takeRequest();
        assertThat(req.getPath()).isEqualTo("/maas-api/v1/routing/route");
        String body = req.getBody().readUtf8();
        assertThat(body).contains("\"mode\":\"BICYCLE\"").contains("\"lat\":3.8667");
    }

    @Test
    @DisplayName("bad input is refused before MAAS is called")
    void validation() {
        StepVerifier.create(service.route(List.of(new LatLon(3.8, 11.5)), "CAR")).expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.route(List.of(new LatLon(3.8, 11.5), new LatLon(3.9, 11.6)), "SPACESHIP"))
                .expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.autocomplete("a", null, null)).expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.tile("traffic-live", 3, 1, 1)).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND)).verify();
        StepVerifier.create(service.tile("basemap", 3, 8, 0)).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST)).verify();
        assertThat(maas.getRequestCount()).isZero();
    }

    @Test
    @DisplayName("MAAS refusals keep their meaning: 403 permission, 429 quota, 5xx = bad gateway; the token never leaks")
    void errorsKeepTheirMeaning() {
        maas.enqueue(new MockResponse().setResponseCode(403).setHeader("Content-Type", "application/json")
                .setBody("{\"success\":false,\"errorCode\":\"FORBIDDEN_PERMISSION\",\"correlationId\":\"c-1\"}"));
        StepVerifier.create(asUser(service.geocode("Bastos").collectList(), "secret-token"))
                .expectErrorSatisfies(e -> {
                    ResponseStatusException r = (ResponseStatusException) e;
                    assertThat(r.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(r.getReason()).contains("FORBIDDEN_PERMISSION").contains("c-1").doesNotContain("secret-token");
                }).verify();

        maas.enqueue(new MockResponse().setResponseCode(429).setBody("{\"errorCode\":\"RATE_LIMITED\"}"));
        StepVerifier.create(asUser(service.geocode("Mvan").collectList(), "t"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.TOO_MANY_REQUESTS)).verify();

        maas.enqueue(new MockResponse().setResponseCode(500).setBody("boom"));
        StepVerifier.create(asUser(service.geocode("Odza").collectList(), "t"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_GATEWAY)).verify();
    }

    @Test
    @DisplayName("an unreachable MAAS is a 503, not a hang")
    void unreachable() throws IOException {
        maas.shutdown();
        StepVerifier.create(asUser(service.geocode("Bastos").collectList(), "t"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)).verify();
    }

    @Test
    @DisplayName("nothing near a point: reverse geocoding is empty")
    void reverseNothingNear() {
        maas.enqueue(json("null"));
        StepVerifier.create(asUser(service.reverse(3.0, 11.0), "t")).verifyComplete();
        maas.enqueue(new MockResponse().setResponseCode(404).setBody("{\"errorCode\":\"NOT_FOUND\"}"));
        StepVerifier.create(asUser(service.reverse(3.1, 11.1), "t")).verifyComplete();
    }

    @Test
    @DisplayName("the style is rewritten so tiles come through the Core, and cached")
    void styleIsRewritten() {
        String styleJson = "{\\\"sources\\\":{\\\"o\\\":{\\\"tiles\\\":[\\\"/maas-api/v1/tiles/tilesets/basemap/{z}/{x}/{y}\\\","
                + "\\\"https://map.yowyob.com/maas-api/v1/tiles/tilesets/basemap/{z}/{x}/{y}\\\"]}}}";
        maas.enqueue(json("{\"name\":\"basemap\",\"themeType\":\"LIGHT\",\"styleJson\":\"" + styleJson + "\"}"));

        StepVerifier.create(asUser(service.style("basemap"), "t")).assertNext(s -> {
            assertThat(s).doesNotContain("maas-api").doesNotContain("yowyob.com");
            assertThat(s).contains("/api/v1/gofp/maps/tiles/basemap/{z}/{x}/{y}");
        }).verifyComplete();
        StepVerifier.create(asUser(service.style("basemap"), "t")).expectNextCount(1).verifyComplete();
        assertThat(maas.getRequestCount()).isEqualTo(1);
        StepVerifier.create(service.style("traffic-live-overlay")).expectError(ResponseStatusException.class).verify();
    }

    @Test
    @DisplayName("a tile is asked with Accept */* (MAAS answers 406 to a narrower type); no tile there is an empty tile, a bare 404 an error")
    void tileAcceptAndNoTile() throws Exception {
        maas.enqueue(new MockResponse().setHeader("Content-Type", "application/x-protobuf").setBody("abc"));
        StepVerifier.create(asUser(service.tile("basemap", 5, 1, 1), "t")).assertNext(t -> {
            assertThat(t.bytes()).isEqualTo("abc".getBytes());
            assertThat(t.contentType()).isEqualTo("application/x-protobuf");
        }).verifyComplete();
        assertThat(maas.takeRequest().getHeader("Accept")).isEqualTo("*/*");

        maas.enqueue(new MockResponse().setResponseCode(404).setHeader("Content-Type", "application/json")
                .setBody("{\"errorCode\":\"TILE_NOT_FOUND\"}"));
        StepVerifier.create(asUser(service.tile("basemap", 5, 2, 2), "t"))
                .assertNext(t -> assertThat(t.bytes()).isEmpty()).verifyComplete();

        maas.enqueue(new MockResponse().setResponseCode(404).setBody("page not found"));
        StepVerifier.create(asUser(service.tile("basemap", 5, 3, 3), "t")).expectError(ResponseStatusException.class).verify();
    }

    @Test
    @DisplayName("a tile is fetched once from MAAS then served from the Core's cache; bytes and type are kept")
    void tileIsCached() throws Exception {
        byte[] tile = new byte[300_000]; // larger than the default 256 KB codec limit
        for (int i = 0; i < tile.length; i++) tile[i] = (byte) i;
        maas.enqueue(new MockResponse().setHeader("Content-Type", "application/vnd.mapbox-vector-tile")
                .setBody(new Buffer().write(tile)));

        StepVerifier.create(asUser(service.tile("basemap", 12, 2179, 2003), "t")).assertNext(t -> {
            assertThat(t.bytes()).isEqualTo(tile);
            assertThat(t.contentType()).isEqualTo("application/vnd.mapbox-vector-tile");
        }).verifyComplete();
        StepVerifier.create(asUser(service.tile("basemap", 12, 2179, 2003), "another")).expectNextCount(1).verifyComplete();

        assertThat(maas.getRequestCount()).isEqualTo(1);
        assertThat(maas.takeRequest().getPath()).isEqualTo("/maas-api/v1/tiles/tilesets/basemap/12/2179/2003");
    }
}
