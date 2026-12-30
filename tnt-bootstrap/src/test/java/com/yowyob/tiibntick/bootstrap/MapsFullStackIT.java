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
    /** A first platform administrator (D-215): holds TNT_ADMIN, hence gofp-admin:manage, from its first login. */
    private static final UUID ADMIN_USER = UUID.randomUUID();
    private static final Map<String, Jwt> TOKENS = new ConcurrentHashMap<>();
    private static final List<RecordedRequest> SEEN = new CopyOnWriteArrayList<>();
    private static MockWebServer maas;
    private static final byte[] TILE = new byte[120_000];
    /** An offline package of 20 MiB: far over what the relay used to hold in memory. */
    private static final byte[] BIG = new byte[20 * 1024 * 1024];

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
                if (path.startsWith("/maas-api/v1/places/autocomplete") && path.contains("prefix=huge")) {
                    // MAAS cuts the header of an organization owner's token (about 7.5 KB) before reading the body.
                    return new MockResponse().setResponseCode(431);
                }
                if (path.startsWith("/maas-api/v1/places/autocomplete")) {
                    return json("[{\"label\":\"Pharmacie\",\"ref\":\"osm:n9\",\"location\":{\"lat\":3.86,\"lon\":11.51},\"category\":\"PHARMACY\"}]");
                }
                if (path.startsWith("/maas-api/v1/places/search")) {
                    return json("[{\"label\":\"Pharmacie du Centre\",\"ref\":\"osm:p1\",\"location\":{\"lat\":3.87,\"lon\":11.52},\"category\":\"PHARMACY\",\"address\":\"Rue 1.2\"}]");
                }
                if (path.startsWith("/maas-api/v1/places/nearby")) {
                    return json("[{\"id\":{\"value\":\"yow:9\"},\"name\":\"Marché Mokolo\",\"category\":\"MARKET\",\"location\":{\"lat\":3.87,\"lon\":11.50}}]");
                }
                if (path.startsWith("/maas-api/v1/offline/packages/pk1/download/tiles")) {
                    boolean ranged = r.getHeader("Range") != null;
                    return new MockResponse().setResponseCode(ranged ? 206 : 200).setHeader("Content-Type", "application/zip")
                            .setHeader("Content-Disposition", "attachment; filename=\"pk1.zip\"").setHeader("ETag", "\"pk1-v1\"")
                            .setBody(new Buffer().write(ranged ? new byte[] {1, 2, 3, 4, 5} : BIG));
                }
                if (path.startsWith("/maas-api/v1/moderation/pending")) {
                    return json("[]");
                }
                if (path.startsWith("/maas-api/v1/geocode/forward")) {
                    return json("[{\"matchedAddress\":\"Bonanjo, Douala\",\"location\":{\"lat\":4.05,\"lon\":9.69},\"confidence\":0.9}]");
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
        registry.add("TNT_FIRST_ADMIN_USER_IDS", ADMIN_USER::toString);
        registry.add("tnt.maas.client-id", () -> "it-maas-client");
        registry.add("tnt.maas.api-key", () -> "it-maas-key");
        registry.add("tnt.gofp.relay-nearby.per-minute", () -> "60");
        registry.add("tnt.maas.base-url", () -> maas.url("/maas-api/v1").toString().replaceAll("/$", ""));
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    @MockitoBean ReactiveJwtDecoder jwtDecoder;
    @Autowired WebTestClient web;
    @Autowired org.springframework.r2dbc.core.DatabaseClient db;

    @BeforeEach
    void decoder() {
        SEEN.clear();
        when(jwtDecoder.decode(anyString())).thenAnswer(i -> {
            Jwt jwt = TOKENS.get(i.<String>getArgument(0));
            return jwt == null ? Mono.error(new BadJwtException("unknown")) : Mono.just(jwt);
        });
    }

    private static String token() {
        return token("it-" + UUID.randomUUID());
    }

    private static String token(String value) {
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

        assertThat(SEEN).hasSize(2).allSatisfy(r -> {
            assertThat(r.getHeader("Authorization")).isEqualTo("Bearer " + mine);
            // D-234: MAAS answers 401 CLIENT_CREDENTIALS_REQUIRED without the Kernel client credentials.
            assertThat(r.getHeader("X-Client-Id")).isEqualTo("it-maas-client");
            assertThat(r.getHeader("X-Api-Key")).isEqualTo("it-maas-key");
        });
    }

    @Test
    @DisplayName("a token too large for MAAS (431) is reported as such, not as an opaque HTTP 431")
    void oversizedTokenIsExplained() {
        web.get().uri("/api/v1/gofp/maps/autocomplete?prefix=huge").headers(h -> h.setBearerAuth(token()))
                .exchange().expectStatus().isEqualTo(502)
                .expectBody().jsonPath("$.message").value(m -> assertThat(String.valueOf(m)).contains("jeton de connexion trop volumineux"));
    }

    @Test
    @DisplayName("a token above MAAS's header limit (tenant owner, ~10 KB) is not forwarded: the call still succeeds on the client credentials (D-398)")
    void oversizedTokenIsNotForwarded() {
        String big = token("it-" + "x".repeat(9000));
        SEEN.clear();
        web.get().uri("/api/v1/gofp/maps/autocomplete?prefix=pharm").headers(h -> h.setBearerAuth(big))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$[0].label").isEqualTo("Pharmacie");
        assertThat(SEEN).hasSize(1).allSatisfy(r -> {
            assertThat(r.getHeader("Authorization")).as("the heavy token stays out of the call to MAAS").isNull();
            assertThat(r.getHeader("X-Client-Id")).isEqualTo("it-maas-client");
            assertThat(r.getHeader("X-Api-Key")).isEqualTo("it-maas-key");
        });
        web.get().uri("/api/v1/gofp/maps/autocomplete?prefix=pharm").exchange().expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("search and nearby are served by the Core with the user's token (places-controller of MAAS)")
    void searchAndNearbyThroughTheCore() {
        String mine = token();
        web.get().uri("/api/v1/gofp/maps/search?query=pharmacie&lat=3.86&lon=11.51&category=PHARMACY")
                .headers(h -> h.setBearerAuth(mine)).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$[0].label").isEqualTo("Pharmacie du Centre").jsonPath("$[0].address").isEqualTo("Rue 1.2");
        web.get().uri("/api/v1/gofp/maps/nearby?lat=3.86&lon=11.51&radiusMeters=800")
                .headers(h -> h.setBearerAuth(mine)).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$[0].label").isEqualTo("Marché Mokolo").jsonPath("$[0].ref").isEqualTo("yow:9");
        web.get().uri("/api/v1/gofp/maps/nearby?lat=3.86&lon=11.51&radiusMeters=999999")
                .headers(h -> h.setBearerAuth(mine)).exchange().expectStatus().isBadRequest();
        web.get().uri("/api/v1/gofp/maps/search?query=pharmacie").exchange().expectStatus().isUnauthorized();
        assertThat(SEEN).extracting(RecordedRequest::getPath)
                .anySatisfy(p -> assertThat(p).startsWith("/maas-api/v1/places/search"))
                .anySatisfy(p -> assertThat(p).startsWith("/maas-api/v1/places/nearby"));
    }

    @Test
    @DisplayName("D-236: every MAAS operation through Link — platform key + user token, administrator operations kept to gofp-admin:manage")
    void linkRelay() {
        java.util.UUID id = java.util.UUID.randomUUID();
        String clientId = "it-link-" + id.toString().substring(0, 8);
        String key = "tnt_it" + java.util.UUID.randomUUID().toString().replace("-", "");
        java.time.Duration wait = java.time.Duration.ofSeconds(30);
        db.sql("INSERT INTO tnt_platform_clients (id, client_id, name, platform_code, environment, status) VALUES (:i, :c, 'IT Link backend', 'LINK', 'DEV', 'ACTIVE')")
                .bind("i", id.toString()).bind("c", clientId).fetch().rowsUpdated().block(wait);
        db.sql("INSERT INTO tnt_api_keys (id, platform_client_id, key_prefix, key_hash, status) VALUES (:k, :i, :p, :h, 'ACTIVE')")
                .bind("k", java.util.UUID.randomUUID().toString()).bind("i", id.toString()).bind("p", key.substring(0, 12))
                .bind("h", new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(key)).fetch().rowsUpdated().block(wait);
        db.sql("INSERT INTO tnt_client_permissions (id, platform_client_id, scope) VALUES (:k, :i, 'LINK:*')")
                .bind("k", java.util.UUID.randomUUID().toString()).bind("i", id.toString()).fetch().rowsUpdated().block(wait);

        String plain = token();
        String admin = tokenWith(ADMIN_USER);

        // user operation: platform key + user token → MAAS gets the user's own token
        web.get().uri("/api/v1/platform/link/maas/places/nearby?lat=3.86&lon=11.51")
                .header("X-Client-Id", clientId).header("X-Api-Key", key).headers(h -> h.setBearerAuth(plain))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$[0].name").isEqualTo("Marché Mokolo");
        assertThat(SEEN).anySatisfy(r -> {
            assertThat(r.getPath()).startsWith("/maas-api/v1/places/nearby");
            assertThat(r.getHeader("Authorization")).isEqualTo("Bearer " + plain);
            assertThat(r.getHeader("X-Client-Id")).isEqualTo("it-maas-client");
        });
        // no platform key, or no user token: refused
        web.get().uri("/api/v1/platform/link/maas/places/nearby?lat=3.86&lon=11.51").headers(h -> h.setBearerAuth(plain))
                .exchange().expectStatus().isUnauthorized();
        web.get().uri("/api/v1/platform/link/maas/places/nearby?lat=3.86&lon=11.51")
                .header("X-Client-Id", clientId).header("X-Api-Key", key).exchange().expectStatus().isUnauthorized();
        // first login of the administrator (records its TNT_ADMIN grant), then:
        web.get().uri("/api/v1/platform/link/maas/places/nearby?lat=3.86&lon=11.51")
                .header("X-Client-Id", clientId).header("X-Api-Key", key).headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk();
        // an administrator operation is unknown on the user route, forbidden to a plain user, served to an administrator
        web.get().uri("/api/v1/platform/link/maas/moderation/pending")
                .header("X-Client-Id", clientId).header("X-Api-Key", key).headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isNotFound();
        web.get().uri("/api/v1/platform/link/maas-admin/moderation/pending")
                .header("X-Client-Id", clientId).header("X-Api-Key", key).headers(h -> h.setBearerAuth(plain))
                .exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/platform/link/maas-admin/moderation/pending")
                .header("X-Client-Id", clientId).header("X-Api-Key", key).headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isOk();
    }

    @Autowired org.springframework.context.ApplicationContext context;

    @Test
    @DisplayName("D-237: a 20 MiB offline package crosses the Link relay as a stream (resumable), and the relay caches reference data per tenant")
    void streamingAndCache() {
        java.util.UUID id = java.util.UUID.randomUUID();
        String clientId = "it-stream-" + id.toString().substring(0, 8);
        String key = "tnt_it" + java.util.UUID.randomUUID().toString().replace("-", "");
        java.time.Duration wait = java.time.Duration.ofSeconds(30);
        db.sql("INSERT INTO tnt_platform_clients (id, client_id, name, platform_code, environment, status) VALUES (:i, :c, 'IT Link stream', 'LINK', 'DEV', 'ACTIVE')")
                .bind("i", id.toString()).bind("c", clientId).fetch().rowsUpdated().block(wait);
        db.sql("INSERT INTO tnt_api_keys (id, platform_client_id, key_prefix, key_hash, status) VALUES (:k, :i, :p, :h, 'ACTIVE')")
                .bind("k", java.util.UUID.randomUUID().toString()).bind("i", id.toString()).bind("p", key.substring(0, 12))
                .bind("h", new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(key)).fetch().rowsUpdated().block(wait);
        db.sql("INSERT INTO tnt_client_permissions (id, platform_client_id, scope) VALUES (:k, :i, 'LINK:*')")
                .bind("k", java.util.UUID.randomUUID().toString()).bind("i", id.toString()).fetch().rowsUpdated().block(wait);
        String mine = token();
        WebTestClient big = web.mutate().codecs(c -> c.defaultCodecs().maxInMemorySize(64 * 1024 * 1024)).build();

        byte[] body = big.get().uri("/api/v1/platform/link/maas/offline/packages/pk1/download/tiles")
                .header("X-Client-Id", clientId).header("X-Api-Key", key).headers(h -> h.setBearerAuth(mine))
                .exchange().expectStatus().isOk()
                .expectHeader().contentType("application/zip")
                .expectHeader().valueEquals("Content-Disposition", "attachment; filename=\"pk1.zip\"")
                .expectHeader().valueEquals("ETag", "\"pk1-v1\"")
                .expectBody(byte[].class).returnResult().getResponseBody();
        assertThat(body).hasSize(BIG.length);

        big.get().uri("/api/v1/platform/link/maas/offline/packages/pk1/download/tiles")
                .header("X-Client-Id", clientId).header("X-Api-Key", key).headers(h -> h.setBearerAuth(mine)).header("Range", "bytes=0-4")
                .exchange().expectStatus().isEqualTo(206).expectBody(byte[].class).isEqualTo(new byte[] {1, 2, 3, 4, 5});
        assertThat(SEEN).anySatisfy(r -> assertThat(r.getHeader("Range")).isEqualTo("bytes=0-4"));

        // cache: the same search twice by the same tenant costs MAAS one call
        String q = "/api/v1/platform/link/maas/places/search?query=cache-" + id;
        SEEN.clear();
        for (int i = 0; i < 2; i++) {
            web.get().uri(q).header("X-Client-Id", clientId).header("X-Api-Key", key).headers(h -> h.setBearerAuth(mine))
                    .exchange().expectStatus().isOk().expectBody().jsonPath("$[0].label").isEqualTo("Pharmacie du Centre");
        }
        assertThat(SEEN.stream().filter(r -> r.getPath().startsWith("/maas-api/v1/places/search")).map(r -> r.getPath() + " " + r.getHeaders()).toList())
                .hasSize(1);
    }

    @Test
    @DisplayName("D-237: the geo module geocodes through MAAS (no Nominatim bean), and a published address is located by the Core")
    void geoThroughMaas() throws Exception {
        assertThat(context.getBeansOfType(com.yowyob.tiibntick.core.geo.application.port.out.IGeocodingProvider.class).values())
                .singleElement().isInstanceOf(com.yowyob.tiibntick.core.linkback.adapter.out.maas.MaasGeocodingProvider.class);

        String mine = token();
        web.get().uri("/api/v1/geo/geocode?address=Bonanjo&cityCode=Douala").headers(h -> h.setBearerAuth(mine))
                .exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.coordinates.latitude").isEqualTo(4.05).jsonPath("$.coordinates.longitude").isEqualTo(9.69);
        assertThat(SEEN).anySatisfy(r -> {
            assertThat(r.getPath()).startsWith("/maas-api/v1/geocode/forward");
            assertThat(r.getHeader("Authorization")).isEqualTo("Bearer " + mine);
        });

        // the shipment publication locates the addresses typed without a map pick
        Object announcements = context.getBean(com.yowyob.tiibntick.core.gofreelancer.application.service.AnnouncementApplicationService.class);
        java.lang.reflect.Field f = announcements.getClass().getSuperclass() == Object.class
                ? announcements.getClass().getDeclaredField("addressLocator")
                : com.yowyob.tiibntick.core.gofreelancer.application.service.AnnouncementApplicationService.class.getDeclaredField("addressLocator");
        f.setAccessible(true);
        assertThat(f.get(org.springframework.aop.framework.AopProxyUtils.getSingletonTarget(announcements) != null
                ? org.springframework.aop.framework.AopProxyUtils.getSingletonTarget(announcements) : announcements)).isNotNull();
    }

    private static String tokenWith(UUID user) {
        String value = "it-" + UUID.randomUUID();
        TOKENS.put(value, Jwt.withTokenValue(value).header("alg", "none").subject(user.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .claim("tid", TENANT.toString()).claim("permissions", List.of()).build());
        return value;
    }

    @Test
    @DisplayName("D-235: the address search of the forms falls back on MAAS (with the user's token), not on a public geocoder")
    void addressSearchGeocodesWithMaas() {
        String mine = token();
        web.get().uri("/api/addresses/search?query=Bonanjo&city=Douala").headers(h -> h.setBearerAuth(mine))
                .exchange().expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].address.city").isEqualTo("Douala")
                .jsonPath("$[0].address.coordinates.latitude").isEqualTo(4.05)
                .jsonPath("$[0].address.coordinates.longitude").isEqualTo(9.69);

        assertThat(SEEN).anySatisfy(r -> {
            assertThat(r.getPath()).startsWith("/maas-api/v1/geocode/forward");
            assertThat(r.getHeader("Authorization")).isEqualTo("Bearer " + mine);
        });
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
    @DisplayName("relay points near a position: 200 with a list, 400 for an impossible position, open to visitors (D-402) but capped per address")
    void nearbyRelayPoints() {
        String mine = token();
        web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat=3.86&lon=11.51&radiusKm=15")
                .headers(h -> h.setBearerAuth(mine)).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$").isArray();
        web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat=123&lon=11.51")
                .headers(h -> h.setBearerAuth(mine)).exchange().expectStatus().isBadRequest();
        // D-402: the public "find a relay point" page calls it without a token; only the public view is returned
        web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat=3.86&lon=11.51").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$").isArray();
        // …while the rest of the relay point routes stay closed to a visitor
        web.get().uri("/api/v1/gofp/relay-point-profiles").exchange().expectStatus().isUnauthorized();
        web.get().uri("/api/v1/gofp/relay-point-profiles/active-approved").exchange().expectStatus().isUnauthorized();
        // a client address cannot send more than 60 a minute: the 61st is refused with RATE_LIMITED
        for (int i = 0; i < 60; i++) {
            web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat=3.86&lon=11.51&limit=1")
                    .header("X-Forwarded-For", "203.0.113.7").exchange().expectStatus().isOk();
        }
        web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat=3.86&lon=11.51&limit=1")
                .header("X-Forwarded-For", "203.0.113.7").exchange().expectStatus().isEqualTo(429)
                .expectBody().jsonPath("$.code").isEqualTo("RATE_LIMITED");
        // another address is not affected
        web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat=3.86&lon=11.51&limit=1")
                .header("X-Forwarded-For", "203.0.113.8").exchange().expectStatus().isOk();
    }
}
