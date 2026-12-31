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
 * What the courier and the client see of the offers made on an announcement (D-407), replayed on the real application:
 * the first offer moves the announcement to IN_NEGOTIATION (it stays open to other couriers and visible to the client),
 * a courier finds the announcements he answered with his own answer (his price, its state) and never the price of
 * another courier, and the client reads every offer of his announcement. The bodies the apps receive are written to
 * {@code TNT_IT_FIXTURES_OUT} when that variable is set, so that a browser test can replay the real wire format.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "PT60S")
@EnabledIfEnvironmentVariable(named = "TNT_IT_KAFKA_BOOTSTRAP", matches = ".+")
@DisplayName("Offers on an announcement, followed by the courier and the client (D-407)")
class AnnouncementOffersFullStackIT {

    private static final UUID SYSTEM = PlatformTenant.id();
    /** The platform administrator of this class (read once at start-up from the allow-list). */
    private static final UUID ADMIN = UUID.randomUUID();
    private static final Map<String, Jwt> TOKENS = new ConcurrentHashMap<>();
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST = new ParameterizedTypeReference<>() {};
    private static final Duration WAIT = Duration.ofSeconds(15);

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

    private static String token(UUID subject) {
        String value = "it-" + UUID.randomUUID();
        TOKENS.put(value, Jwt.withTokenValue(value).header("alg", "none").subject(subject.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .claim("tid", SYSTEM.toString()).claim("permissions", APP_USER).build());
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

    /** The same subject with the permissions the role really carries in the Core (the enum is the source of truth). */
    private static String roleToken(UUID subject, com.yowyob.tiibntick.core.roles.domain.model.TntRole role) {
        String value = "it-role-" + UUID.randomUUID();
        java.util.Set<String> perms = new java.util.LinkedHashSet<>(APP_USER);
        perms.addAll(role.defaultPermissions());
        TOKENS.put(value, Jwt.withTokenValue(value).header("alg", "none").subject(subject.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .claim("tid", SYSTEM.toString()).claim("permissions", List.copyOf(perms)).build());
        return value;
    }

    private Account account() {
        UUID user = UUID.randomUUID();
        return new Account(user, token(user));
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

    @Test
    @DisplayName("the first offer opens the negotiation; each courier sees only his own offer; the client sees all of them")
    @SuppressWarnings("unchecked")
    void offersAreFollowedByBothSides() {
        Account owner = account();
        client(owner);
        Account a = account();
        Account b = account();
        verifiedIdentity(a);
        verifiedIdentity(b);
        UUID profileA = courier(a);
        UUID profileB = courier(b);
        UUID announcement = quote(owner, "Colis devis IT D-407");

        // before any offer: open to the couriers, nothing answered yet
        assertThat(answered(a, profileA)).noneMatch(x -> announcement.toString().equals(String.valueOf(x.get("id"))));

        offer(a, profileA, announcement, "2500");
        offer(b, profileB, announcement, "1500");

        // the announcement stays open to the couriers and is no longer merely PUBLISHED
        List<Map<String, Object>> open = web.get().uri("/api/announcements").headers(h -> h.setBearerAuth(b.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(mine(open, announcement).get("status")).isEqualTo("IN_NEGOTIATION");
        dump("available", open);

        // courier A sees HIS offer (2500, SENT), never the 1500 of courier B
        List<Map<String, Object>> listA = answered(a, profileA);
        Map<String, Object> seenByA = mine(listA, announcement);
        Map<String, Object> myA = (Map<String, Object>) seenByA.get("myResponse");
        assertThat(myA).isNotNull();
        assertThat(new java.math.BigDecimal(String.valueOf(myA.get("proposedPrice")))).isEqualByComparingTo("2500");
        assertThat(myA.get("status")).isEqualTo("SENT");
        assertThat(myA.get("currency")).isEqualTo("XAF");
        assertThat(String.valueOf(seenByA)).doesNotContain("1500");
        // answering is not being chosen: no phone, no exact street (the masked view of the open list)
        assertThat(seenByA).doesNotContainKeys("recipientPhone", "recipientEmail", "shipperPhone", "shipperEmail");
        assertThat(String.valueOf(seenByA)).doesNotContain("Rue de la Joie");
        dump("subscriptions-a", listA);

        List<Map<String, Object>> listB = answered(b, profileB);
        Map<String, Object> myB = (Map<String, Object>) mine(listB, announcement).get("myResponse");
        assertThat(new java.math.BigDecimal(String.valueOf(myB.get("proposedPrice")))).isEqualByComparingTo("1500");
        assertThat(String.valueOf(mine(listB, announcement))).doesNotContain("2500");

        // a courier who answered nothing sees nothing
        Account c = account();
        verifiedIdentity(c);
        UUID profileC = courier(c);
        assertThat(answered(c, profileC)).isEmpty();

        // the client follows the same announcement and reads both offers
        List<Map<String, Object>> clientList = web.get().uri("/api/announcements/mine").headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(mine(clientList, announcement).get("status")).isEqualTo("IN_NEGOTIATION");
        dump("client-announcements", clientList);
        List<Map<String, Object>> offers = web.get().uri("/api/announcements/" + announcement + "/subscriptions")
                .headers(h -> h.setBearerAuth(owner.token())).exchange().expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(offers).hasSize(2);
        dump("client-subscriptions", offers);

        // the client chooses courier A: exploratory step, the outcome is recorded
        UUID offerOfA = UUID.fromString(String.valueOf(offers.stream()
                .filter(o -> profileA.toString().equals(String.valueOf(o.get("freelancerId")))).findFirst().orElseThrow().get("subscriptionId")));
        EntityExchangeResult<byte[]> assigned = web.post().uri("/api/announcements/" + announcement + "/assign")
                .headers(h -> h.setBearerAuth(owner.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("responseId", offerOfA.toString())).exchange().expectBody().returnResult();
        assertThat(assigned.getStatus().value()).isEqualTo(200);
        dump("assign-result", Map.of("status", assigned.getStatus().value(),
                "body", new String(assigned.getResponseBody() == null ? new byte[0] : assigned.getResponseBody(), StandardCharsets.UTF_8)));
        Map<String, Object> afterA = mine(answered(a, profileA), announcement);
        Map<String, Object> afterB = mine(answered(b, profileB), announcement);
        assertThat(((Map<String, Object>) afterA.get("myResponse")).get("status")).isEqualTo("ACCEPTED");
        assertThat(((Map<String, Object>) afterB.get("myResponse")).get("status")).isEqualTo("REJECTED");
        assertThat(afterA.get("assignedFreelancerId")).isEqualTo(profileA.toString());
        // the chosen courier now sees the parcel in full; the courier who lost sees neither the winner's contact nor the phones
        assertThat(afterA.get("recipientPhone")).isEqualTo("+237677000001");
        assertThat(String.valueOf(((Map<String, Object>) afterA.get("pickupAddress")).get("address"))).contains("Rue de la Joie");
        assertThat(afterB).doesNotContainKeys("recipientPhone", "assignedFreelancerEmail", "assignedFreelancerPhone");
        assertThat(String.valueOf(afterB.get("pickupAddress"))).doesNotContain("Rue de la Joie");
        // D-408: the delivery now exists; each side opens a dispute from the app (several modules answer for relay ownership:
        // opening must not need a single bean). The courier faces the platform, the client faces the courier of the delivery.
        UUID deliveryId = UUID.fromString(String.valueOf(afterA.get("deliveryId")));
        String actorA = actorOf("/api/v1/freelancers/me", a);
        String actorOwner = actorOf("/api/v1/clients/me", owner);
        Map<String, Object> clientDispute = new java.util.LinkedHashMap<>(Map.of(
                "cause", "PACKAGE_DAMAGED", "category", "MISSION_GO", "priority", "NORMAL",
                "claimantId", actorOwner, "claimantType", "CLIENT",
                "respondentId", actorA, "respondentType", "FREELANCER",
                "missionId", deliveryId.toString(), "description", "Colis abîmé"));
        web.post().uri("/api/v1/disputes").headers(h -> h.setBearerAuth(roleToken(owner.user(), com.yowyob.tiibntick.core.roles.domain.model.TntRole.CLIENT))).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(clientDispute).exchange().expectStatus().isCreated();
        // Go "Contacts": a contact saved by the client must be listed afterwards (the id is assigned by the app: a missing
        // new-entity flag turned the INSERT into an UPDATE touching no row, so the 201 was a lie).
        String clientToken = roleToken(owner.user(), com.yowyob.tiibntick.core.roles.domain.model.TntRole.CLIENT);
        web.post().uri("/api/v1/contacts").headers(h -> h.setBearerAuth(clientToken)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("userId", owner.user().toString(), "firstName", "Joseph", "lastName", "Mbarga",
                        "email", "joseph@example.org", "phone", "677001122"))
                .exchange().expectStatus().isCreated();
        web.get().uri("/api/v1/contacts/user/" + owner.user()).headers(h -> h.setBearerAuth(clientToken)).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.length()").isEqualTo(1).jsonPath("$[0].lastName").isEqualTo("Mbarga");
        Map<String, Object> courierDispute = new java.util.LinkedHashMap<>(Map.of(
                "cause", "OTHER", "category", "FREELANCER_CLAIM", "priority", "NORMAL",
                "claimantId", actorA, "claimantType", "FREELANCER",
                "respondentId", SYSTEM.toString(), "respondentType", "PLATFORM",
                "missionId", deliveryId.toString(), "description", "Supplément refusé"));
        web.post().uri("/api/v1/disputes").headers(h -> h.setBearerAuth(roleToken(a.user(), com.yowyob.tiibntick.core.roles.domain.model.TntRole.FREELANCER))).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(courierDispute).exchange().expectStatus().isEqualTo(409); // one open dispute per parcel: the second party joins the open one
        // D-408: nothing to declare before a courier is chosen — an announcement still in negotiation has no delivery
        UUID noDelivery = quote(owner, "Colis sans livreur");
        int clientBefore = web.post().uri("/api/v1/disputes").headers(h -> h.setBearerAuth(roleToken(owner.user(), com.yowyob.tiibntick.core.roles.domain.model.TntRole.CLIENT)))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("cause", "PACKAGE_DAMAGED", "category", "MISSION_GO", "priority", "NORMAL",
                        "claimantId", actorOwner, "claimantType", "CLIENT", "respondentId", actorA, "respondentType", "FREELANCER",
                        "missionId", noDelivery.toString(), "description", "Avant livraison"))
                .exchange().expectBody().returnResult().getStatus().value();
        int courierBefore = web.post().uri("/api/v1/incidents").headers(h -> h.setBearerAuth(roleToken(b.user(), com.yowyob.tiibntick.core.roles.domain.model.TntRole.FREELANCER)))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("tenantId", SYSTEM.toString(), "missionId", noDelivery.toString(),
                        "platform", "FREELANCER", "type", "DRIVER_GPS_LOSS", "description", "Avant livraison",
                        "reportedByActorId", actorOf("/api/v1/freelancers/me", b), "reportedByRole", "FREELANCER_DRIVER"))
                .exchange().expectBody().returnResult().getStatus().value();
        int courierAssigned = web.post().uri("/api/v1/incidents").headers(h -> h.setBearerAuth(roleToken(a.user(), com.yowyob.tiibntick.core.roles.domain.model.TntRole.FREELANCER)))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("tenantId", SYSTEM.toString(), "missionId", deliveryId.toString(),
                        "platform", "FREELANCER", "type", "DRIVER_GPS_LOSS", "description", "Livraison assignée, pas encore commencée",
                        "reportedByActorId", actorA, "reportedByRole", "FREELANCER_DRIVER"))
                .exchange().expectBody().returnResult().getStatus().value();
        // decided D-408: as soon as the client has chosen the courier, not before
        assertThat(clientBefore).as("dispute on an announcement that has no delivery yet").isEqualTo(403);
        assertThat(courierBefore).as("incident by a courier on an announcement that has no delivery").isEqualTo(403);
        assertThat(courierAssigned).as("incident by the chosen courier on the assigned delivery").isEqualTo(201);
        dump("dispute-incident-rules", Map.of("clientDisputeWithoutDelivery", clientBefore, "courierIncidentWithoutDelivery", courierBefore,
                "courierIncidentAtAssigned", courierAssigned));
        dump("subscriptions-a-after", answered(a, profileA));
        dump("subscriptions-b-after", answered(b, profileB));
        dump("profiles", Map.of("a", profileA.toString(), "b", profileB.toString(), "tenant", SYSTEM.toString(),
                "userA", a.user().toString(), "announcement", announcement.toString()));
    }

    /** The business actor id of the account's profile, as the apps send it (the dispute claimant is the actor, not the profile). */
    @SuppressWarnings("unchecked")
    private String actorOf(String meUri, Account who) {
        Map<String, Object> body = web.get().uri(meUri).headers(h -> h.setBearerAuth(who.token())).exchange()
                .expectStatus().isOk().expectBody(new ParameterizedTypeReference<Map<String, Object>>() { }).returnResult().getResponseBody();
        return String.valueOf(((Map<String, Object>) body.get("data")).get("actorId"));
    }
}
