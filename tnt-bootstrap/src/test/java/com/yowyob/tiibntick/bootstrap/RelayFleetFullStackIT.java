package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.r2dbc.core.DatabaseClient;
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
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * D-228 on the real application and PostgreSQL (l7), through the routes the BFF calls: the owner of an approved POINT
 * relay point registers vehicles in his own Kernel agency and puts approved couriers at the wheel; another owner never
 * sees, assigns or retires those vehicles; the organisation and the agency come from the point, never from the body.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "PT60S")
@EnabledIfEnvironmentVariable(named = "TNT_IT_KAFKA_BOOTSTRAP", matches = ".+")
@DisplayName("D-228 — the fleet of a POINT relay point")
class RelayFleetFullStackIT {

    private static final UUID TENANT = PlatformTenant.id();
    private static final Map<String, Jwt> TOKENS = new ConcurrentHashMap<>();
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST = new ParameterizedTypeReference<>() {};
    private static final Duration WAIT = Duration.ofSeconds(20);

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
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    @MockitoBean ReactiveJwtDecoder jwtDecoder;
    @Autowired WebTestClient web;
    @Autowired DatabaseClient db;

    @BeforeEach
    void decoder() {
        when(jwtDecoder.decode(anyString())).thenAnswer(i -> {
            Jwt jwt = TOKENS.get(i.<String>getArgument(0));
            return jwt == null ? Mono.error(new org.springframework.security.oauth2.jwt.BadJwtException("unknown"))
                    : Mono.just(jwt);
        });
    }

    /** A token of {@code user} working in the Kernel organization {@code oid}, in the Kernel agency {@code aid}. */
    private static String token(UUID user, UUID oid, UUID aid) {
        String value = "it-" + UUID.randomUUID();
        Jwt.Builder jwt = Jwt.withTokenValue(value).header("alg", "none").subject(user.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .claim("tid", TENANT.toString()).claim("permissions", List.of("announcement:create"));
        if (oid != null) jwt.claim("oid", oid.toString());
        if (aid != null) jwt.claim("aid", aid.toString());
        TOKENS.put(value, jwt.build());
        return value;
    }

    private static final String FLEET = "/api/v1/gofp/relay-point-profiles/mine/fleet";

    private Map<String, Object> openPoint(String token, String name) {
        web.post().uri("/api/v1/gofp/freelancer-profiles").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("coreFreelancerId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated();
        return web.put().uri("/api/v1/gofp/relay-point-profiles/mine").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("name", name, "parcelCapacity", 10))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
    }

    private void approve(Object relayPointId) {
        setStatus(relayPointId, "APPROVED");
    }

    private void setStatus(Object relayPointId, String status) {
        db.sql("UPDATE gofp_relay_points SET status = '" + status + "' WHERE id = :id").bind("id", UUID.fromString(relayPointId.toString()))
                .fetch().rowsUpdated().block(WAIT);
    }

    private Map<String, Object> vehicleBody(String plate) {
        return Map.of("registrationNumber", plate, "brand", "Yamaha", "model", "Crypton", "yearOfManufacture", 2022,
                "type", "MOTORCYCLE", "maxWeightKg", 60, "maxVolumeM3", 0.3);
    }

    private Map<String, Object> register(String token, String plate) {
        return web.post().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(token)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(vehicleBody(plate)).exchange().expectStatus().is2xxSuccessful().expectBody(MAP).returnResult()
                .getResponseBody();
    }

    /** An independent courier, approved and active (the approval is staff's: done in the database here). */
    private String approvedCourier() {
        UUID user = UUID.randomUUID();
        String token = token(user, null, null);
        Map<String, Object> profile = web.post().uri("/api/v1/gofp/freelancer-profiles").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("coreFreelancerId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        db.sql("UPDATE gofp_freelancers SET status = 'APPROVED', is_active = true WHERE core_user_id = :u").bind("u", user)
                .fetch().rowsUpdated().block(WAIT);
        return profile.get("coreFreelancerId").toString();
    }

    @Test
    @DisplayName("a point not approved yet has no fleet (409 RELAY_NOT_READY); once approved, vehicles are registered in its own agency")
    void registerInOwnAgency() {
        UUID user = UUID.randomUUID();
        UUID oid = UUID.randomUUID();
        UUID aid = UUID.randomUUID();
        String owner = token(user, oid, aid);
        Map<String, Object> point = openPoint(owner, "Relais flotte");
        // a new point is approved by default (D-158): put it back in the queue to see the "not ready" answer
        setStatus(point.get("id"), "PENDING");

        web.get().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(owner)).exchange()
                .expectStatus().isEqualTo(409).expectBody().jsonPath("$.code").isEqualTo("RELAY_NOT_READY");

        approve(point.get("id"));
        // the body cannot impose another agency or organization: the Core refuses the fields outright (400)...
        Map<String, Object> body = new java.util.HashMap<>(vehicleBody("XX-" + ThreadLocalRandom.current().nextInt(1000, 9999) + "-IT"));
        body.put("agencyId", UUID.randomUUID().toString());
        body.put("organizationId", UUID.randomUUID().toString());
        web.post().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(owner)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body).exchange().expectStatus().isBadRequest();
        // ...and a regular registration lands in the point's own agency and organization
        Map<String, Object> vehicle = register(owner, "LT-" + ThreadLocalRandom.current().nextInt(1000, 9999) + "-IT");
        assertThat(vehicle.get("agencyId")).isEqualTo(aid.toString());
        assertThat(vehicle.get("organizationId")).isEqualTo(oid.toString());
        assertThat(vehicle.get("status")).isEqualTo("AVAILABLE");

        List<Map<String, Object>> mine = web.get().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(owner)).exchange()
                .expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(mine).extracting(v -> v.get("id")).contains(vehicle.get("id"));
    }

    @Test
    @DisplayName("another owner never sees, assigns, retires or maintains the vehicles of this point (404 VEHICLE_NOT_FOUND)")
    void otherOwnerIsLockedOut() {
        String ownerA = token(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        String ownerB = token(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        approve(openPoint(ownerA, "Relais A flotte").get("id"));
        approve(openPoint(ownerB, "Relais B flotte").get("id"));
        Map<String, Object> vehicleA = register(ownerA, "AA-" + ThreadLocalRandom.current().nextInt(1000, 9999) + "-IT");
        String id = vehicleA.get("id").toString();

        List<Map<String, Object>> seenByB = web.get().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(ownerB)).exchange()
                .expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(seenByB).extracting(v -> v.get("id")).doesNotContain(vehicleA.get("id"));

        String courier = approvedCourier();
        for (String path : List.of("/driver/release", "/retire", "/maintenance/complete")) {
            web.post().uri(FLEET + "/vehicles/" + id + path).headers(h -> h.setBearerAuth(ownerB)).exchange()
                    .expectStatus().isNotFound().expectBody().jsonPath("$.code").isEqualTo("VEHICLE_NOT_FOUND");
        }
        web.post().uri(FLEET + "/vehicles/" + id + "/driver").headers(h -> h.setBearerAuth(ownerB))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("driverId", courier)).exchange().expectStatus().isNotFound();
        web.post().uri(FLEET + "/vehicles/" + id + "/maintenance").headers(h -> h.setBearerAuth(ownerB))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("maintenanceType", "PREVENTIVE", "reason", "x"))
                .exchange().expectStatus().isNotFound();

        // still available and unassigned for its owner
        assertThat(db.sql("SELECT status FROM tnt_vehicles WHERE id = :id").bind("id", UUID.fromString(id)).fetch().one()
                .block(WAIT).get("status")).isEqualTo("AVAILABLE");
    }

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1, 1, 0, 0, 1, 0, 1, 0, 0, (byte) 0xFF, (byte) 0xD9};

    private WebTestClient.ResponseSpec addPicture(String token, String vehicleId, byte[] bytes, String name, MediaType type) {
        MultipartBodyBuilder body = new MultipartBodyBuilder();
        body.part("file", new ByteArrayResource(bytes) {
            @Override public String getFilename() { return name; }
        }).contentType(type);
        return web.post().uri(FLEET + "/vehicles/" + vehicleId + "/photos").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.MULTIPART_FORM_DATA).body(BodyInserters.fromMultipartData(body.build())).exchange();
    }

    @Test
    @DisplayName("D-406: the owner puts up to six pictures on a vehicle of the point; they are stored, served and listed; another owner cannot touch them")
    void vehiclePictures() {
        String owner = token(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        String stranger = token(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        approve(openPoint(owner, "Relais images flotte").get("id"));
        approve(openPoint(stranger, "Relais voisin flotte").get("id"));
        String id = register(owner, "IM-" + ThreadLocalRandom.current().nextInt(1000, 9999) + "-IT").get("id").toString();

        // refused: not an image (415), another owner (404), a visitor (401)
        addPicture(owner, id, "%PDF-1.4 hello".getBytes(), "x.pdf", MediaType.APPLICATION_PDF).expectStatus().isEqualTo(415);
        addPicture(stranger, id, JPEG, "a.jpg", MediaType.IMAGE_JPEG).expectStatus().isNotFound();
        web.post().uri(FLEET + "/vehicles/" + id + "/photos").contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(new MultipartBodyBuilder().build())).exchange().expectStatus().isUnauthorized();

        String first = null;
        for (int i = 1; i <= 6; i++) {
            Map<String, Object> v = addPicture(owner, id, JPEG, "p" + i + ".jpg", MediaType.IMAGE_JPEG).expectStatus().isOk()
                    .expectBody(MAP).returnResult().getResponseBody();
            assertThat((List<?>) v.get("photoUrls")).hasSize(i);
            if (first == null) first = ((List<?>) v.get("photoUrls")).get(0).toString();
        }
        addPicture(owner, id, JPEG, "p7.jpg", MediaType.IMAGE_JPEG).expectStatus().isBadRequest();

        // listed on the vehicle, kept in the database, and the file is served without a token
        List<Map<String, Object>> mine = web.get().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(owner)).exchange()
                .expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(mine).filteredOn(v -> id.equals(v.get("id"))).singleElement()
                .satisfies(v -> assertThat((List<?>) v.get("photoUrls")).hasSize(6));
        assertThat(String.valueOf(db.sql("SELECT photo_urls FROM tnt_vehicles WHERE id = :id").bind("id", UUID.fromString(id))
                .fetch().one().block(WAIT).get("photo_urls")).split("\n")).hasSize(6);
        web.get().uri("/" + first).exchange().expectStatus().isOk();

        // another owner cannot remove; the owner removes by file name, the file goes, an unknown name is 404
        String name = first.substring(first.lastIndexOf('/') + 1);
        web.delete().uri(FLEET + "/vehicles/" + id + "/photos/" + name).headers(h -> h.setBearerAuth(stranger)).exchange().expectStatus().isNotFound();
        web.delete().uri(FLEET + "/vehicles/" + id + "/photos/" + name).headers(h -> h.setBearerAuth(owner)).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.photoUrls.length()").isEqualTo(5);
        web.delete().uri(FLEET + "/vehicles/" + id + "/photos/" + name).headers(h -> h.setBearerAuth(owner)).exchange().expectStatus().isNotFound();
        web.get().uri("/" + first).exchange().expectStatus().isNotFound();

        // the pictures survive a change of state of the vehicle
        web.post().uri(FLEET + "/vehicles/" + id + "/retire").headers(h -> h.setBearerAuth(owner)).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.photoUrls.length()").isEqualTo(5);
    }

    @Test
    @DisplayName("an approved courier takes the wheel; an unapproved one is refused; a driven vehicle cannot be retired until released")
    void driverAndStates() {
        String owner = token(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        approve(openPoint(owner, "Relais conducteur").get("id"));
        String id = register(owner, "CC-" + ThreadLocalRandom.current().nextInt(1000, 9999) + "-IT").get("id").toString();
        String courier = approvedCourier();

        web.post().uri(FLEET + "/vehicles/" + id + "/driver").headers(h -> h.setBearerAuth(owner))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("driverId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isEqualTo(422).expectBody().jsonPath("$.code").isEqualTo("DRIVER_NOT_ELIGIBLE");

        web.post().uri(FLEET + "/vehicles/" + id + "/driver").headers(h -> h.setBearerAuth(owner))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("driverId", courier)).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("ASSIGNED").jsonPath("$.assignedDelivererId").isEqualTo(courier);

        web.post().uri(FLEET + "/vehicles/" + id + "/retire").headers(h -> h.setBearerAuth(owner)).exchange()
                .expectStatus().isEqualTo(409).expectBody().jsonPath("$.code").isEqualTo("VEHICLE_STATE");

        web.post().uri(FLEET + "/vehicles/" + id + "/driver/release").headers(h -> h.setBearerAuth(owner)).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.status").isEqualTo("AVAILABLE");
        web.post().uri(FLEET + "/vehicles/" + id + "/maintenance").headers(h -> h.setBearerAuth(owner))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("maintenanceType", "CORRECTIVE", "reason", "Pneu"))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.status").isEqualTo("IN_MAINTENANCE");
        web.post().uri(FLEET + "/vehicles/" + id + "/maintenance/complete").headers(h -> h.setBearerAuth(owner)).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.status").isEqualTo("AVAILABLE");
        web.post().uri(FLEET + "/vehicles/" + id + "/retire").headers(h -> h.setBearerAuth(owner)).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.status").isEqualTo("RETIRED");
    }

    @Test
    @DisplayName("D-228: /api/announcements/mine answers for the token's user only (a fresh account has none)")
    void announcementsMineIsTheCallers() {
        String stranger = token(UUID.randomUUID(), null, null);
        web.get().uri("/api/announcements/mine").headers(h -> h.setBearerAuth(stranger)).exchange()
                .expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody().forEach(a -> { throw new AssertionError("unexpected " + a); });
        web.get().uri("/api/announcements/mine").exchange().expectStatus().isUnauthorized();
    }
}
