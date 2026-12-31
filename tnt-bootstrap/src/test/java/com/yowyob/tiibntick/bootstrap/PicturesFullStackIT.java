package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.common.vo.Address;
import com.yowyob.tiibntick.common.vo.GeoCoordinates;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AddressUseCase;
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
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.web.reactive.function.BodyInserters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * D-403 — every object has its pictures, replayed end to end on the real application: a relay point holds six pictures
 * (storefront and shop photos included; the seventh is refused), they come with the public "find a relay point" search
 * that visitors use, and the owner can remove one; an agency vehicle holds six picture addresses, set by a member of
 * the agency only, stored and read back from the database.
 *
 * <p>Runs against the l7 containers, like {@link RelayDepositRetrievalFullStackIT}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "PT60S")
@EnabledIfEnvironmentVariable(named = "TNT_IT_KAFKA_BOOTSTRAP", matches = ".+")
@DisplayName("Pictures of a relay point and of an agency vehicle (D-403)")
class PicturesFullStackIT {

    private static final UUID SYSTEM = PlatformTenant.id();
    private static final Map<String, Jwt> TOKENS = new ConcurrentHashMap<>();
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {};
    private static final Duration WAIT = Duration.ofSeconds(15);
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1};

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
        registry.add("TNT_PLATFORM_TENANT_ID", SYSTEM::toString);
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
    @Autowired WebTestClient web;
    @Autowired DatabaseClient db;
    @Autowired(required = false) com.yowyob.tiibntick.core.media.port.outbound.IObjectStorageClient minio;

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

    private static String token(UUID subject, UUID org) {
        String value = "it-" + UUID.randomUUID();
        Jwt.Builder jwt = Jwt.withTokenValue(value).header("alg", "none").subject(subject.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .claim("tid", SYSTEM.toString()).claim("permissions", List.of("announcement:create"));
        if (org != null) jwt.claim("oid", org.toString());
        TOKENS.put(value, jwt.build());
        return value;
    }

    private Map<String, Object> row(String sql, UUID id) {
        return db.sql(sql).bind("id", id).fetch().one().block(WAIT);
    }

    private void verifiedIdentity(UUID user) {
        db.sql("INSERT INTO tnt_actor.tnt_user (user_id, first_seen_at, first_seen_tenant_id, last_seen_at, status_since, "
                        + "identity_kyc_status, identity_verified_at, created_at, updated_at) "
                        + "VALUES (:u, now(), :t, now(), now(), 'VERIFIED', now(), now(), now()) "
                        + "ON CONFLICT (user_id) DO UPDATE SET identity_kyc_status = 'VERIFIED', identity_verified_at = now()")
                .bind("u", user).bind("t", SYSTEM).fetch().rowsUpdated().block(WAIT);
    }

    private static MultipartBodyBuilder picture() {
        MultipartBodyBuilder body = new MultipartBodyBuilder();
        body.part("file", new ByteArrayResource(JPEG) {
            @Override public String getFilename() { return "p.jpg"; }
        }).contentType(MediaType.IMAGE_JPEG);
        return body;
    }

    private static MultipartBodyBuilder notAnImage() {
        MultipartBodyBuilder body = new MultipartBodyBuilder();
        body.part("file", new ByteArrayResource("%PDF-1.4 hello".getBytes()) {
            @Override public String getFilename() { return "x.pdf"; }
        }).contentType(MediaType.APPLICATION_PDF);
        return body;
    }

    private WebTestClient.ResponseSpec upload(String token, UUID hub, String kind) {
        return web.post().uri("/api/v1/gofp/files/relay-points/{id}/" + kind, hub)
                .headers(h -> h.setBearerAuth(token)).contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(picture().build())).exchange();
    }

    @Test
    @DisplayName("a relay point holds six pictures, the seventh is refused; visitors see them in the search; the owner removes one")
    void relayPointPictures() {
        UUID owner = UUID.randomUUID();
        String ownerToken = token(owner, null);
        verifiedIdentity(owner);
        web.post().uri("/api/v1/gofp/freelancer-profiles").headers(h -> h.setBearerAuth(ownerToken))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("coreFreelancerId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated();
        Map<String, Object> created = web.post().uri("/api/addresses").headers(h -> h.setBearerAuth(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("address", Map.of("street", "Rue Images", "city", "Douala", "country", "CM",
                        "coordinates", Map.of("latitude", lat, "longitude", lon))))
                .exchange().expectStatus().is2xxSuccessful().expectBody(MAP).returnResult().getResponseBody();
        String name = "Relais images IT " + UUID.randomUUID();
        Map<String, Object> rp = web.put().uri("/api/v1/gofp/relay-point-profiles/mine")
                .headers(h -> h.setBearerAuth(ownerToken)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", name, "physicalAccessAddressId", String.valueOf(created.get("id")), "parcelCapacity", 3))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        UUID hub = UUID.fromString(String.valueOf(row("SELECT core_relay_point_id FROM gofp_relay_points WHERE id = :id",
                UUID.fromString(String.valueOf(rp.get("id")))).get("core_relay_point_id")));

        // a stranger cannot add a picture; a visitor neither
        String stranger = token(UUID.randomUUID(), null);
        upload(stranger, hub, "photos").expectStatus().isForbidden();
        web.post().uri("/api/v1/gofp/files/relay-points/{id}/photos", hub).contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(picture().build())).exchange().expectStatus().isUnauthorized();

        // a file that is not an image never gets stored
        web.post().uri("/api/v1/gofp/files/relay-points/{id}/photos", hub).headers(h -> h.setBearerAuth(ownerToken))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(notAnImage().build())).exchange().expectStatus().isEqualTo(415);
        // the storefront and the shop photo count among the six: four more are accepted, the next one is refused
        upload(ownerToken, hub, "storefront-photo").expectStatus().isOk();
        upload(ownerToken, hub, "shop-photo").expectStatus().isOk();
        for (int i = 0; i < 4; i++) {
            upload(ownerToken, hub, "photos").expectStatus().isOk();
        }
        upload(ownerToken, hub, "photos").expectStatus().isBadRequest();

        // the owner reads six pictures
        web.get().uri("/api/v1/gofp/relay-point-profiles/mine/visuals").headers(h -> h.setBearerAuth(ownerToken))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.photoUrls.length()").isEqualTo(6);

        // a visitor's search carries the six pictures, and the files are served without a token
        List<String> urls = web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat={la}&lon={lo}&radiusKm=2&limit=50", lat, lon)
                .header("X-Forwarded-For", "198.51.100." + ThreadLocalRandom.current().nextInt(1, 250))
                .exchange().expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<Map<String, Object>>>() {}).returnResult().getResponseBody()
                .stream().map(n -> (Map<String, Object>) n.get("relayPoint"))
                .filter(v -> name.equals(v.get("name"))).findFirst().map(v -> (List<String>) v.get("photoUrls")).orElseThrow();
        assertThat(urls).hasSize(6);
        web.get().uri("/" + urls.get(2)).exchange().expectStatus().isOk()
                .expectHeader().contentType(MediaType.IMAGE_JPEG);
        // D-404: with a real object store behind (TNT_IT_MINIO set), the pictures are in its bucket, not on the disk
        boolean objectStore = System.getenv("TNT_IT_MINIO") != null;
        if (objectStore) {
            for (String u : urls) {
                assertThat(minio.exists("tnt-gofp-images", u.substring(u.lastIndexOf('/') + 1)).block(WAIT))
                        .as("in the bucket: " + u).isTrue();
                assertThat(java.nio.file.Files.exists(java.nio.file.Paths.get(u))).as("not on disk: " + u).isFalse();
            }
        }

        // the owner removes one by its file name; a name that is not the point's is a 404
        String gone = urls.get(5).substring(urls.get(5).lastIndexOf('/') + 1);
        web.delete().uri("/api/v1/gofp/files/relay-points/{id}/photos/{n}", hub, gone).headers(h -> h.setBearerAuth(ownerToken))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.photoUrls.length()").isEqualTo(5);
        web.delete().uri("/api/v1/gofp/files/relay-points/{id}/photos/{n}", hub, gone).headers(h -> h.setBearerAuth(ownerToken))
                .exchange().expectStatus().isNotFound();
        web.get().uri("/" + urls.get(5)).exchange().expectStatus().isNotFound();
        if (objectStore) {
            assertThat(minio.exists("tnt-gofp-images", gone).block(WAIT)).as("removed from the bucket").isFalse();
        }
        // …and clears what the test stored on disk
        for (String u : urls.subList(0, 5)) {
            web.delete().uri("/api/v1/gofp/files/relay-points/{id}/photos/{n}", hub, u.substring(u.lastIndexOf('/') + 1))
                    .headers(h -> h.setBearerAuth(ownerToken)).exchange().expectStatus().isOk();
            if (objectStore) {
                assertThat(minio.exists("tnt-gofp-images", u.substring(u.lastIndexOf('/') + 1)).block(WAIT)).isFalse();
            }
        }
    }

    @Test
    @DisplayName("an agency vehicle holds six picture addresses, set by a member of the agency only")
    void agencyVehiclePictures() {
        UUID agency = UUID.randomUUID(), org = UUID.randomUUID();
        db.sql("INSERT INTO agency_org.agencies (id, tenant_id, name, agency_code, type, status, registration_number, "
                        + "addr_city, addr_country, contact_email, contact_phone, kernel_organization_id) VALUES (:i, :t, 'A', :c, "
                        + "'CITY_AGENCY', 'ACTIVE', 'RC', 'Douala', 'CM', 'a@example.org', '+237600000009', :o)")
                .bind("i", agency).bind("t", SYSTEM).bind("c", "AG-" + agency.toString().substring(0, 8)).bind("o", org)
                .fetch().rowsUpdated().block(WAIT);
        String member = token(UUID.randomUUID(), org);
        String outsider = token(UUID.randomUUID(), UUID.randomUUID());
        String base = "/api/v1/tenants/" + SYSTEM + "/agency-registry";

        Map<String, Object> added = web.post().uri(base + "/agencies/" + agency + "/vehicles").headers(h -> h.setBearerAuth(member))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("licensePlate", "IT-" + ThreadLocalRandom.current().nextInt(100_000, 999_999), "brand", "Yamaha",
                        "model", "YBR", "year", 2022, "vehicleType", "MOTORCYCLE", "coreVehicleId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        @SuppressWarnings("unchecked") Map<String, Object> vehicle = (Map<String, Object>) added.get("data");
        UUID id = UUID.fromString(String.valueOf(vehicle.get("id")));
        assertThat((List<?>) vehicle.get("photoUrls")).isEmpty();

        List<String> six = List.of("https://media.example/a.jpg", "https://media.example/b.jpg", "uploads/images/c.png",
                "https://media.example/d.jpg", "https://media.example/e.jpg", "https://media.example/f.jpg");
        web.put().uri(base + "/vehicles/" + id + "/photos").headers(h -> h.setBearerAuth(outsider))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("photoUrls", six)).exchange().expectStatus().isForbidden();
        web.put().uri(base + "/vehicles/" + id + "/photos").headers(h -> h.setBearerAuth(member))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("photoUrls", six)).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.data.photoUrls.length()").isEqualTo(6);
        // stored in the database, read back by the fleet list
        assertThat(String.valueOf(row("SELECT photo_urls FROM agency_fleet.vehicles WHERE id = :id", id).get("photo_urls")))
                .isEqualTo(String.join("\n", six));
        web.get().uri(base + "/agencies/" + agency + "/vehicles").headers(h -> h.setBearerAuth(member)).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.data[0].photoUrls[2]").isEqualTo("uploads/images/c.png");
        // seven, a script address and a data URL are refused; nothing changes
        web.put().uri(base + "/vehicles/" + id + "/photos").headers(h -> h.setBearerAuth(member))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("photoUrls", List.of("1", "2", "3", "4", "5", "6", "7"))).exchange().expectStatus().isEqualTo(422);
        web.put().uri(base + "/vehicles/" + id + "/photos").headers(h -> h.setBearerAuth(member))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("photoUrls", List.of("javascript:alert(1)")))
                .exchange().expectStatus().isEqualTo(422);
        assertThat(String.valueOf(row("SELECT photo_urls FROM agency_fleet.vehicles WHERE id = :id", id).get("photo_urls")))
                .isEqualTo(String.join("\n", six));
        // an empty list clears them
        web.put().uri(base + "/vehicles/" + id + "/photos").headers(h -> h.setBearerAuth(member))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("photoUrls", List.of())).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.data.photoUrls.length()").isEqualTo(0);
        // updating a vehicle that already exists must UPDATE its row (it used to INSERT it again: duplicate key, 500)
        web.patch().uri(base + "/vehicles/" + id + "/retire").headers(h -> h.setBearerAuth(member)).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.data.status").isEqualTo("RETIRED");
        assertThat(String.valueOf(row("SELECT status FROM agency_fleet.vehicles WHERE id = :id", id).get("status"))).isEqualTo("RETIRED");
    }
}
