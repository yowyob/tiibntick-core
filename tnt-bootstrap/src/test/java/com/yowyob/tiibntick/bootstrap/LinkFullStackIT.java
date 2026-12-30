package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Link on the real application and PostgreSQL (l7): every bean of lots C1 to C6 is wired, the migrations 001 to 013 and
 * the i18n seed apply, and the routes answer with the right security (platform key + user token, administrator
 * operations kept to {@code gofp-admin:manage}).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "PT60S")
@EnabledIfEnvironmentVariable(named = "TNT_IT_KAFKA_BOOTSTRAP", matches = ".+")
@DisplayName("Link C1–C6 on the real application")
class LinkFullStackIT {

    private static final UUID TENANT = PlatformTenant.id();
    private static final UUID ADMIN_USER = UUID.randomUUID();
    private static final Map<String, Jwt> TOKENS = new ConcurrentHashMap<>();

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
        registry.add("tnt.maas.base-url", () -> "http://localhost:9/maas-api/v1");
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    @MockitoBean ReactiveJwtDecoder jwtDecoder;
    @Autowired WebTestClient web;
    @Autowired org.springframework.r2dbc.core.DatabaseClient db;

    private String clientId;
    private String key;

    @BeforeEach
    void platformClient() {
        when(jwtDecoder.decode(anyString())).thenAnswer(i -> {
            Jwt jwt = TOKENS.get(i.<String>getArgument(0));
            return jwt == null ? Mono.error(new BadJwtException("unknown")) : Mono.just(jwt);
        });
        UUID id = UUID.randomUUID();
        clientId = "it-link-" + id.toString().substring(0, 8);
        key = "tnt_it" + UUID.randomUUID().toString().replace("-", "");
        Duration wait = Duration.ofSeconds(30);
        db.sql("INSERT INTO tnt_platform_clients (id, client_id, name, platform_code, environment, status) VALUES (:i, :c, 'IT Link backend', 'LINK', 'DEV', 'ACTIVE')")
                .bind("i", id.toString()).bind("c", clientId).fetch().rowsUpdated().block(wait);
        db.sql("INSERT INTO tnt_api_keys (id, platform_client_id, key_prefix, key_hash, status) VALUES (:k, :i, :p, :h, 'ACTIVE')")
                .bind("k", UUID.randomUUID().toString()).bind("i", id.toString()).bind("p", key.substring(0, 12))
                .bind("h", new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(key)).fetch().rowsUpdated().block(wait);
        db.sql("INSERT INTO tnt_client_permissions (id, platform_client_id, scope) VALUES (:k, :i, 'LINK:*')")
                .bind("k", UUID.randomUUID().toString()).bind("i", id.toString()).fetch().rowsUpdated().block(wait);
    }

    private static String tokenWith(UUID user) {
        String value = "it-" + UUID.randomUUID();
        TOKENS.put(value, Jwt.withTokenValue(value).header("alg", "none").subject(user.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .claim("tid", TENANT.toString()).claim("permissions", List.of()).build());
        return value;
    }

    private WebTestClient.RequestHeadersSpec<?> get(String uri, String token) {
        return web.get().uri(uri).header("X-Client-Id", clientId).header("X-Api-Key", key).headers(h -> h.setBearerAuth(token));
    }

    private WebTestClient.RequestBodySpec post(String uri, String token) {
        return web.post().uri(uri).header("X-Client-Id", clientId).header("X-Api-Key", key).headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON);
    }

    @Test
    @DisplayName("the tables of lots C4 to C6 exist and the Link notification templates are seeded")
    void schemaAndSeed() {
        Duration wait = Duration.ofSeconds(30);
        for (String table : List.of("pooling_suggestions", "board_listings", "board_listing_offers", "dao_zone_rules", "notification_reads",
                "delivery_reputation_events", "zone_challenges", "challenge_completions", "hub_presence", "proximity_alerts")) {
            Long n = db.sql("SELECT COUNT(*) AS n FROM tnt_link." + table).map((r, m) -> r.get("n", Long.class)).one().block(wait);
            org.assertj.core.api.Assertions.assertThat(n).as(table).isNotNull();
        }
        Long templates = db.sql("SELECT COUNT(*) AS n FROM i18n.message WHERE namespace = 'notify' AND msg_key LIKE 'notify.link.%'")
                .map((r, m) -> r.get("n", Long.class)).one().block(wait);
        org.assertj.core.api.Assertions.assertThat(templates).isEqualTo(10L);
    }

    @Test
    @DisplayName("pooling: a person with no active delivery gets nothing suggested; an unknown suggestion is 404; relay staff routes are kept to staff")
    void pooling() {
        String user = tokenWith(UUID.randomUUID());
        post("/api/v1/platform/link/pooling/scan", user).exchange().expectStatus().isOk().expectBody().json("[]");
        get("/api/v1/platform/link/pooling/mine", user).exchange().expectStatus().isOk().expectBody().json("[]");
        get("/api/v1/platform/link/pooling/" + UUID.randomUUID(), user).exchange().expectStatus().isNotFound();
        post("/api/v1/platform/link/pooling/" + UUID.randomUUID() + "/accept", user).exchange().expectStatus().isNotFound();
        get("/api/v1/platform/link/pooling/hubs/" + UUID.randomUUID() + "/expected", user).exchange().expectStatus().isForbidden();
        web.post().uri("/api/v1/platform/link/pooling/scan").headers(h -> h.setBearerAuth(user)).exchange().expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("challenges: only an administrator creates one, on a known zone; the list, my progress and the rankings answer")
    void challenges() {
        String user = tokenWith(UUID.randomUUID());
        String admin = tokenWith(ADMIN_USER);
        // first call of the administrator records its TNT_ADMIN grant
        get("/api/v1/platform/link/challenges", admin).exchange().expectStatus().isOk();

        String zoneBody = "{\"name\":\"Bastos IT\",\"description\":\"d\",\"centerLatitude\":3.85,\"centerLongitude\":11.5,\"radiusKm\":2.0}";
        post("/api/v1/platform/link/dao/zones", user).bodyValue(zoneBody).exchange().expectStatus().isForbidden();
        String zoneId = post("/api/v1/platform/link/dao/zones", admin).bodyValue(zoneBody).exchange().expectStatus().is2xxSuccessful()
                .expectBody(Map.class).returnResult().getResponseBody().get("id").toString();

        String start = Instant.now().minusSeconds(60).toString();
        String end = Instant.now().plus(Duration.ofDays(7)).toString();
        String challenge = "{\"zoneId\":\"" + zoneId + "\",\"title\":\"Bastos 10\",\"target\":10,\"rewardPoints\":50,\"startsAt\":\"" + start + "\",\"endsAt\":\"" + end + "\"}";
        post("/api/v1/platform/link/challenges", user).bodyValue(challenge).exchange().expectStatus().isForbidden();
        post("/api/v1/platform/link/challenges", admin).bodyValue(challenge.replace(zoneId, UUID.randomUUID().toString()))
                .exchange().expectStatus().isNotFound();
        String id = post("/api/v1/platform/link/challenges", admin).bodyValue(challenge).exchange().expectStatus().isOk()
                .expectBody(Map.class).returnResult().getResponseBody().get("id").toString();
        post("/api/v1/platform/link/challenges", admin).bodyValue(challenge.replace("\"target\":10", "\"target\":0"))
                .exchange().expectStatus().isBadRequest();

        get("/api/v1/platform/link/challenges?zoneId=" + zoneId, user).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$[0].title").isEqualTo("Bastos 10").jsonPath("$[0].active").isEqualTo(true);
        get("/api/v1/platform/link/challenges/mine", user).exchange().expectStatus().isOk().expectBody().json("[]");
        get("/api/v1/platform/link/challenges/" + id + "/ranking", user).exchange().expectStatus().isOk().expectBody().json("[]");
        get("/api/v1/platform/link/leaderboard/zones/" + zoneId, user).exchange().expectStatus().isOk().expectBody().json("[]");
        get("/api/v1/platform/link/challenges/" + UUID.randomUUID() + "/ranking", user).exchange().expectStatus().isNotFound();
        post("/api/v1/platform/link/challenges/" + id + "/cancel", user).exchange().expectStatus().isForbidden();
        post("/api/v1/platform/link/challenges/" + id + "/cancel", admin).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.cancelled").isEqualTo(true);
        get("/api/v1/platform/link/challenges?zoneId=" + zoneId, user).exchange().expectStatus().isOk().expectBody().json("[]");
        get("/api/v1/platform/link/hubs/" + UUID.randomUUID() + "/presence", user).exchange().expectStatus().isForbidden();
    }

    @Test
    @DisplayName("C3 and C4 routes answer: search, map layers, board listings, notifications with read receipts")
    void earlierLots() {
        String user = tokenWith(UUID.randomUUID());
        get("/api/v1/platform/link/nodes/search?q=ba", user).exchange().expectStatus().isOk();
        get("/api/v1/platform/link/nodes/search?q=b", user).exchange().expectStatus().isOk().expectBody().json("[]"); // too short: nothing, not an error
        get("/api/v1/platform/link/map/layers?minLat=3.7&minLng=11.4&maxLat=3.9&maxLng=11.6", user).exchange().expectStatus().isOk();
        get("/api/v1/platform/link/board/listings/nearby?lat=3.85&lng=11.5", user).exchange().expectStatus().isOk().expectBody().json("[]");
        get("/api/v1/platform/link/notifications/me/unread-count", user).exchange().expectStatus().isOk();
        get("/api/v1/platform/link/notifications/me/unread", user).exchange().expectStatus().isOk().expectBody().json("[]");
    }
}
