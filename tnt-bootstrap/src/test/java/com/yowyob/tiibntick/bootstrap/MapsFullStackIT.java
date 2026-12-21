package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okio.Buffer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * D-226 on the real application and PostgreSQL (l7), through the routes the frontends call: the Core answers the
 * maps routes with MAAS (here a fake server) using the token of the signed-in user, relays the style and the tiles,
 * and refuses anonymous callers without calling MAAS.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "PT60S")
@EnabledIfEnvironmentVariable(named = "TNT_IT_KAFKA_BOOTSTRAP", matches = ".+")
@DisplayName("D-226 — maps through the Core, with the user's token")
class MapsFullStackIT {

    private static final UUID TENANT = PlatformTenant.id();
    private static final Map<String, Jwt> TOKENS = new ConcurrentHashMap<>();
    private static final List<RecordedRequest> SEEN = new CopyOnWriteArrayList<>();
    private static MockWebServer maas;
    private static final byte[] TILE = new byte[120_000];

    static {
        for (int i = 0; i < TILE.length; i++) TILE[i] = (byte) (i * 7);
    }

    @BeforeAll
    static void startMaas() throws IOException {
        maas = new MockWebServer();
        maas.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest r) {
                SEEN.add(r);
                String path = r.getPath();
                if (path.startsWith("/maas-api/v1/places/autocomplete")) {
                    return json("[{\"label\":\"Pharmacie\",\"ref\":\"osm:n9\",\"location\":{\"lat\":3.86,\"lon\":11.51},\"category\":\"PHARMACY\"}]");
                }
                if (path.startsWith("/maas-api/v1/routing/route")) {
                    return json("{\"routes\":[{\"distanceMeters\":1500.0,\"duration\":\"PT4M\","
                            + "\"encodedGeometry\":\"{\\\"type\\\":\\\"LineString\\\",\\\"coordinates\\\":[[11.5,3.8],[11.6,3.9]]}\"}]}");
                }
                if (path.startsWith("/maas-api/v1/tiles/styles/by-name/basemap")) {
                    return json("{\"name\":\"basemap\",\"styleJson\":\"{\\\"sources\\\":{\\\"m\\\":{\\\"tiles\\\":"
                            + "[\\\"/maas-api/v1/tiles/tilesets/basemap/{z}/{x}/{y}\\\"]}}}\"}");
                }
                if (path.startsWith("/maas-api/v1/tiles/tilesets/basemap/")) {
                    return new MockResponse().setHeader("Content-Type", "application/vnd.mapbox-vector-tile")
                            .setBody(new Buffer().write(TILE));
                }
                return new MockResponse().setResponseCode(404).setBody("{\"errorCode\":\"NOT_FOUND\"}");
            }
        });
        maas.start();
    }

    @AfterAll
    static void stopMaas() throws IOException {
        maas.shutdown();
    }

    private static MockResponse json(String body) {
        return new MockResponse().setHeader("Content-Type", "application/json").setBody(body);
    }

    @DynamicPropertySource
    static void infrastructure(DynamicPropertyRegistry registry) {
        registry.add("KAFKA_BOOTSTRAP", () -> System.getenv("TNT_IT_KAFKA_BOOTSTRAP"));
        registry.add("DB_HOST", () -> env("TNT_IT_DB_HOST", "localhost"));
        registry.add("DB_PORT", () -> env("TNT_IT_DB_PORT", "5433"));
        registry.add("DB_NAME", () -> env("TNT_IT_DB_NAME", "tiibntick_core"));
        registry.add("DB_USER", () -> env("TNT_IT_DB_USER", "tiibntick"));
        registry.add("DB_PASSWORD", () -> env("TNT_IT_DB_PASSWORD", "tiibntick_pass"));
        registry.add("REDIS_HOST", () -> env("TNT_IT_REDIS_HOST", "localhost"));
        registry.add("REDIS_PORT", () -> env("TNT_IT_REDIS_PORT", "6379"));
        registry.add("TNT_PLATFORM_TENANT_ID", TENANT::toString);
        registry.add("DB_POOL_MAX_SIZE", () -> "30");
        registry.add("ELASTICSEARCH_ENABLED", () -> "false");
        registry.add("TNT_SENTIMENT_ENABLED", () -> "false");
        registry.add("JWT_AUTO_GENERATE_KEY_PAIR", () -> "true");
        registry.add("TNT_AUTH_ALLOW_ANONYMOUS", () -> "false");
        registry.add("TNT_ROLES_AOP_ENABLED", () -> "true");
        registry.add("TNT_ROLES_PROVISION_ON_STARTUP", () -> "false");
        registry.add("tnt.kernel.base-url", () -> "http://localhost:9");
        registry.add("tnt.kernel.api-key", () -> "it-none");
        registry.add("tnt.kernel.client-id", () -> "it-none");
        registry.add("tnt.maas.base-url", () -> maas.url("/maas-api/v1").toString().replaceAll("/$", ""));
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    @MockitoBean ReactiveJwtDecoder jwtDecoder;
    @Autowired WebTestClient web;

    @BeforeEach
    void decoder() {
        SEEN.clear();
        when(jwtDecoder.decode(anyString())).thenAnswer(i -> {
            Jwt jwt = TOKENS.get(i.<String>getArgument(0));
            return jwt == null ? Mono.error(new BadJwtException("unknown")) : Mono.just(jwt);
        });
    }

    private static String token() {
        String value = "it-" + UUID.randomUUID();
        TOKENS.put(value, Jwt.withTokenValue(value).header("alg", "none").subject(UUID.randomUUID().toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .claim("tid", TENANT.toString()).claim("permissions", List.of("announcement:create")).build());
        return value;
    }

    @Test
    @DisplayName("autocomplete and route reach MAAS with the signed-in user's own token")
    void theUsersTokenReachesMaas() {
        String mine = token();
        web.get().uri("/api/v1/gofp/maps/autocomplete?prefix=pharm&lat=3.86&lon=11.51")
                .headers(h -> h.setBearerAuth(mine)).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$[0].label").isEqualTo("Pharmacie").jsonPath("$[0].ref").isEqualTo("osm:n9");

        web.post().uri("/api/v1/gofp/maps/route").headers(h -> h.setBearerAuth(mine))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"waypoints\":[{\"lat\":3.8,\"lon\":11.5},{\"lat\":3.9,\"lon\":11.6}],\"mode\":\"driving\"}")
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.distanceMeters").isEqualTo(1500.0)
                .jsonPath("$.durationSeconds").isEqualTo(240)
                .jsonPath("$.geometry.type").isEqualTo("LineString");

        assertThat(SEEN).hasSize(2).allSatisfy(r ->
                assertThat(r.getHeader("Authorization")).isEqualTo("Bearer " + mine));
    }

    @Test
    @DisplayName("the style points tiles at the Core, a tile comes back whole with a browser cache hint, and is cached")
    void styleAndTiles() {
        String mine = token();
        String style = web.get().uri("/api/v1/gofp/maps/style").headers(h -> h.setBearerAuth(mine))
                .exchange().expectStatus().isOk().expectBody(String.class).returnResult().getResponseBody();
        assertThat(style).contains("/api/v1/gofp/maps/tiles/basemap/{z}/{x}/{y}").doesNotContain("maas-api");

        long before = SEEN.stream().filter(r -> r.getPath().contains("/tilesets/")).count();
        for (int i = 0; i < 2; i++) {
            byte[] body = web.get().uri("/api/v1/gofp/maps/tiles/basemap/12/2179/2003").headers(h -> h.setBearerAuth(mine))
                    .exchange().expectStatus().isOk()
                    .expectHeader().contentType("application/vnd.mapbox-vector-tile")
                    .expectHeader().value("Cache-Control", v -> assertThat(v).contains("max-age=3600").contains("private"))
                    .expectBody(byte[].class).returnResult().getResponseBody();
            assertThat(body).isEqualTo(TILE);
        }
        assertThat(SEEN.stream().filter(r -> r.getPath().contains("/tilesets/")).count() - before).isEqualTo(1);

        web.get().uri("/api/v1/gofp/maps/tiles/traffic-live/3/1/1").headers(h -> h.setBearerAuth(mine))
                .exchange().expectStatus().isNotFound();
    }

    @Test
    @DisplayName("an anonymous caller is refused and MAAS is never called")
    void anonymousIsRefused() {
        web.get().uri("/api/v1/gofp/maps/autocomplete?prefix=pharm").exchange().expectStatus().isUnauthorized();
        web.get().uri("/api/v1/gofp/maps/tiles/basemap/1/0/0").exchange().expectStatus().isUnauthorized();
        assertThat(SEEN).isEmpty();
    }

    @Test
    @DisplayName("relay points near a position: 200 with a list, 400 for an impossible position, 401 anonymous")
    void nearbyRelayPoints() {
        String mine = token();
        web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat=3.86&lon=11.51&radiusKm=15")
                .headers(h -> h.setBearerAuth(mine)).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$").isArray();
        web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat=123&lon=11.51")
                .headers(h -> h.setBearerAuth(mine)).exchange().expectStatus().isBadRequest();
        web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat=3.86&lon=11.51").exchange().expectStatus().isUnauthorized();
    }
}
