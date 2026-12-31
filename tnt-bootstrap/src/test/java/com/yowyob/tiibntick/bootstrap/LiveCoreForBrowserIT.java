package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.core.roles.domain.model.TntRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * A real Core kept alive for a browser session (browser tests of the apps): the same application as the other full-stack
 * ITs, with accounts, profiles and announcements in place, and tokens that carry the permissions of the role. Runs only
 * when {@code TNT_IT_LIVE_PORT} is set; stops when the file named by {@code TNT_IT_LIVE_STOP} exists.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@AutoConfigureWebTestClient(timeout = "PT60S")
@EnabledIfEnvironmentVariable(named = "TNT_IT_LIVE_PORT", matches = ".+")
@DisplayName("A live Core for a browser session")
class LiveCoreForBrowserIT {

    private static final UUID SYSTEM = PlatformTenant.id();
    /** The platform administrator of this class (read once at start-up from the allow-list). */
    private static final UUID ADMIN = UUID.randomUUID();
    private static final Map<String, Jwt> TOKENS = new ConcurrentHashMap<>();
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST = new ParameterizedTypeReference<>() {};
    private static final Duration WAIT = Duration.ofSeconds(15);

    @DynamicPropertySource
    static void infrastructure(DynamicPropertyRegistry registry) {
        registry.add("server.port", () -> System.getenv("TNT_IT_LIVE_PORT"));
        registry.add("KAFKA_BOOTSTRAP", () -> System.getenv("TNT_IT_KAFKA_BOOTSTRAP"));
        registry.add("DB_HOST", () -> env("TNT_IT_DB_HOST", "localhost"));
        registry.add("DB_PORT", () -> env("TNT_IT_DB_PORT", "5433"));
        registry.add("DB_NAME", () -> env("TNT_IT_DB_NAME", "tiibntick_core"));
        registry.add("DB_USER", () -> env("TNT_IT_DB_USER", "tiibntick"));
        registry.add("DB_PASSWORD", () -> env("TNT_IT_DB_PASSWORD", "tiibntick_pass"));
        registry.add("REDIS_HOST", () -> env("TNT_IT_REDIS_HOST", "localhost"));
        registry.add("REDIS_PORT", () -> env("TNT_IT_REDIS_PORT", "6379"));
        registry.add("TNT_PLATFORM_TENANT_ID", SYSTEM::toString);
        registry.add("TNT_FIRST_ADMIN_USER_IDS", ADMIN::toString);
        registry.add("DB_POOL_MAX_SIZE", () -> "30");
        registry.add("ELASTICSEARCH_ENABLED", () -> "false");
        registry.add("TNT_SENTIMENT_ENABLED", () -> "false");
        registry.add("JWT_AUTO_GENERATE_KEY_PAIR", () -> "true");
        registry.add("TNT_AUTH_ALLOW_ANONYMOUS", () -> "false");
        registry.add("TNT_ROLES_AOP_ENABLED", () -> "true");
        registry.add("TNT_ROLES_PROVISION_ON_STARTUP", () -> "false");
        // never the production Kernel: a dead local port
        registry.add("tnt.kernel.base-url", () -> "http://localhost:9");
        registry.add("tnt.kernel.api-key", () -> "it-none");
        registry.add("tnt.kernel.client-id", () -> "it-none");
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    @MockitoBean ReactiveJwtDecoder jwtDecoder;
    /** No routing service in the tests: the road is what each test says it is (D-342). */
    @MockitoBean com.yowyob.tiibntick.core.geo.application.port.out.IRoadRouteEstimator roads;
    @Autowired WebTestClient web;
    @Autowired DatabaseClient db;

    /** A remote place per test run, so that no courier of another run or test is near. */
    private final double lat = 2.0 + ThreadLocalRandom.current().nextDouble(0, 2.0);
    private final double lon = 13.0 + ThreadLocalRandom.current().nextDouble(0, 2.0);

    @BeforeEach
    void decoder() {
        when(jwtDecoder.decode(anyString())).thenAnswer(i -> {
            Jwt jwt = TOKENS.get(i.<String>getArgument(0));
            return jwt == null ? Mono.error(new org.springframework.security.oauth2.jwt.BadJwtException("unknown"))
                    : Mono.just(jwt);
        });
    }

    private static final List<String> APP_USER = List.of("announcement:create", "announcement:respond",
            "announcement:elect", "announcement:update", "delivery:confirm", "mission:start", "mission:complete");

    /** A token with the permissions the role really carries in the Core (the enum is the source of truth). */
    private static String token(UUID subject, String value, TntRole role) {
        java.util.Set<String> perms = new java.util.LinkedHashSet<>(APP_USER);
        perms.addAll(role.defaultPermissions());
        TOKENS.put(value, Jwt.withTokenValue(value).header("alg", "none").subject(subject.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(6 * 3600))
                .claim("tid", SYSTEM.toString()).claim("permissions", List.copyOf(perms)).build());
        return value;
    }

    private Map<String, Object> row(String sql, UUID id) {
        return db.sql(sql).bind("id", id).fetch().one().block(WAIT);
    }

    private String deliveryStatus(UUID deliveryId) {
        return String.valueOf(row("SELECT status FROM tnt_deliveries WHERE id = :id", deliveryId).get("status"));
    }

    private record Account(UUID user, String token) {
    }

    private Account account(String tokenValue, TntRole role) {
        UUID user = UUID.randomUUID();
        return new Account(user, token(user, tokenValue, role));
    }

    private void verifiedIdentity(Account person) {
        db.sql("INSERT INTO tnt_actor.tnt_user (user_id, first_seen_at, first_seen_tenant_id, last_seen_at, status_since, "
                        + "identity_kyc_status, identity_verified_at, created_at, updated_at) "
                        + "VALUES (:u, now(), :t, now(), now(), 'VERIFIED', now(), now(), now()) "
                        + "ON CONFLICT (user_id) DO UPDATE SET identity_kyc_status = 'VERIFIED', identity_verified_at = now()")
                .bind("u", person.user()).bind("t", SYSTEM).fetch().rowsUpdated().block(WAIT);
    }

    private UUID courier(Account courier) {
        web.post().uri("/api/v1/freelancers").headers(h -> h.setBearerAuth(courier.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("serviceZoneIds", List.of()))
                .exchange().expectStatus().isCreated();
        web.put().uri("/api/v1/gofp/freelancer-profiles/me/vehicle").headers(h -> h.setBearerAuth(courier.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("vehicleType", "moto",
                        "plateNumber", "IT " + ThreadLocalRandom.current().nextInt(100_000, 999_999), "maxCapacityKg", 40))
                .exchange().expectStatus().isOk();
        web.put().uri("/api/v1/gofp/freelancer-profiles/me/availability").headers(h -> h.setBearerAuth(courier.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("status", "available"))
                .exchange().expectStatus().is2xxSuccessful();
        web.put().uri("/api/v1/gofp/freelancer-profiles/me/location").headers(h -> h.setBearerAuth(courier.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("latitude", lat, "longitude", lon))
                .exchange().expectStatus().is2xxSuccessful();
        return UUID.fromString(String.valueOf(db.sql("SELECT id FROM gofp_freelancers WHERE core_user_id = :u")
                .bind("u", courier.user()).fetch().one().block(WAIT).get("id")));
    }

    private Map<String, Object> addressDto(String street) {
        return Map.of("address", Map.of("street", street, "city", "Douala", "country", "CM",
                "coordinates", Map.of("latitude", lat, "longitude", lon)));
    }


    private static void dump(String name, Object body) {
        String dir = System.getenv("TNT_IT_FIXTURES_OUT");
        if (dir == null || dir.isBlank()) {
            return;
        }
        try {
            java.nio.file.Path out = java.nio.file.Path.of(dir);
            java.nio.file.Files.createDirectories(out);
            java.nio.file.Files.writeString(out.resolve(name + ".json"), new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(body));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void client(Account who) {
        verifiedIdentity(who);
        web.post().uri("/api/v1/clients").headers(h -> h.setBearerAuth(who.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of()).exchange().expectStatus().isCreated();
    }

    private UUID quote(Account owner, String title) {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("description", "Colis de test");
        body.put("pricingMode", "QUOTE_REQUEST");
        body.put("paymentMethod", "CASH");
        body.put("pickupAddress", addressDto("Rue de la Joie"));
        body.put("deliveryAddress", addressDto("Avenue Kennedy"));
        body.put("packet", Map.of("weight", 2.0, "description", "Livres"));
        body.put("recipientFirstName", "Marie");
        body.put("recipientPhone", "+237677000001");
        Map<String, Object> created = web.post().uri("/api/announcements").headers(h -> h.setBearerAuth(owner.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body)
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        UUID id = UUID.fromString(created.get("id").toString());
        if (!"PUBLISHED".equals(String.valueOf(created.get("status")))) {
            web.patch().uri("/api/announcements/" + id + "/publish").headers(h -> h.setBearerAuth(owner.token()))
                    .exchange().expectStatus().is2xxSuccessful();
        }
        return id;
    }

    private void offer(Account courier, UUID profile, UUID announcement, String price) {
        web.post().uri("/api/announcements/" + announcement + "/respond").headers(h -> h.setBearerAuth(courier.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("freelancerId", profile.toString(), "proposedPrice", price, "proposedCurrency", "XAF", "note", "Je peux livrer"))
                .exchange().expectStatus().isCreated();
    }

    private List<Map<String, Object>> answered(Account courier, UUID profile) {
        return web.get().uri("/api/announcements/subscriptions/freelancer/" + profile).headers(h -> h.setBearerAuth(courier.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
    }

    private Map<String, Object> mine(List<Map<String, Object>> list, UUID announcement) {
        return list.stream().filter(a -> announcement.toString().equals(String.valueOf(a.get("id")))).findFirst().orElseThrow();
    }

    /** A relay point of {@code capacity} parcels; returns the hub id the clients send. */
    private UUID relay(Account owner, int capacity) {
        verifiedIdentity(owner);
        web.post().uri("/api/v1/gofp/freelancer-profiles").headers(h -> h.setBearerAuth(owner.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("coreFreelancerId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated();
        Map<String, Object> created = web.post().uri("/api/addresses").headers(h -> h.setBearerAuth(owner.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(addressDto("Rue Joss"))
                .exchange().expectStatus().is2xxSuccessful().expectBody(MAP).returnResult().getResponseBody();
        UUID address = UUID.fromString(String.valueOf(created.get("id")));
        Map<String, Object> rp = web.put().uri("/api/v1/gofp/relay-point-profiles/mine")
                .headers(h -> h.setBearerAuth(owner.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Relais IT LA-1 " + UUID.randomUUID(),
                        "physicalAccessAddressId", address.toString(), "parcelCapacity", capacity))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        assertThat(rp.get("status")).isEqualTo("APPROVED");
        return UUID.fromString(String.valueOf(row("SELECT core_relay_point_id FROM gofp_relay_points WHERE id = :id",
                UUID.fromString(rp.get("id").toString())).get("core_relay_point_id")));
    }


    @Test
    @DisplayName("stays up for a browser session")
    void live() throws Exception {
        Account client = account("live-client", TntRole.CLIENT);
        Account a = account("live-courier-a", TntRole.FREELANCER);
        Account b = account("live-courier-b", TntRole.FREELANCER);
        Account owner = account("live-relay-owner", TntRole.FREELANCER);
        client(client);
        verifiedIdentity(a);
        verifiedIdentity(b);
        UUID profileA = courier(a);
        UUID profileB = courier(b);
        UUID hub = relay(owner, 20);

        // a quote with two offers (IN_NEGOTIATION) and a quote already given to A
        UUID negotiating = quote(client, "Colis en négociation");
        offer(a, profileA, negotiating, "2500");
        offer(b, profileB, negotiating, "1500");
        UUID given = quote(client, "Colis confié à Alice");
        offer(a, profileA, given, "3000");
        offer(b, profileB, given, "2800");
        List<Map<String, Object>> offers = web.get().uri("/api/announcements/" + given + "/subscriptions")
                .headers(h -> h.setBearerAuth(client.token())).exchange().expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        String offerOfA = offers.stream().filter(o -> profileA.toString().equals(String.valueOf(o.get("freelancerId"))))
                .findFirst().orElseThrow().get("subscriptionId").toString();
        Map<String, Object> assignedBody = web.post().uri("/api/announcements/" + given + "/assign").headers(h -> h.setBearerAuth(client.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("responseId", offerOfA)).exchange().expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<Map<String, Object>>() { }).returnResult().getResponseBody();

        Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("tenant", SYSTEM.toString());
        out.put("client", Map.of("user", client.user().toString(), "token", client.token()));
        out.put("courierA", Map.of("user", a.user().toString(), "profile", profileA.toString(), "token", a.token()));
        out.put("courierB", Map.of("user", b.user().toString(), "profile", profileB.toString(), "token", b.token()));
        out.put("relayOwner", Map.of("user", owner.user().toString(), "token", owner.token(), "hub", hub.toString()));
        out.put("announcements", Map.of("negotiating", negotiating.toString(), "given", given.toString()));
        out.put("pickupCodeOfGiven", String.valueOf(assignedBody.get("confirmationCode")));
        java.nio.file.Files.writeString(java.nio.file.Path.of(System.getenv("TNT_IT_LIVE_READY")),
                new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(out));

        java.nio.file.Path stop = java.nio.file.Path.of(System.getenv("TNT_IT_LIVE_STOP"));
        long until = System.currentTimeMillis() + 4L * 3600_000;
        while (!java.nio.file.Files.exists(stop) && System.currentTimeMillis() < until) {
            Thread.sleep(1000);
        }
    }
}
