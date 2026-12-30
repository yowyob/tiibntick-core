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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Braun's answer of 2026-11-30 (decisions D-189 to D-192), replayed end to end on the real application: the relay
 * deposit (defects A and C), the relay retrieval (defect B), the volume filter of the matching and the
 * {@code AT_RELAY_POINT} alias — through the same HTTP routes the BFF calls, with accounts <strong>outside the system
 * tenant</strong>. Real security chains, real Go-Freelancer, delivery-core, geo-core and inventory-core services on
 * PostgreSQL; only the signature check of the Kernel token is replaced, and the Kernel URL points to a dead local port,
 * so that no call can reach the production Kernel.
 *
 * <p>Runs against the l7 containers, like {@link MobileBffFeedbackFullStackIT}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "PT60S")
@EnabledIfEnvironmentVariable(named = "TNT_IT_KAFKA_BOOTSTRAP", matches = ".+")
@DisplayName("Relay deposit and retrieval (D-189, D-190), volume filter (D-191), AT_RELAY_POINT alias (D-192)")
class RelayDepositRetrievalFullStackIT {

    private static final UUID SYSTEM = PlatformTenant.id();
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
        // six scenarios share this one context: the default of 10 connections per factory is too tight for the
        // Kafka consumers and the requests running at once (acquisition timeout of 5 s)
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
    @Autowired AddressUseCase addresses;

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

    /** The permissions a Kernel token of an ordinary app user carries for the routes of this scenario. */
    private static final List<String> APP_USER = List.of("announcement:create", "announcement:respond",
            "announcement:elect", "announcement:update", "delivery:confirm", "mission:start", "mission:complete");

    private static String token(UUID subject, UUID tid) {
        String value = "it-" + UUID.randomUUID();
        TOKENS.put(value, Jwt.withTokenValue(value).header("alg", "none").subject(subject.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .claim("tid", tid.toString()).claim("permissions", APP_USER).build());
        return value;
    }

    private Map<String, Object> row(String sql, UUID id) {
        return db.sql(sql).bind("id", id).fetch().one().block(WAIT);
    }

    private long count(String sql, UUID id) {
        return ((Number) db.sql(sql).bind("id", id).fetch().one().block(WAIT).values().iterator().next()).longValue();
    }

    private String deliveryStatus(UUID deliveryId) {
        return String.valueOf(row("SELECT status FROM tnt_deliveries WHERE id = :id", deliveryId).get("status"));
    }

    private String occupancy(UUID hub) {
        Map<String, Object> h = row("SELECT current_occupancy, capacity_slots FROM tnt_geography.relay_hubs WHERE id = :id", hub);
        return h.get("current_occupancy") + "/" + h.get("capacity_slots");
    }

    private long hubEntries(UUID hub) {
        return count("SELECT count(*) FROM tnt_hub_package_entries WHERE hub_id = :id", hub);
    }

    // ── actors, through the routes the BFF calls ──────────────────────────────────────────────

    /** A user with an account in the unique tenant. */
    private record Account(UUID user, UUID tenant, String token) {
    }

    /**
     * The tenant of this test's accounts: the unique tenant, where every account and every space sit (D-211).
     */
    private final UUID appTenant = SYSTEM;

    private Account account() {
        UUID user = UUID.randomUUID();
        return new Account(user, appTenant, token(user, appTenant));
    }

    /**
     * Relay operations ask for a verified identity by default (D-262): the operator of the counter is a person whose
     * identity the administration has verified.
     */
    private void verifiedIdentity(Account person) {
        db.sql("INSERT INTO tnt_actor.tnt_user (user_id, first_seen_at, first_seen_tenant_id, last_seen_at, status_since, "
                        + "identity_kyc_status, identity_verified_at, created_at, updated_at) "
                        + "VALUES (:u, now(), :t, now(), now(), 'VERIFIED', now(), now(), now()) "
                        + "ON CONFLICT (user_id) DO UPDATE SET identity_kyc_status = 'VERIFIED', identity_verified_at = now()")
                .bind("u", person.user()).bind("t", person.tenant()).fetch().rowsUpdated().block(WAIT);
    }

    /** A relay point of {@code capacity} parcels; returns {relay id the clients send, hub id}. */
    private UUID[] relay(Account owner, int capacity) {
        verifiedIdentity(owner);
        web.post().uri("/api/v1/gofp/freelancer-profiles").headers(h -> h.setBearerAuth(owner.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("coreFreelancerId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated();
        // the address of the relay is the owner's own (created in his tenant, like the app does)
        Map<String, Object> created = web.post().uri("/api/addresses").headers(h -> h.setBearerAuth(owner.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(addressDto("Rue Joss"))
                .exchange().expectStatus().is2xxSuccessful().expectBody(MAP).returnResult().getResponseBody();
        UUID address = UUID.fromString(String.valueOf(created.get("id")));
        Map<String, Object> rp = web.put().uri("/api/v1/gofp/relay-point-profiles/mine")
                .headers(h -> h.setBearerAuth(owner.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Relais IT C-61 " + UUID.randomUUID(),
                        "physicalAccessAddressId", address.toString(), "parcelCapacity", capacity))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        assertThat(rp.get("status")).isEqualTo("APPROVED");
        // the sender and the courier name the relay by its core hub id (accepted by both the need and the deposit),
        // read back once the hub is provisioned
        UUID hub = UUID.fromString(String.valueOf(row("SELECT core_relay_point_id FROM gofp_relay_points WHERE id = :id",
                UUID.fromString(rp.get("id").toString())).get("core_relay_point_id")));
        assertThat(row("SELECT capacity_slots FROM tnt_geography.relay_hubs WHERE id = :id", hub).get("capacity_slots"))
                .isEqualTo(capacity);
        return new UUID[] {hub, hub};
    }

    /**
     * A courier registered like the app does it: profile, then a vehicle with a load in kg and <strong>no trunk
     * dimensions</strong>; available near the pickup.
     */
    private UUID courier(Account courier, Map<String, Object> extraVehicle) {
        // the app's path (D-181): freelancer profile in actor-core, then the projection filter of any gofp route
        web.post().uri("/api/v1/freelancers").headers(h -> h.setBearerAuth(courier.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("serviceZoneIds", List.of()))
                .exchange().expectStatus().isCreated();
        Map<String, Object> vehicle = new HashMap<>(Map.of("vehicleType", "moto",
                "plateNumber", "IT " + ThreadLocalRandom.current().nextInt(100_000, 999_999), "maxCapacityKg", 40));
        vehicle.putAll(extraVehicle);
        web.put().uri("/api/v1/gofp/freelancer-profiles/me/vehicle").headers(h -> h.setBearerAuth(courier.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(vehicle)
                .exchange().expectStatus().isOk();
        web.put().uri("/api/v1/gofp/freelancer-profiles/me/availability").headers(h -> h.setBearerAuth(courier.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("status", "available"))
                .exchange().expectStatus().is2xxSuccessful();
        web.put().uri("/api/v1/gofp/freelancer-profiles/me/location").headers(h -> h.setBearerAuth(courier.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("latitude", lat, "longitude", lon))
                .exchange().expectStatus().is2xxSuccessful();
        // the gofp courier the matching proposes (its id, as the candidates name it)
        return UUID.fromString(String.valueOf(db.sql("SELECT id FROM gofp_freelancers WHERE core_user_id = :u")
                .bind("u", courier.user()).fetch().one().block(WAIT).get("id")));
    }

    private Map<String, Object> addressDto(String street) {
        return Map.of("address", Map.of("street", street, "city", "Douala", "country", "CM",
                "coordinates", Map.of("latitude", lat, "longitude", lon)));
    }

    /** A delivery need to the relay point, with a parcel without dimensions. */
    private UUID need(Account sender, UUID relayProfile) {
        Map<String, Object> body = new HashMap<>();
        body.put("title", "Colis IT C-61");
        body.put("paymentMethod", "CASH");
        body.put("pickupAddress", addressDto("Rue de la Joie"));
        body.put("deliveryAddress", addressDto("Rue de la Joie"));
        body.put("packet", Map.of("weight", 1.0, "description", "Livres"));
        body.put("targetRelayPointId", relayProfile.toString());
        body.put("recipientFirstName", "Marie");
        body.put("recipientPhone", "+237677000001");
        Map<String, Object> created = web.post().uri("/api/delivery-needs").headers(h -> h.setBearerAuth(sender.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body)
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        return UUID.fromString(created.get("id").toString());
    }

    private List<Map<String, Object>> candidates(Account sender, UUID need) {
        return web.get().uri("/api/delivery-needs/" + need + "/candidates").headers(h -> h.setBearerAuth(sender.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
    }

    private static boolean proposes(List<Map<String, Object>> candidates, UUID profile) {
        return candidates.stream().anyMatch(c -> profile.toString().equals(String.valueOf(c.get("freelancerId"))));
    }

    /** Invitation by the sender, accepted by the courier; returns the delivery id. */
    private UUID inviteAndAccept(Account sender, UUID need, UUID profile, Account courier) {
        Map<String, Object> inv = web.post().uri("/api/delivery-needs/" + need + "/invite")
                .headers(h -> h.setBearerAuth(sender.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("freelancerId", profile.toString()))
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        Map<String, Object> accepted = web.post().uri("/api/v1/gofp/invitations/" + inv.get("id") + "/accept")
                .headers(h -> h.setBearerAuth(courier.token()))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        return UUID.fromString(accepted.get("deliveryId").toString());
    }

    private Map<String, Object> codes(Account sender, UUID need) {
        return web.get().uri("/api/delivery-needs/" + need + "/handover-codes").headers(h -> h.setBearerAuth(sender.token()))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
    }

    private WebTestClient.ResponseSpec status(Account courier, UUID delivery, Map<String, Object> body) {
        return web.patch().uri("/api/v1/deliveries/" + delivery + "/status").headers(h -> h.setBearerAuth(courier.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange();
    }

    /**
     * D-269: the deposit needs the code held by the counter. The relay owner reads it on the counter route (the courier
     * never does) and the courier types it in the status change.
     */
    private Map<String, Object> depositBody(Account owner, UUID need, UUID relayProfile, UUID hub) {
        EntityExchangeResult<byte[]> raw = web.get().uri("/api/relay-handovers/codes?relayPointId=" + hub + "&packetId=" + need)
                .headers(h -> h.setBearerAuth(owner.token())).exchange().expectBody().returnResult();
        assertThat(raw.getStatus().value()).as("guichet codes: %s", new String(raw.getResponseBody() == null
                ? new byte[0] : raw.getResponseBody(), java.nio.charset.StandardCharsets.UTF_8)).isEqualTo(200);
        Map<String, Object> read = web.get().uri("/api/relay-handovers/codes?relayPointId=" + hub + "&packetId=" + need)
                .headers(h -> h.setBearerAuth(owner.token())).exchange()
                .expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        assertThat(read.get("exitCode")).as("nothing to exit yet").isNull();
        return Map.of("status", "AT_RELAY_HUB", "relayPointId", relayProfile.toString(),
                "confirmationCode", String.valueOf(read.get("depositCode")));
    }

    private WebTestClient.ResponseSpec retrieve(Account owner, UUID deposit, String code) {
        return web.patch().uri("/api/relay-deposits/" + deposit + "/retrieve?otpCode=" + code)
                .headers(h -> h.setBearerAuth(owner.token())).exchange();
    }

    /** One shipment to the relay, picked up and in the courier's hands: {need, delivery, delivery code}. */
    private Object[] shipment(Account sender, UUID relayProfile, Account courier, UUID profile) {
        UUID need = need(sender, relayProfile);
        assertThat(proposes(candidates(sender, need), profile))
                .as("D-191: the courier registered without trunk is proposed").isTrue();
        UUID delivery = inviteAndAccept(sender, need, profile, courier);
        Map<String, Object> c = codes(sender, need);
        status(courier, delivery, Map.of("status", "PICKED_UP", "confirmationCode", c.get("pickupCode")))
                .expectStatus().isOk();
        status(courier, delivery, Map.of("status", "IN_TRANSIT")).expectStatus().isOk();
        assertThat(deliveryStatus(delivery)).isEqualTo("IN_TRANSIT");
        return new Object[] {need, delivery, String.valueOf(c.get("deliveryCode"))};
    }

    private UUID depositIdOf(UUID hub, UUID need) {
        Map<String, Object> e = db.sql("SELECT e.id FROM tnt_hub_package_entries e WHERE e.hub_id = :hub "
                        + "AND e.picked_up_at IS NULL ORDER BY e.deposited_at DESC LIMIT 1")
                .bind("hub", hub).fetch().one().block(WAIT);
        return UUID.fromString(e.get("id").toString());
    }

    // ── scenarios ─────────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("D-351 + D-352: a pure reading creates no code, POST issues it once, and each deposit-code attempt leaves "
            + "an immutable journal line (who, step, outcome) without the code")
    void readWithoutWriteAndAttemptJournal() {
        Account owner = account();
        Account sender = account();
        Account c = account();
        UUID[] relay = relay(owner, 1);
        UUID relayProfile = relay[0];
        UUID hub = relay[1];
        UUID profileC = courier(c, Map.of());
        Object[] ship = shipment(sender, relayProfile, c, profileC);
        UUID need = (UUID) ship[0];
        UUID delivery = (UUID) ship[1];
        String uri = "/api/relay-handovers/codes?relayPointId=" + hub + "&packetId=" + need;

        // pure reading: nothing is created
        Map<String, Object> peek = web.get().uri(uri + "&issue=false").headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        assertThat(peek.get("depositCode")).isNull();
        assertThat(peek.get("issuedNow")).isEqualTo(false);
        assertThat(count("SELECT count(*) FROM gofp_relay_step_codes WHERE delivery_id = :id", delivery)).isZero();

        // explicit issuing: creates it once, the second call is idempotent
        Map<String, Object> issued = web.post().uri(uri).headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        String code = String.valueOf(issued.get("depositCode"));
        assertThat(code).matches("\\d{6}");
        assertThat(issued.get("issuedNow")).isEqualTo(true);
        Map<String, Object> again = web.post().uri(uri).headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        assertThat(again.get("depositCode")).isEqualTo(code);
        assertThat(again.get("issuedNow")).isEqualTo(false);
        assertThat(count("SELECT count(*) FROM gofp_relay_step_codes WHERE delivery_id = :id", delivery)).isEqualTo(1);
        Map<String, Object> reread = web.get().uri(uri + "&issue=false").headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        assertThat(reread.get("depositCode")).isEqualTo(code);

        // the courier types a wrong deposit code, then the right one
        String wrong = "000000".equals(code) ? "111111" : "000000";
        status(c, delivery, Map.of("status", "AT_RELAY_HUB", "relayPointId", relayProfile.toString(),
                "confirmationCode", wrong)).expectStatus().is4xxClientError();
        status(c, delivery, Map.of("status", "AT_RELAY_HUB", "relayPointId", relayProfile.toString(),
                "confirmationCode", code)).expectStatus().isOk();

        var lines = db.sql("SELECT step, outcome, actor_user_id, tenant_id::text AS tenant FROM gofp_handover_attempt_journal "
                        + "WHERE delivery_id = :id AND step = 'RELAY_DEPOSIT' ORDER BY occurred_at").bind("id", delivery).fetch().all()
                .collectList().block(WAIT);
        assertThat(count("SELECT count(*) FROM gofp_handover_attempt_journal WHERE delivery_id = :id AND step = 'PICKUP' "
                + "AND outcome = 'OK'", delivery)).as("the pickup code typed earlier is journaled too").isEqualTo(1);
        assertThat(lines).extracting(l -> l.get("outcome")).containsExactly("WRONG_CODE", "OK");
        assertThat(lines).extracting(l -> l.get("step")).containsOnly("RELAY_DEPOSIT");
        assertThat(lines).extracting(l -> String.valueOf(l.get("actor_user_id"))).containsOnly(c.user().toString());
        assertThat(db.sql("SELECT count(*) AS n FROM gofp_handover_attempt_journal WHERE delivery_id = :id "
                        + "AND row_to_json(gofp_handover_attempt_journal)::text LIKE :c").bind("id", delivery)
                .bind("c", "%" + code + "%").fetch().one().block(WAIT).get("n")).isEqualTo(0L);
    }

    @Test
    @DisplayName("§2.4 + §3.4: relay of capacity 1 holding a parcel → deposit refused 409, delivery still IN_TRANSIT, "
            + "entries 1, occupancy 1/1; place freed by a retrieval at the right code (DELIVERED, −1) → 2nd deposit "
            + "succeeds; a wrong code is a 422 that changes nothing")
    void depositAndRetrievalInTheUniqueTenant() {
        Account owner = account();
        Account sender = account();
        Account c = account();
        Account d = account();
        UUID[] relay = relay(owner, 1);
        UUID relayProfile = relay[0];
        UUID hub = relay[1];
        UUID profileC = courier(c, Map.of());
        UUID profileD = courier(d, Map.of());

        Object[] shipC = shipment(sender, relayProfile, c, profileC);
        Object[] shipD = shipment(sender, relayProfile, d, profileD);
        UUID deliveryC = (UUID) shipC[1];
        UUID deliveryD = (UUID) shipD[1];

        // C deposits: the relay is full
        status(c, deliveryC, depositBody(owner, (UUID) shipC[0], relayProfile, hub))
                .expectStatus().isOk();
        assertThat(deliveryStatus(deliveryC)).isEqualTo("AT_RELAY_HUB");
        assertThat(occupancy(hub)).isEqualTo("1/1");
        assertThat(hubEntries(hub)).isEqualTo(1);

        // D deposits on the full relay: 409, and nothing written (defects A and C)
        status(d, deliveryD, depositBody(owner, (UUID) shipD[0], relayProfile, hub))
                .expectStatus().isEqualTo(409);
        assertThat(deliveryStatus(deliveryD)).as("defect A").isEqualTo("IN_TRANSIT");
        assertThat(hubEntries(hub)).as("defect C").isEqualTo(1);
        assertThat(occupancy(hub)).isEqualTo("1/1");

        // a wrong code on C's parcel: 422 PICKUP_CODE_INVALID, nothing changes
        UUID depositC = depositIdOf(hub, (UUID) shipC[0]);
        retrieve(owner, depositC, "000000".equals(shipC[2]) ? "111111" : "000000").expectStatus().isEqualTo(422)
                .expectBody(MAP).value(b -> assertThat(b.get("code")).isEqualTo("PICKUP_CODE_INVALID"));
        assertThat(deliveryStatus(deliveryC)).isEqualTo("AT_RELAY_HUB");
        assertThat(occupancy(hub)).isEqualTo("1/1");
        assertThat(row("SELECT picked_up_at FROM tnt_hub_package_entries WHERE id = :id", depositC).get("picked_up_at"))
                .isNull();

        // the relay owner hands C's parcel over at the right code (defect B): DELIVERED, entry out, occupancy −1
        retrieve(owner, depositC, (String) shipC[2]).expectStatus().isOk();
        assertThat(deliveryStatus(deliveryC)).isEqualTo("DELIVERED");
        assertThat(row("SELECT picked_up_at FROM tnt_hub_package_entries WHERE id = :id", depositC).get("picked_up_at"))
                .isNotNull();
        assertThat(occupancy(hub)).isEqualTo("0/1");

        // the place is free: D's 2nd deposit succeeds (no INVALID_STATE any more)
        status(d, deliveryD, depositBody(owner, (UUID) shipD[0], relayProfile, hub))
                .expectStatus().isOk();
        assertThat(deliveryStatus(deliveryD)).isEqualTo("AT_RELAY_HUB");
        assertThat(occupancy(hub)).isEqualTo("1/1");

        // already retrieved: 409, not a "wrong code"
        retrieve(owner, depositC, (String) shipC[2]).expectStatus().isEqualTo(409)
                .expectBody(MAP).value(b -> assertThat(b.get("code")).isEqualTo("ALREADY_RETRIEVED"));
        // unknown deposit: 404
        retrieve(owner, UUID.randomUUID(), "123456").expectStatus().isNotFound();
    }

    @Test
    @DisplayName("§2.4: two simultaneous deposits on the last place — one succeeds, the occupancy never exceeds the "
            + "capacity, the loser stays IN_TRANSIT with no inventory entry")
    void concurrentDepositsOnTheLastPlace() {
        Account owner = account();
        Account sender = account();
        Account c = account();
        Account d = account();
        UUID[] relay = relay(owner, 1);
        UUID profileC = courier(c, Map.of());
        UUID profileD = courier(d, Map.of());
        Object[] shipC = shipment(sender, relay[0], c, profileC);
        Object[] shipD = shipment(sender, relay[0], d, profileD);
        UUID deliveryC = (UUID) shipC[1];
        UUID deliveryD = (UUID) shipD[1];
        Map<String, Object> bodyC = depositBody(owner, (UUID) shipC[0], relay[0], relay[1]);
        Map<String, Object> bodyD = depositBody(owner, (UUID) shipD[0], relay[0], relay[1]);

        List<Integer> codes = Flux.just(new Object[] {c, deliveryC, bodyC}, new Object[] {d, deliveryD, bodyD})
                .flatMap(x -> Mono.fromCallable(() -> {
                    @SuppressWarnings("unchecked")
                    EntityExchangeResult<byte[]> r = status((Account) x[0], (UUID) x[1], (Map<String, Object>) x[2])
                            .expectBody().returnResult();
                    return r.getStatus().value();
                }).subscribeOn(Schedulers.boundedElastic()), 2)
                .collectList().block(Duration.ofSeconds(90));
        assertThat(codes).containsExactlyInAnyOrder(200, 409);
        assertThat(occupancy(relay[1])).isEqualTo("1/1");
        assertThat(hubEntries(relay[1])).isEqualTo(1);
        assertThat(List.of(deliveryStatus(deliveryC), deliveryStatus(deliveryD)))
                .containsExactlyInAnyOrder("AT_RELAY_HUB", "IN_TRANSIT");
    }

    @Test
    @DisplayName("§4.5: a courier without trunk is proposed for a parcel without dimensions; a courier whose known "
            + "trunk is too small stays out")
    void volumeFilter() {
        Account owner = account();
        Account sender = account();
        Account noTrunk = account();
        Account tiny = account();
        UUID[] relay = relay(owner, 5);
        UUID noTrunkProfile = courier(noTrunk, Map.of());
        // 5 × 5 × 5 cm = 0.000125 m³ < 0.001 m³ (the 10 cm default of a parcel without dimensions)
        UUID tinyProfile = courier(tiny, Map.of("trunkLength", 5, "trunkWidth", 5, "trunkHeight", 5,
                "trunkDimensionUnit", "cm"));
        UUID need = need(sender, relay[0]);
        List<Map<String, Object>> found = candidates(sender, need);
        assertThat(proposes(found, noTrunkProfile)).as("trunk unknown: still a candidate").isTrue();
        assertThat(proposes(found, tinyProfile)).as("known trunk too small: filtered out").isFalse();
    }

    @Test
    @DisplayName("§5: PATCH …/status with \"AT_RELAY_POINT\" is read as AT_RELAY_HUB; an unknown value is still a 400")
    void formerStatusNameIsAnAlias() {
        Account owner = account();
        Account sender = account();
        Account c = account();
        UUID[] relay = relay(owner, 2);
        UUID profile = courier(c, Map.of());
        Object[] ship = shipment(sender, relay[0], c, profile);
        UUID delivery = (UUID) ship[1];

        status(c, delivery, Map.of("status", "TELEPORTED")).expectStatus().isBadRequest();
        Map<String, Object> alias = new HashMap<>(depositBody(owner, (UUID) ship[0], relay[0], relay[1]));
        alias.put("status", "AT_RELAY_POINT");
        status(c, delivery, alias).expectStatus().isOk();
        assertThat(deliveryStatus(delivery)).isEqualTo("AT_RELAY_HUB");
        assertThat(occupancy(relay[1])).isEqualTo("1/2");
    }
    @Test
    @DisplayName("a retrieval that stopped after the closing in delivery-core (core DELIVERED, parcel still in the relay) "
            + "is replayable: 200, entry out, place released — not a 409 for ever")
    void retrievalIsReplayableAfterAPartialFailure() {
        Account owner = account();
        Account sender = account();
        Account c = account();
        UUID[] relay = relay(owner, 2);
        UUID relayProfile = relay[0];
        UUID hub = relay[1];
        UUID profileC = courier(c, Map.of());
        Object[] shipC = shipment(sender, relayProfile, c, profileC);
        UUID deliveryC = (UUID) shipC[1];
        status(c, deliveryC, depositBody(owner, (UUID) shipC[0], relayProfile, hub))
                .expectStatus().isOk();
        UUID depositC = depositIdOf(hub, (UUID) shipC[0]);
        assertThat(occupancy(hub)).isEqualTo("1/2");

        // the state a first attempt leaves when the inventory exit fails right after the core closed the delivery
        db.sql("UPDATE tnt_deliveries SET status = 'DELIVERED' WHERE id = :id").bind("id", deliveryC)
                .fetch().rowsUpdated().block(WAIT);

        retrieve(owner, depositC, (String) shipC[2]).expectStatus().isOk();
        assertThat(deliveryStatus(deliveryC)).isEqualTo("DELIVERED");
        assertThat(row("SELECT picked_up_at FROM tnt_hub_package_entries WHERE id = :id", depositC).get("picked_up_at"))
                .isNotNull();
        assertThat(occupancy(hub)).isEqualTo("0/2");
        // and a third call is the usual "already retrieved"
        retrieve(owner, depositC, (String) shipC[2]).expectStatus().isEqualTo(409)
                .expectBody(MAP).value(b -> assertThat(b.get("code")).isEqualTo("ALREADY_RETRIEVED"));
    }

    @Test
    @DisplayName("counter view of a deposit: the real end of custody and the scheduled reminder (from delivery-core) "
            + "are shown to the relay's owner only, without any contact; the plain deposit routes are unchanged")
    void counterSeesTheEndOfCustodyAndTheReminders() {
        Account owner = account();
        Account stranger = account();
        Account sender = account();
        Account c = account();
        UUID[] relay = relay(owner, 2);
        UUID hub = relay[1];
        UUID profileC = courier(c, Map.of());
        Object[] shipC = shipment(sender, relay[0], c, profileC);
        UUID deliveryC = (UUID) shipC[1];
        // D-269: the courier types the deposit code the counter reads
        Map<String, Object> read = web.get().uri("/api/relay-handovers/codes?relayPointId=" + hub + "&packetId=" + shipC[0])
                .headers(h -> h.setBearerAuth(owner.token())).exchange()
                .expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        status(c, deliveryC, Map.of("status", "AT_RELAY_HUB", "relayPointId", relay[0].toString(),
                "confirmationCode", String.valueOf(read.get("depositCode")))).expectStatus().isOk();
        UUID depositC = depositIdOf(hub, (UUID) shipC[0]);

        // what delivery-core holds: the deadline, then the reminders — fixed here so that the check does not depend on
        // the thresholds the administrator set (early reminder 1 already raised, 2 and the last one not yet)
        db.sql("UPDATE tnt_deliveries SET early_reminder_1_at = relay_storage_expires_at - interval '6 days', "
                        + "early_reminder_2_at = relay_storage_expires_at - interval '3 days', "
                        + "storage_reminder_at = relay_storage_expires_at - interval '1 day', "
                        + "storage_reminder_sent_at = NULL, storage_early_reminders = 1 WHERE id = :id")
                .bind("id", deliveryC).fetch().rowsUpdated().block(WAIT);
        Map<String, Object> core = row("SELECT relay_storage_days, relay_storage_expires_at, early_reminder_1_at, "
                + "early_reminder_2_at, storage_reminder_at FROM tnt_deliveries WHERE id = :id", deliveryC);
        assertThat(core.get("relay_storage_expires_at")).as("the destination relay starts the custody").isNotNull();

        String path = "/api/relay-deposits/relay-point/" + hub + "/storage";
        // a stranger is refused, on both counter routes
        web.get().uri(path).headers(h -> h.setBearerAuth(stranger.token())).exchange().expectStatus().isForbidden();

        List<Map<String, Object>> views = web.get().uri(path).headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(views).hasSize(1);
        Map<String, Object> view = views.get(0);
        assertThat(((Map<?, ?>) view.get("deposit")).get("id")).isEqualTo(depositC.toString());
        assertThat(view.get("deliveryStatus")).isEqualTo("AT_RELAY_HUB");
        assertThat(view.get("storageState")).isEqualTo("RUNNING");
        assertThat(((Number) view.get("storageDays")).intValue())
                .isEqualTo(((Number) core.get("relay_storage_days")).intValue());
        assertThat(epochSeconds(view.get("storageEndsAt")))
                .isCloseTo(epoch(core.get("relay_storage_expires_at")), org.assertj.core.data.Offset.offset(1.0));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> reminders = (List<Map<String, Object>>) view.get("reminders");
        assertThat(reminders).extracting(r -> String.valueOf(r.get("kind")))
                .containsExactly("EARLY_1", "EARLY_2", "STORAGE_EXPIRING");
        assertThat(reminders).extracting(r -> (Boolean) r.get("sent")).containsExactly(true, false, false);
        String[] columns = {"early_reminder_1_at", "early_reminder_2_at", "storage_reminder_at"};
        for (int i = 0; i < columns.length; i++) {
            assertThat(epochSeconds(((Map<?, ?>) reminders.get(i)).get("scheduledAt")))
                    .isCloseTo(epoch(core.get(columns[i])), org.assertj.core.data.Offset.offset(1.0));
        }

        // no contact in the view (the need carried a recipient name and phone)
        String raw = new String(web.get().uri(path).headers(h -> h.setBearerAuth(owner.token())).exchange()
                .expectStatus().isOk().expectBody().returnResult().getResponseBody());
        assertThat(raw).doesNotContain("Marie").doesNotContain("+237677000001").doesNotContain("phone")
                .doesNotContain("email");

        // /mine/storage answers the same view; the plain routes keep their plain shape
        web.get().uri("/api/relay-deposits/mine/storage").headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).value(l -> assertThat(l).hasSize(1));
        web.get().uri("/api/relay-deposits/relay-point/" + hub).headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).value(l -> {
                    assertThat(l).hasSize(1);
                    assertThat(l.get(0)).doesNotContainKeys("storageEndsAt", "reminders", "deposit");
                });

        // once the parcel is handed over, the custody period is over: no deadline any more
        retrieve(owner, depositC, (String) shipC[2]).expectStatus().isOk();
        web.get().uri(path).headers(h -> h.setBearerAuth(owner.token())).exchange().expectStatus().isOk()
                .expectBody(LIST).value(l -> {
                    assertThat(l).hasSize(1);
                    assertThat(l.get(0).get("storageState")).isEqualTo("NONE");
                    assertThat(l.get(0).get("storageEndsAt")).isNull();
                });
    }

    private static double epoch(Object dbInstant) {
        return ((java.time.OffsetDateTime) dbInstant).toInstant().getEpochSecond();
    }

    private static double epochSeconds(Object json) {
        return json instanceof Number n ? n.doubleValue()
                : java.time.Instant.parse(String.valueOf(json)).getEpochSecond();
    }

    @Test
    @DisplayName("tariff of a relay point: the owner writes and reads it (table logistics_pricing, the one the price "
            + "calculator reads), a stranger gets 403, a negative price 400, no relay_point_pricing table is written")
    void relayPointTariffIsGuarded() {
        Account owner = account();
        Account stranger = account();
        UUID[] relay = relay(owner, 1);
        UUID relayId = UUID.fromString(String.valueOf(db.sql("SELECT id FROM gofp_relay_points WHERE core_relay_point_id = :id")
                .bind("id", relay[1]).fetch().one().block(WAIT).get("id")));
        String path = "/api/v1/gofp/relay-point-profiles/" + relayId + "/pricing";

        web.get().uri(path).headers(h -> h.setBearerAuth(owner.token())).exchange().expectStatus().isNotFound();
        web.put().uri(path).headers(h -> h.setBearerAuth(owner.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("pricePerDay", 200, "gracePeriodDays", 2, "currency", "XAF"))
                .exchange().expectStatus().isOk();
        // a second write changes only what it carries
        web.put().uri(path).headers(h -> h.setBearerAuth(owner.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("pricePerKg", 15))
                .exchange().expectStatus().isOk();
        web.get().uri(path).headers(h -> h.setBearerAuth(owner.token())).exchange().expectStatus().isOk()
                .expectBody(MAP).value(b -> {
                    assertThat(((Number) b.get("pricePerDay")).doubleValue()).isEqualTo(200.0);
                    assertThat(((Number) b.get("pricePerKg")).doubleValue()).isEqualTo(15.0);
                    assertThat(b.get("currency")).isEqualTo("XAF");
                });
        assertThat(count("SELECT count(*) FROM logistics_pricing WHERE logistics_id = :id", relayId)).isEqualTo(1);

        web.get().uri(path).headers(h -> h.setBearerAuth(stranger.token())).exchange().expectStatus().isForbidden();
        web.put().uri(path).headers(h -> h.setBearerAuth(stranger.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("pricePerDay", 1)).exchange().expectStatus().isForbidden();
        web.put().uri(path).headers(h -> h.setBearerAuth(owner.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("pricePerDay", -5)).exchange().expectStatus().isBadRequest();
        assertThat(((Number) row("SELECT price_per_day FROM logistics_pricing WHERE logistics_id = :id", relayId)
                .get("price_per_day")).doubleValue()).isEqualTo(200.0);
        // the duplicate stack is gone
        web.get().uri("/api/v1/gofp/relay-point-pricing/" + relayId).headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isNotFound();
    }
}
