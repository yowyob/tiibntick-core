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
 * Handover codes sent through the parcel chat (LA-1, D-270, D-271), replayed end to end on the real application: the
 * owner and the courier talk on {@code /api/v1/chat/PARCEL/{deliveryId}/messages?with=}, the owner sends the pickup
 * code through {@code /api/v1/parcel-codes/{parcelId}/send}, the courier reveals it and uses it, five wrong codes block
 * the step (429 {@code HANDOVER_CODE_BLOCKED}), the code never appears in clear in a listing nor in the moderation
 * view, a stranger is refused, and the recipient (an account found by the e-mail of the need) receives the delivery
 * code and hands it on to the destination counter, which closes the parcel with it.
 *
 * <p>Real security chains and services on PostgreSQL; only the signature check of the Kernel token is replaced and the
 * Kernel URL points to a dead local port. Runs against the l7 containers, like {@link RelayDepositRetrievalFullStackIT}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "PT60S")
@EnabledIfEnvironmentVariable(named = "TNT_IT_KAFKA_BOOTSTRAP", matches = ".+")
@DisplayName("Handover codes through the parcel chat (LA-1, D-270, D-271)")
class ParcelCodeChatFullStackIT {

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
    @Autowired com.yowyob.tiibntick.core.gofreelancer.application.service.DestinationChangeService destinationChanges;
    @Autowired WebTestClient web;
    @Autowired DatabaseClient db;
    @Autowired com.yowyob.tiibntick.core.gofreelancer.application.service.RecipientRevealService reveals;
    @Autowired com.yowyob.tiibntick.core.gofreelancer.adapter.in.kafka.RecipientDeliveryEventConsumer deliveryEvents;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    com.yowyob.tiibntick.core.gofreelancer.application.service.RecipientNotificationService recipientNotices;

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

    /** An account the recipient will be found by: its e-mail is the one the sender types in the need. */
    private Account recipientWithEmail(String email) {
        Account recipient = account();
        // any authenticated request provisions the account's row of the Go-Freelancer directory
        web.get().uri("/api/v1/gofp/users/me").headers(h -> h.setBearerAuth(recipient.token())).exchange()
                .expectStatus().isOk();
        assertThat(db.sql("UPDATE gofp_users SET email = :e WHERE core_user_id = :u").bind("e", email.toLowerCase())
                .bind("u", recipient.user()).fetch().rowsUpdated().block(WAIT)).isEqualTo(1L);
        return recipient;
    }

    private UUID need(Account sender, UUID relayHub, String recipientEmail) {
        Map<String, Object> body = new HashMap<>();
        body.put("title", "Colis IT LA-1");
        body.put("paymentMethod", "CASH");
        body.put("pickupAddress", addressDto("Rue de la Joie"));
        body.put("deliveryAddress", addressDto("Rue de la Joie"));
        body.put("packet", Map.of("weight", 1.0, "description", "Livres"));
        body.put("targetRelayPointId", relayHub.toString());
        body.put("recipientFirstName", "Marie");
        body.put("recipientPhone", "+237677000001");
        if (recipientEmail != null) {
            body.put("recipientEmail", recipientEmail);
        }
        Map<String, Object> created = web.post().uri("/api/delivery-needs").headers(h -> h.setBearerAuth(sender.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body)
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        return UUID.fromString(created.get("id").toString());
    }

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

    private Map<String, Object> depositBody(Account relayOwner, UUID need, UUID hub) {
        Map<String, Object> read = web.get().uri("/api/relay-handovers/codes?relayPointId=" + hub + "&packetId=" + need)
                .headers(h -> h.setBearerAuth(relayOwner.token())).exchange()
                .expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        return Map.of("status", "AT_RELAY_HUB", "relayPointId", hub.toString(),
                "confirmationCode", String.valueOf(read.get("depositCode")));
    }

    // ── the chat and the code routes, as the apps call them ───────────────────────────────────

    private WebTestClient.ResponseSpec send(Account from, UUID parcel, Map<String, Object> body) {
        return web.post().uri("/api/v1/parcel-codes/" + parcel + "/send").headers(h -> h.setBearerAuth(from.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange();
    }

    private UUID sendOk(Account from, UUID parcel, Map<String, Object> body) {
        Map<String, Object> sent = send(from, parcel, body).expectStatus().is2xxSuccessful()
                .expectBody(MAP).returnResult().getResponseBody();
        return UUID.fromString(String.valueOf(sent.get("messageId")));
    }

    private WebTestClient.ResponseSpec reveal(Account who, UUID message) {
        return web.get().uri("/api/v1/parcel-codes/messages/" + message).headers(h -> h.setBearerAuth(who.token()))
                .exchange();
    }

    private String revealedCode(Account who, UUID message) {
        Map<String, Object> revealed = reveal(who, message).expectStatus().isOk()
                .expectHeader().valueMatches("Cache-Control", ".*no-store.*")
                .expectBody(MAP).returnResult().getResponseBody();
        assertThat(revealed.get("state")).isEqualTo("OPEN");
        return String.valueOf(revealed.get("code"));
    }

    private String rawMessages(Account who, UUID delivery, UUID with) {
        EntityExchangeResult<byte[]> raw = web.get().uri("/api/v1/chat/PARCEL/" + delivery + "/messages?with=" + with)
                .headers(h -> h.setBearerAuth(who.token())).exchange().expectStatus().isOk().expectBody().returnResult();
        return new String(raw.getResponseBody() == null ? new byte[0] : raw.getResponseBody(), StandardCharsets.UTF_8);
    }

    private List<Map<String, Object>> messages(Account who, UUID delivery, UUID with) {
        return web.get().uri("/api/v1/chat/PARCEL/" + delivery + "/messages?with=" + with)
                .headers(h -> h.setBearerAuth(who.token())).exchange().expectStatus().isOk()
                .expectBody(LIST).returnResult().getResponseBody();
    }

    private Map<String, Object> codeMessage(List<Map<String, Object>> list, UUID id) {
        return list.stream().filter(m -> id.toString().equals(String.valueOf(m.get("id")))).findFirst().orElseThrow();
    }

    /** One shipment to the relay, accepted by the courier but not picked up yet. */
    private record Shipment(UUID need, UUID delivery) {
    }

    private Shipment accepted(Account sender, UUID hub, Account courier, UUID profile, String recipientEmail) {
        UUID need = need(sender, hub, recipientEmail);
        return new Shipment(need, inviteAndAccept(sender, need, profile, courier));
    }

    // ── scenarios ─────────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("owner and courier chat; the owner sends the pickup code; the courier reveals it and picks the parcel up; "
            + "the code is never in clear in a listing, the database or the moderation view; strangers and the recipient are refused")
    void pickupCodeThroughTheChat() {
        Account relayOwner = account();
        Account owner = account();
        Account courier = account();
        Account stranger = account();
        UUID hub = relay(relayOwner, 3);
        UUID profile = courier(courier);
        Shipment s = accepted(owner, hub, courier, profile, null);

        // the parties as the owner's app reads them: the delivery id is the chat context, the courier is a party
        Map<String, Object> parties = web.get().uri("/api/v1/parcel-codes/" + s.need() + "/parties")
                .headers(h -> h.setBearerAuth(owner.token())).exchange().expectStatus().isOk()
                .expectHeader().valueMatches("Cache-Control", ".*no-store.*")
                .expectBody(MAP).returnResult().getResponseBody();
        assertThat(parties.get("deliveryId")).isEqualTo(s.delivery().toString());
        assertThat(String.valueOf(parties.get("others"))).contains(courier.user().toString());

        // they talk: a plain message in the pair, read from the other side with the other's id
        web.post().uri("/api/v1/chat/PARCEL/" + s.delivery() + "/messages?with=" + courier.user())
                .headers(h -> h.setBearerAuth(owner.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("content", "Bonjour, je vous envoie le code de retrait.")).exchange()
                .expectStatus().isCreated();
        assertThat(messages(courier, s.delivery(), owner.user()))
                .extracting(m -> m.get("content")).contains("Bonjour, je vous envoie le code de retrait.");

        // a code typed as text is hidden for everyone and the author is warned (D-343)
        web.post().uri("/api/v1/chat/PARCEL/" + s.delivery() + "/messages?with=" + courier.user())
                .headers(h -> h.setBearerAuth(owner.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("content", "Mon code : 482913 et 150000 XAF")).exchange()
                .expectStatus().isCreated().expectBody(MAP).value(b -> {
                    assertThat(b.get("content")).isEqualTo("Mon code : •••••• et 150000 XAF");
                    assertThat(b.get("warning")).isEqualTo("CONTENT_MASKED");
                });
        assertThat(messages(courier, s.delivery(), owner.user())).extracting(m -> String.valueOf(m.get("content")))
                .noneMatch(c -> c.contains("482913")).anyMatch(c -> c.contains("••••••"));
        assertThat(messages(courier, s.delivery(), owner.user())).allSatisfy(m -> assertThat(m.get("warning")).isNull());

        // a stranger is refused everywhere: chat, parties, sending, and (below) revealing
        web.get().uri("/api/v1/chat/PARCEL/" + s.delivery() + "/messages?with=" + owner.user())
                .headers(h -> h.setBearerAuth(stranger.token())).exchange().expectStatus().isForbidden();
        web.post().uri("/api/v1/chat/PARCEL/" + s.delivery() + "/messages?with=" + courier.user())
                .headers(h -> h.setBearerAuth(stranger.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("content", "intrus")).exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/parcel-codes/" + s.need() + "/parties").headers(h -> h.setBearerAuth(stranger.token()))
                .exchange().expectStatus().isForbidden();
        send(stranger, s.need(), Map.of("kind", "PICKUP", "toUserId", courier.user().toString(),
                "remoteAcknowledged", true)).expectStatus().isForbidden()
                .expectBody(MAP).value(b -> assertThat(b.get("code")).isEqualTo("CODE_NOT_YOURS"));
        // the courier cannot send the owner's code, nor can the owner send it anywhere but to the courier
        send(courier, s.need(), Map.of("kind", "PICKUP", "toUserId", owner.user().toString(),
                "remoteAcknowledged", true)).expectStatus().isForbidden();
        send(owner, s.need(), Map.of("kind", "PICKUP", "toUserId", stranger.user().toString(),
                "remoteAcknowledged", true)).expectStatus().isForbidden()
                .expectBody(MAP).value(b -> assertThat(b.get("code")).isEqualTo("WRONG_CODE_RECIPIENT"));
        // sending from afar must be acknowledged
        send(owner, s.need(), Map.of("kind", "PICKUP", "toUserId", courier.user().toString())).expectStatus()
                .isEqualTo(409).expectBody(MAP).value(b -> assertThat(b.get("code")).isEqualTo("REMOTE_SEND_NOT_ACKNOWLEDGED"));

        // the owner sends the pickup code (the parcel is named by its need id here, as the apps hold it)
        String pickupCode = String.valueOf(codes(owner, s.need()).get("pickupCode"));
        assertThat(pickupCode).isNotBlank().isNotEqualTo("null");
        UUID message = sendOk(owner, s.need(), Map.of("kind", "PICKUP", "toUserId", courier.user().toString(),
                "remoteAcknowledged", true));

        // never in clear: every view shows the mask, the raw body and the database do not hold the code
        for (String raw : List.of(rawMessages(courier, s.delivery(), owner.user()), rawMessages(owner, s.delivery(), courier.user()))) {
            assertThat(raw).doesNotContain(pickupCode);
        }
        Map<String, Object> seen = codeMessage(messages(courier, s.delivery(), owner.user()), message);
        assertThat(seen.get("kind")).isEqualTo("CODE");
        assertThat(seen.get("content")).isEqualTo("[code]");
        assertThat(String.valueOf(row("SELECT content FROM tnt_chat_messages WHERE id = :id", message).get("content")))
                .isNotEqualTo(pickupCode).doesNotContain(pickupCode);

        // a stranger cannot reveal it, and the recipient side of the pair is not the courier's pair either
        reveal(stranger, message).expectStatus().isForbidden();

        // the courier reveals it on purpose, and uses it to pick the parcel up
        String revealed = revealedCode(courier, message);
        assertThat(revealed).isEqualTo(pickupCode);
        status(courier, s.delivery(), Map.of("status", "PICKED_UP", "confirmationCode", revealed)).expectStatus().isOk();
        assertThat(deliveryStatus(s.delivery())).isEqualTo("PICKED_UP");
        // the step is done: the code is no longer shown
        reveal(courier, message).expectStatus().isOk().expectBody(MAP).value(b -> {
            assertThat(b.get("state")).isEqualTo("DONE");
            assertThat(b.get("code")).isNull();
        });
        send(owner, s.need(), Map.of("kind", "PICKUP", "toUserId", courier.user().toString(), "remoteAcknowledged", true))
                .expectStatus().isEqualTo(409).expectBody(MAP)
                .value(b -> assertThat(b.get("code")).isEqualTo("STEP_ALREADY_DONE"));

        // the moderation view of the administrator: the conversation is listed, the code message is masked
        String admin = token(ADMIN);
        List<Map<String, Object>> conversations = web.get()
                .uri("/api/v1/admin/chat/conversations?contextType=PARCEL&contextId=" + s.delivery())
                .headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk().expectBody(LIST)
                .returnResult().getResponseBody();
        assertThat(conversations).isNotEmpty();
        UUID conversation = UUID.fromString(String.valueOf(conversations.get(0).get("id") != null
                ? conversations.get(0).get("id") : conversations.get(0).get("conversationId")));
        EntityExchangeResult<byte[]> moderation = web.get()
                .uri("/api/v1/admin/chat/conversations/" + conversation + "/messages?reason=IT%20LA-1")
                .headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk().expectBody().returnResult();
        String moderationBody = new String(moderation.getResponseBody(), StandardCharsets.UTF_8);
        assertThat(moderationBody).contains("[code]").doesNotContain(pickupCode);
        // the administrator routes are closed to an ordinary account
        web.get().uri("/api/v1/admin/chat/conversations/" + conversation + "/messages?reason=IT")
                .headers(h -> h.setBearerAuth(owner.token())).exchange().expectStatus().isForbidden();
    }

    @Test
    @DisplayName("five wrong pickup codes block the step: 429 HANDOVER_CODE_BLOCKED with retryAfterSeconds and Retry-After, "
            + "even for the right code")
    void fiveWrongCodesBlockTheStep() {
        Account relayOwner = account();
        Account owner = account();
        Account courier = account();
        UUID hub = relay(relayOwner, 3);
        UUID profile = courier(courier);
        Shipment s = accepted(owner, hub, courier, profile, null);
        String right = String.valueOf(codes(owner, s.need()).get("pickupCode"));
        UUID message = sendOk(owner, s.need(), Map.of("kind", "PICKUP", "toUserId", courier.user().toString(),
                "remoteAcknowledged", true));
        String revealed = revealedCode(courier, message);
        assertThat(revealed).isEqualTo(right);
        String wrong = "000000".equals(right) ? "111111" : "000000";

        for (int i = 1; i <= 5; i++) {
            int attempt = i;
            status(courier, s.delivery(), Map.of("status", "PICKED_UP", "confirmationCode", wrong)).expectStatus()
                    .value(code -> assertThat(code).as("wrong code no. %d is refused, not yet blocked", attempt)
                            .isEqualTo(400));
        }
        // the sixth attempt, with the right code, is blocked
        status(courier, s.delivery(), Map.of("status", "PICKED_UP", "confirmationCode", revealed))
                .expectStatus().isEqualTo(429)
                .expectHeader().value("Retry-After", v -> assertThat(Long.parseLong(v)).isBetween(1L, 3600L))
                .expectBody(MAP).value(b -> {
                    assertThat(b.get("code")).isEqualTo("HANDOVER_CODE_BLOCKED");
                    assertThat(((Number) b.get("retryAfterSeconds")).longValue()).isBetween(1L, 3600L);
                    assertThat(String.valueOf(b)).doesNotContain(revealed);
                });
        assertThat(deliveryStatus(s.delivery())).as("nothing changed while blocked").isNotEqualTo("PICKED_UP");
    }

    @Test
    @DisplayName("the recipient (found by the e-mail of the need) receives the delivery code, hands it on to the destination "
            + "counter, which closes the parcel with it; the courier never gets the delivery code")
    void deliveryCodeGoesThroughTheRecipientToTheCounter() {
        Account relayOwner = account();
        Account owner = account();
        Account courier = account();
        String email = "marie." + UUID.randomUUID() + "@it.example";
        Account recipient = recipientWithEmail(email);
        UUID hub = relay(relayOwner, 3);
        UUID profile = courier(courier);
        // typed with capitals: the account is still found
        Shipment s = accepted(owner, hub, courier, profile, email.toUpperCase());

        Map<String, Object> pickup = codes(owner, s.need());
        status(courier, s.delivery(), Map.of("status", "PICKED_UP", "confirmationCode", pickup.get("pickupCode")))
                .expectStatus().isOk();
        status(courier, s.delivery(), Map.of("status", "IN_TRANSIT")).expectStatus().isOk();
        // D-312/D-314: the recipient has an account, so the owner does not read the delivery code at all
        assertThat(pickup.get("deliveryCode")).isNull();
        assertThat(pickup.get("deliveryCodeHolder")).isEqualTo("RECIPIENT");

        // the delivery code goes to the recipient only, never to the courier
        send(owner, s.need(), Map.of("kind", "DELIVERY", "toUserId", courier.user().toString(), "remoteAcknowledged", true))
                .expectStatus().isForbidden().expectBody(MAP)
                .value(b -> assertThat(b.get("code")).isEqualTo("DELIVERY_CODE_ONLY_FOR_RECIPIENT"));
        UUID toRecipient = sendOk(owner, s.need(), Map.of("kind", "DELIVERY", "toUserId", recipient.user().toString(),
                "remoteAcknowledged", true));
        String deliveryCode = revealedCode(recipient, toRecipient);
        assertThat(deliveryCode).matches("\\d{6}");
        assertThat(rawMessages(recipient, s.delivery(), owner.user())).doesNotContain(deliveryCode);
        // the courier's pair with the owner holds no trace of the delivery code, and the courier cannot reveal it
        assertThat(rawMessages(courier, s.delivery(), owner.user())).doesNotContain(deliveryCode);
        reveal(courier, toRecipient).expectStatus().is4xxClientError();

        // the recipient hands it on: not to the courier of another parcel's relay, to the destination counter only
        web.post().uri("/api/v1/parcel-codes/messages/" + toRecipient + "/forward").headers(h -> h.setBearerAuth(recipient.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("toRelayPointId", UUID.randomUUID().toString(), "remoteAcknowledged", true))
                .exchange().expectStatus().isForbidden().expectBody(MAP)
                .value(b -> assertThat(b.get("code")).isEqualTo("WRONG_CODE_RECIPIENT"));
        Map<String, Object> forwarded = web.post().uri("/api/v1/parcel-codes/messages/" + toRecipient + "/forward")
                .headers(h -> h.setBearerAuth(recipient.token())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("toRelayPointId", hub.toString(), "remoteAcknowledged", true))
                .exchange().expectStatus().is2xxSuccessful().expectBody(MAP).returnResult().getResponseBody();
        UUID toCounter = UUID.fromString(String.valueOf(forwarded.get("messageId")));
        // only the recipient may forward; the owner holds the message of another pair
        web.post().uri("/api/v1/parcel-codes/messages/" + toRecipient + "/forward").headers(h -> h.setBearerAuth(owner.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("toRelayPointId", hub.toString(), "remoteAcknowledged", true))
                .exchange().expectStatus().is4xxClientError();

        // the courier drops the parcel at the destination counter (deposit code read at the counter)
        status(courier, s.delivery(), depositBody(relayOwner, s.need(), hub)).expectStatus().isOk();
        assertThat(deliveryStatus(s.delivery())).isEqualTo("AT_RELAY_HUB");

        // the counter's person reads the recipient's message, reveals the code, and closes the parcel with it
        assertThat(rawMessages(relayOwner, s.delivery(), recipient.user())).doesNotContain(deliveryCode);
        String atCounter = revealedCode(relayOwner, toCounter);
        assertThat(atCounter).isEqualTo(deliveryCode);
        UUID deposit = UUID.fromString(String.valueOf(db.sql("SELECT e.id FROM tnt_hub_package_entries e WHERE e.hub_id = :hub "
                        + "AND e.picked_up_at IS NULL ORDER BY e.deposited_at DESC LIMIT 1").bind("hub", hub).fetch().one()
                .block(WAIT).get("id")));
        web.patch().uri("/api/relay-deposits/" + deposit + "/retrieve?otpCode=" + atCounter)
                .headers(h -> h.setBearerAuth(relayOwner.token())).exchange().expectStatus().isOk();
        assertThat(deliveryStatus(s.delivery())).isEqualTo("DELIVERED");
        // the step is done: the code is no longer revealed
        reveal(relayOwner, toCounter).expectStatus().isOk().expectBody(MAP).value(b -> {
            assertThat(b.get("state")).isEqualTo("DONE");
            assertThat(b.get("code")).isNull();
        });
    }

    // ── recipient modes (D-314, D-315) ─────────────────────────────────────────────────────────

    private Map<String, Object> needBody(UUID relayHub, Map<String, Object> extra) {
        Map<String, Object> body = new HashMap<>();
        body.put("title", "Colis IT modes");
        body.put("paymentMethod", "CASH");
        body.put("pickupAddress", addressDto("Rue de la Joie"));
        body.put("deliveryAddress", addressDto("Rue de la Joie"));
        body.put("packet", Map.of("weight", 1.0, "description", "Livres"));
        body.put("targetRelayPointId", relayHub.toString());
        body.put("recipientFirstName", "Marie");
        body.putAll(extra);
        return body;
    }

    private WebTestClient.ResponseSpec createNeed(Account sender, UUID hub, Map<String, Object> extra) {
        return web.post().uri("/api/delivery-needs").headers(h -> h.setBearerAuth(sender.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(needBody(hub, extra)).exchange();
    }

    private UUID createdNeed(Account sender, UUID hub, Map<String, Object> extra) {
        Map<String, Object> created = createNeed(sender, hub, extra).expectStatus().isCreated()
                .expectBody(MAP).returnResult().getResponseBody();
        return UUID.fromString(created.get("id").toString());
    }

    private String refusedCode(WebTestClient.ResponseSpec spec) {
        Map<String, Object> body = spec.expectStatus().isBadRequest().expectBody(MAP).returnResult().getResponseBody();
        return String.valueOf(body.get("code"));
    }

    @Test
    @DisplayName("a mode that does not fit is refused with its own code: unknown mode, account missing/unknown/sender, "
            + "no contact, bad contact, reveal in the past, gift message too long")
    void designationIsStrict() {
        Account relayOwner = account();
        Account owner = account();
        UUID hub = relay(relayOwner, 3);
        assertThat(refusedCode(createNeed(owner, hub, Map.of("recipientMode", "TELEPATHY")))).isEqualTo("RECIPIENT_MODE_UNKNOWN");
        assertThat(refusedCode(createNeed(owner, hub, Map.of("recipientMode", "ACCOUNT")))).isEqualTo("RECIPIENT_ACCOUNT_REQUIRED");
        assertThat(refusedCode(createNeed(owner, hub, Map.of("recipientMode", "ACCOUNT",
                "recipientUserId", UUID.randomUUID().toString())))).isEqualTo("RECIPIENT_ACCOUNT_UNKNOWN");
        assertThat(refusedCode(createNeed(owner, hub, Map.of("recipientMode", "ACCOUNT",
                "recipientUserId", owner.user().toString())))).isEqualTo("RECIPIENT_IS_SENDER");
        assertThat(refusedCode(createNeed(owner, hub, Map.of("recipientMode", "EXTERNAL")))).isEqualTo("RECIPIENT_CONTACT_REQUIRED");
        assertThat(refusedCode(createNeed(owner, hub, Map.of("recipientMode", "EXTERNAL", "recipientEmail", "nope"))))
                .isEqualTo("RECIPIENT_CONTACT_INVALID");
        assertThat(refusedCode(createNeed(owner, hub, Map.of("recipientMode", "SURPRISE_DISCREET",
                "revealAt", Instant.now().minusSeconds(60).toString())))).isEqualTo("REVEAL_AT_IN_THE_PAST");
        assertThat(refusedCode(createNeed(owner, hub, Map.of("recipientMode", "SURPRISE_DISCREET",
                "giftMessage", "x".repeat(501))))).isEqualTo("GIFT_MESSAGE_TOO_LONG");
    }

    @Test
    @DisplayName("search finds an account by exact e-mail or any writing of the phone and shows a short name; "
            + "unknown gives found=false; oneself gives you=true; no query is refused")
    void searchRecipient() {
        Account owner = account();
        String email = "awa." + UUID.randomUUID() + "@it.example";
        Account friend = recipientWithEmail(email);
        String digits = String.valueOf(ThreadLocalRandom.current().nextLong(600_000_000L, 699_999_999L));
        db.sql("UPDATE gofp_users SET phone = :p, first_name = 'Awa', last_name = 'Mballa' "
                + "WHERE core_user_id = :u").bind("p", "+237 " + digits.substring(0, 3) + " " + digits.substring(3))
                .bind("u", friend.user()).fetch().rowsUpdated().block(WAIT);

        web.get().uri("/api/v1/parcel-recipients/search?email=" + email.toUpperCase()).headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectHeader().valueMatches("Cache-Control", ".*no-store.*")
                .expectBody(MAP).value(b -> {
                    assertThat(b.get("found")).isEqualTo(true);
                    assertThat(b.get("userId")).isEqualTo(friend.user().toString());
                    assertThat(b.get("displayName")).isEqualTo("Awa M.");
                    assertThat(String.valueOf(b)).doesNotContain(email).doesNotContain("Mballa");
                });
        web.get().uri("/api/v1/parcel-recipients/search?phone=00237" + digits).headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(MAP)
                .value(b -> assertThat(b.get("userId")).isEqualTo(friend.user().toString()));
        // a number that two accounts share designates nobody: a code is never sent on a guess
        Account twin = recipientWithEmail("twin." + UUID.randomUUID() + "@it.example");
        db.sql("UPDATE gofp_users SET phone = '+237 " + digits + "' WHERE core_user_id = :u").bind("u", twin.user())
                .fetch().rowsUpdated().block(WAIT);
        web.get().uri("/api/v1/parcel-recipients/search?phone=" + digits).headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(MAP)
                .value(b -> assertThat(b.get("found")).isEqualTo(false));
        web.get().uri("/api/v1/parcel-recipients/search?email=nobody." + UUID.randomUUID() + "@it.example")
                .headers(h -> h.setBearerAuth(owner.token())).exchange().expectStatus().isOk().expectBody(MAP)
                .value(b -> assertThat(b.get("found")).isEqualTo(false));
        web.get().uri("/api/v1/parcel-recipients/search?email=" + email).headers(h -> h.setBearerAuth(friend.token()))
                .exchange().expectStatus().isOk().expectBody(MAP).value(b -> {
                    assertThat(b.get("found")).isEqualTo(false);
                    assertThat(b.get("you")).isEqualTo(true);
                });
        web.get().uri("/api/v1/parcel-recipients/search").headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("ACCOUNT: the owner never reads the delivery code, the chosen account finds the parcel in its incoming "
            + "list and gets the code in the parcel chat; the owner can send it again; a stranger cannot")
    void accountMode() {
        Account relayOwner = account();
        Account owner = account();
        Account courier = account();
        Account stranger = account();
        Account recipient = recipientWithEmail("marie." + UUID.randomUUID() + "@it.example");
        UUID hub = relay(relayOwner, 3);
        UUID profile = courier(courier);
        UUID need = createdNeed(owner, hub, Map.of("recipientMode", "ACCOUNT", "recipientUserId", recipient.user().toString()));
        UUID delivery = inviteAndAccept(owner, need, profile, courier);

        Map<String, Object> read = codes(owner, need);
        assertThat(read.get("pickupCode")).isNotNull();
        assertThat(read.get("deliveryCode")).isNull();
        assertThat(read.get("deliveryCodeHolder")).isEqualTo("RECIPIENT");
        assertThat(read.get("recipientMode")).isEqualTo("ACCOUNT");

        // the chosen account finds it without any e-mail match
        web.get().uri("/api/v1/parcel-codes/incoming").headers(h -> h.setBearerAuth(recipient.token())).exchange()
                .expectStatus().isOk().expectBody(MAP).value(b -> assertThat(String.valueOf(b.get("items")))
                        .contains(delivery.toString()));
        web.get().uri("/api/v1/parcel-codes/incoming").headers(h -> h.setBearerAuth(stranger.token())).exchange()
                .expectStatus().isOk().expectBody(MAP).value(b -> assertThat(String.valueOf(b.get("items")))
                        .doesNotContain(delivery.toString()));

        // the owner sends the delivery code again; only the owner may
        web.post().uri("/api/v1/parcel-codes/" + need + "/resend-delivery").headers(h -> h.setBearerAuth(stranger.token()))
                .exchange().expectStatus().isForbidden();
        web.post().uri("/api/v1/parcel-codes/" + need + "/resend-delivery").headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isAccepted();
        assertThat(rawMessages(owner, delivery, recipient.user())).doesNotContainPattern("\\b\\d{6}\\b");
    }

    @Test
    @DisplayName("EXTERNAL: no account behind the contact, so the code is in the message to the recipient and the owner does not "
            + "read it")
    void externalMode() {
        Account relayOwner = account();
        Account owner = account();
        Account courier = account();
        UUID hub = relay(relayOwner, 3);
        UUID profile = courier(courier);
        UUID need = createdNeed(owner, hub, Map.of("recipientMode", "EXTERNAL",
                "recipientEmail", "ext." + UUID.randomUUID() + "@it.example", "recipientLanguage", "en"));
        inviteAndAccept(owner, need, profile, courier);

        Map<String, Object> read = codes(owner, need);
        assertThat(read.get("pickupCode")).isNotNull();
        assertThat(read.get("deliveryCode")).as("the message to the recipient carries it, not the sender").isNull();
        assertThat(read.get("deliveryCodeHolder")).isEqualTo("RECIPIENT");
    }

    @Test
    @DisplayName("SELF, NO_CONTACT and SURPRISE_SILENT: nobody else holds the code, the owner reads both codes and the "
            + "contacts typed are not kept")
    void senderHeldModes() {
        Account relayOwner = account();
        Account owner = account();
        UUID hub = relay(relayOwner, 6);
        for (String mode : List.of("SELF", "NO_CONTACT", "SURPRISE_SILENT")) {
            // a courier carries one parcel at a time
            Account courier = account();
            UUID profile = courier(courier);
            UUID need = createdNeed(owner, hub, Map.of("recipientMode", mode, "recipientEmail", "x." + UUID.randomUUID() + "@it.example"));
            inviteAndAccept(owner, need, profile, courier);
            Map<String, Object> read = codes(owner, need);
            assertThat(read.get("pickupCode")).as(mode).isNotNull();
            assertThat(read.get("deliveryCode")).as(mode).isNotNull();
            assertThat(read.get("deliveryCodeHolder")).as(mode).isEqualTo("OWNER");
            assertThat(db.sql("SELECT recipient_email FROM delivery_needs WHERE id = :id").bind("id", need).fetch().one()
                    .block(WAIT).get("recipient_email")).as(mode + ": contact not kept").isNull();
        }
    }

    @Test
    @DisplayName("changing the recipient: free before the pickup (the old account loses the parcel), after the pickup the fee "
            + "must be accepted and is journaled as due, the code in use changes, only the owner may")
    void changingTheRecipient() {
        Account relayOwner = account();
        Account owner = account();
        Account courier = account();
        Account stranger = account();
        Account first = recipientWithEmail("first." + UUID.randomUUID() + "@it.example");
        Account second = recipientWithEmail("second." + UUID.randomUUID() + "@it.example");
        UUID hub = relay(relayOwner, 3);
        UUID profile = courier(courier);
        UUID need = createdNeed(owner, hub, Map.of("recipientMode", "ACCOUNT", "recipientUserId", first.user().toString()));
        UUID delivery = inviteAndAccept(owner, need, profile, courier);

        web.get().uri("/api/delivery-needs/" + need + "/recipient-change/quote").headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(MAP).value(b -> {
                    assertThat(b.get("phase")).isEqualTo("BEFORE_PICKUP");
                    assertThat(((Number) b.get("feeAmount")).doubleValue()).isZero();
                });
        web.patch().uri("/api/delivery-needs/" + need + "/recipient").headers(h -> h.setBearerAuth(stranger.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("recipientMode", "ACCOUNT", "recipientUserId", second.user().toString()))
                .exchange().expectStatus().isForbidden();

        // before the pickup: free, the first account loses the parcel, the second finds it
        web.patch().uri("/api/delivery-needs/" + need + "/recipient").headers(h -> h.setBearerAuth(owner.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("recipientMode", "ACCOUNT", "recipientUserId", second.user().toString()))
                .exchange().expectStatus().isOk().expectBody(MAP).value(b -> {
                    assertThat(b.get("phase")).isEqualTo("BEFORE_PICKUP");
                    assertThat(b.get("feeStatus")).isEqualTo("NONE");
                });
        web.get().uri("/api/v1/parcel-codes/incoming").headers(h -> h.setBearerAuth(first.token())).exchange()
                .expectStatus().isOk().expectBody(MAP).value(b -> assertThat(String.valueOf(b.get("items")))
                        .doesNotContain(delivery.toString()));
        web.get().uri("/api/v1/parcel-codes/incoming").headers(h -> h.setBearerAuth(second.token())).exchange()
                .expectStatus().isOk().expectBody(MAP).value(b -> assertThat(String.valueOf(b.get("items")))
                        .contains(delivery.toString()));
        // the same recipient again changes nothing
        web.patch().uri("/api/delivery-needs/" + need + "/recipient").headers(h -> h.setBearerAuth(owner.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("recipientMode", "ACCOUNT", "recipientUserId", second.user().toString()))
                .exchange().expectStatus().isEqualTo(409).expectBody(MAP)
                .value(b -> assertThat(b.get("code")).isEqualTo("RECIPIENT_NOTHING_CHANGED"));

        // the pickup happens
        status(courier, delivery, Map.of("status", "PICKED_UP", "confirmationCode", codes(owner, need).get("pickupCode")))
                .expectStatus().isOk();

        // after the pickup the supplement must be accepted
        web.get().uri("/api/delivery-needs/" + need + "/recipient-change/quote").headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(MAP).value(b -> {
                    assertThat(b.get("phase")).isEqualTo("AFTER_PICKUP");
                    assertThat(b.get("supplementRequired")).isEqualTo(true);
                    assertThat(((Number) b.get("feeAmount")).doubleValue()).isGreaterThan(0);
                });
        web.patch().uri("/api/delivery-needs/" + need + "/recipient").headers(h -> h.setBearerAuth(owner.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("recipientMode", "SELF"))
                .exchange().expectStatus().isEqualTo(409).expectBody(MAP)
                .value(b -> assertThat(b.get("code")).isEqualTo("SUPPLEMENT_NOT_ACCEPTED"));
        assertThat(codes(owner, need).get("recipientMode")).as("nothing changed without the acceptance").isEqualTo("ACCOUNT");
        web.patch().uri("/api/delivery-needs/" + need + "/recipient").headers(h -> h.setBearerAuth(owner.token()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("recipientMode", "SELF", "acceptSupplement", true))
                .exchange().expectStatus().isOk().expectBody(MAP).value(b -> {
                    assertThat(b.get("phase")).isEqualTo("AFTER_PICKUP");
                    assertThat(b.get("feeStatus")).isEqualTo("DUE");
                });
        Map<String, Object> after = codes(owner, need);
        assertThat(after.get("deliveryCodeHolder")).isEqualTo("OWNER");
        assertThat(after.get("deliveryCode")).as("the owner now holds a new code").isNotNull();

        // the journal: two immutable lines, the second one with its fee due, no contact in clear
        web.get().uri("/api/delivery-needs/" + need + "/recipient-changes").headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).value(lines -> {
                    assertThat(lines).hasSize(2);
                    assertThat(lines.get(0).get("feeStatus")).isEqualTo("NONE");
                    assertThat(lines.get(1).get("feeStatus")).isEqualTo("DUE");
                    assertThat(lines.get(1).get("phase")).isEqualTo("AFTER_PICKUP");
                });
        web.get().uri("/api/delivery-needs/" + need + "/recipient-changes").headers(h -> h.setBearerAuth(stranger.token()))
                .exchange().expectStatus().isForbidden();

        // the administrator decides on the supplement: a mandatory reason, once only; nobody else sees the list
        UUID supplement = UUID.fromString(String.valueOf(db.sql("SELECT id FROM gofp_recipient_changes "
                + "WHERE delivery_need_id = :id AND fee_status = 'DUE'").bind("id", need).fetch().one().block(WAIT).get("id")));
        String admin = token(ADMIN);
        web.get().uri("/api/v1/admin/recipient-change-supplements?limit=200").headers(h -> h.setBearerAuth(stranger.token()))
                .exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/recipient-change-supplements?limit=200").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isOk().expectBody(String.class)
                .value(body -> assertThat(body).contains(supplement.toString()));
        web.post().uri("/api/v1/admin/recipient-change-supplements/" + supplement + "/settle")
                .headers(h -> h.setBearerAuth(admin)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("outcome", "PAID", "reason", " ")).exchange().expectStatus().isBadRequest();
        web.post().uri("/api/v1/admin/recipient-change-supplements/" + supplement + "/settle")
                .headers(h -> h.setBearerAuth(admin)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("outcome", "PAID", "reason", "Collected in cash by the relay")).exchange()
                .expectStatus().is2xxSuccessful();
        web.post().uri("/api/v1/admin/recipient-change-supplements/" + supplement + "/settle")
                .headers(h -> h.setBearerAuth(admin)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("outcome", "WAIVED", "reason", "Second try")).exchange().expectStatus().isEqualTo(409);
        assertThat(String.valueOf(db.sql("SELECT fee_status FROM gofp_recipient_changes WHERE id = :id").bind("id", supplement)
                .fetch().one().block(WAIT).get("fee_status"))).isEqualTo("PAID");
    }

    @Test
    @DisplayName("a discreet surprise is revealed once its date has come, and only once; a silent one never")
    void revealDate() {
        Account relayOwner = account();
        Account owner = account();
        UUID hub = relay(relayOwner, 3);
        UUID discreet = createdNeed(owner, hub, Map.of("recipientMode", "SURPRISE_DISCREET",
                "recipientEmail", "gift." + UUID.randomUUID() + "@it.example",
                "revealAt", Instant.now().plusSeconds(3600).toString(), "giftMessage", "Joyeux anniversaire"));
        UUID silent = createdNeed(owner, hub, Map.of("recipientMode", "SURPRISE_SILENT",
                "revealAt", Instant.now().plusSeconds(3600).toString()));

        reveals.revealDue(Instant.now()).block(WAIT);
        assertThat(db.sql("SELECT recipient_informed_at FROM delivery_needs WHERE id = :id").bind("id", discreet).fetch().one()
                .block(WAIT).get("recipient_informed_at")).as("the date has not come").isNull();

        db.sql("UPDATE delivery_needs SET reveal_at = now() - interval '1 minute' WHERE id = ANY(:ids)")
                .bind("ids", new UUID[] {discreet, silent}).fetch().rowsUpdated().block(WAIT);
        assertThat(reveals.revealDue(Instant.now()).block(WAIT)).isGreaterThanOrEqualTo(1L);
        assertThat(db.sql("SELECT recipient_informed_at FROM delivery_needs WHERE id = :id").bind("id", discreet).fetch().one()
                .block(WAIT).get("recipient_informed_at")).as("revealed").isNotNull();
        assertThat(db.sql("SELECT recipient_informed_at FROM delivery_needs WHERE id = :id").bind("id", silent).fetch().one()
                .block(WAIT).get("recipient_informed_at")).as("a silent surprise is never revealed").isNull();
        Object again = db.sql("SELECT recipient_informed_at FROM delivery_needs WHERE id = :id").bind("id", discreet).fetch().one()
                .block(WAIT).get("recipient_informed_at");
        reveals.revealDue(Instant.now()).block(WAIT);
        assertThat(db.sql("SELECT recipient_informed_at FROM delivery_needs WHERE id = :id").bind("id", discreet).fetch().one()
                .block(WAIT).get("recipient_informed_at")).as("not again").isEqualTo(again);
    }

    private org.apache.kafka.clients.consumer.ConsumerRecord<String, String> deliveryEvent(UUID eventId, UUID delivery,
            String eventType, String status, String previous, String trigger, String alertType, UUID hub, Instant until) {
        String body = "{\"eventId\":\"" + eventId + "\",\"schemaVersion\":1,\"aggregateType\":\"DELIVERY\","
                + "\"eventType\":\"" + eventType + "\",\"aggregateId\":\"" + delivery + "\",\"tenantId\":\"" + SYSTEM + "\","
                + "\"trigger\":\"" + trigger + "\",\"previousState\":{\"status\":\"" + previous + "\"},"
                + "\"payload\":{\"status\":\"" + status + "\",\"relayHubId\":\"" + hub + "\",\"relayStorageExpiresAt\":"
                + (until == null ? "null" : "\"" + until + "\"") + "},"
                + "\"details\":{\"alertType\":" + (alertType == null ? "null" : "\"" + alertType + "\"") + "}}";
        return new org.apache.kafka.clients.consumer.ConsumerRecord<>("tnt.delivery.events", 0, 0L, delivery.toString(), body);
    }

    @Test
    @DisplayName("a parcel left at the destination relay: the recipient and the sender are told once, then reminded, then told it goes back")
    void leftAtTheRelay() throws Exception {
        Account relayOwner = account();
        Account owner = account();
        Account courier = account();
        UUID hub = relay(relayOwner, 3);
        UUID profile = courier(courier);
        UUID need = createdNeed(owner, hub, Map.of("recipientMode", "EXTERNAL",
                "recipientEmail", "left." + UUID.randomUUID() + "@it.example"));
        UUID delivery = inviteAndAccept(owner, need, profile, courier);
        Instant until = Instant.now().plusSeconds(7 * 86_400);

        UUID arrival = UUID.randomUUID();
        deliveryEvents.onDeliveryEvent(deliveryEvent(arrival, delivery, "DeliveryAtRelayHub", "AT_RELAY_HUB", "IN_TRANSIT",
                "RELAY_DEPOSIT", null, hub, until));
        deliveryEvents.onDeliveryEvent(deliveryEvent(arrival, delivery, "DeliveryAtRelayHub", "AT_RELAY_HUB", "IN_TRANSIT",
                "RELAY_DEPOSIT", null, hub, until));   // delivered twice by Kafka
        org.mockito.Mockito.verify(recipientNotices, org.mockito.Mockito.times(1)).onHeldAtRelay(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.argThat(n -> need.equals(n.getId())),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.contains("Relais IT LA-1"),
                org.mockito.ArgumentMatchers.eq(until), org.mockito.ArgumentMatchers.eq(false));

        deliveryEvents.onDeliveryEvent(deliveryEvent(UUID.randomUUID(), delivery, "DeliveryAlertRaised", "AT_RELAY_HUB",
                "AT_RELAY_HUB", "RELAY_STORAGE_REMINDER", "RELAY_STORAGE_EXPIRING", hub, until));
        org.mockito.Mockito.verify(recipientNotices).onHeldAtRelay(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.argThat(n -> need.equals(n.getId())), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(until), org.mockito.ArgumentMatchers.eq(true));

        deliveryEvents.onDeliveryEvent(deliveryEvent(UUID.randomUUID(), delivery, "DeliveryFailed", "FAILED", "AT_RELAY_HUB",
                "RELAY_STORAGE_EXPIRED", null, hub, null));
        org.mockito.Mockito.verify(recipientNotices).onAttemptResult(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.argThat(n -> need.equals(n.getId())), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq("FAILED"));
    }

    // ── change of place after the pickup, with the courier's agreement and a dynamic fee (D-342) ──

    /** The road: 2 km to the old place; 6 km to a place 0.05° farther, at 1.5 times the free-flow duration (30 km/h). */
    private void roadsAre(double oldKm) {
        org.mockito.Mockito.reset(roads);
        when(roads.estimate(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), anyString()))
                .thenAnswer(i -> {
                    com.yowyob.tiibntick.core.geo.domain.model.GeoPoint to = i.getArgument(1);
                    boolean farther = Math.abs(to.latitude() - lat) > 0.01;
                    double km = farther ? oldKm + 4 : oldKm;
                    long seconds = Math.round(km / 30.0 * 3600 * (farther ? 1.5 : 1.0));
                    return Mono.just(new com.yowyob.tiibntick.core.geo.application.port.out.IRoadRouteEstimator
                            .RouteEstimate(km, seconds));
                });
    }

    private Map<String, Object> elsewhere(boolean accept) {
        Map<String, Object> body = new HashMap<>();
        body.put("newDeliveryAddress", Map.of("address", Map.of("street", "Avenue Neuve", "city", "Douala", "country", "CM",
                "coordinates", Map.of("latitude", lat + 0.05, "longitude", lon))));
        body.put("acceptSupplement", accept);
        return body;
    }

    private WebTestClient.ResponseSpec post(Account who, String uri, Object body) {
        WebTestClient.RequestBodySpec spec = web.post().uri(uri).headers(h -> h.setBearerAuth(who.token()))
                .contentType(MediaType.APPLICATION_JSON);
        return (body == null ? spec : spec.bodyValue(body)).exchange();
    }

    @Test
    @DisplayName("changing the place: free before the pickup, dynamic fee after it, the elected courier answers, "
            + "the sender can cancel, an unanswered request lapses, the place moves only on acceptance")
    void changingThePlace() {
        roadsAre(2);
        Account relayOwner = account();
        Account owner = account();
        Account courier = account();
        Account stranger = account();
        UUID hub = relay(relayOwner, 3);
        UUID profile = courier(courier);
        UUID need = createdNeed(owner, hub, Map.of("recipientMode", "SELF"));
        String quoteUri = "/api/delivery-needs/" + need + "/destination-change/quote";
        String requestUri = "/api/delivery-needs/" + need + "/destination-change";
        UUID oldAddress = UUID.fromString(String.valueOf(row("SELECT delivery_address_id FROM delivery_needs WHERE id = :id",
                need).get("delivery_address_id")));

        // no courier yet: nothing to ask
        post(owner, quoteUri, elsewhere(false)).expectStatus().isEqualTo(409).expectBody(MAP)
                .value(b -> assertThat(b.get("code")).isEqualTo("NO_COURIER_YET"));
        UUID delivery = inviteAndAccept(owner, need, profile, courier);

        // nothing to move to / two places at once
        post(owner, quoteUri, Map.of("acceptSupplement", false)).expectStatus().isBadRequest().expectBody(MAP)
                .value(b -> assertThat(b.get("code")).isEqualTo("PLACE_REQUIRED"));
        post(owner, quoteUri, Map.of("newTargetRelayPointId", hub.toString(),
                "newDeliveryAddress", elsewhere(false).get("newDeliveryAddress"))).expectStatus().isBadRequest();
        // owner only
        post(stranger, quoteUri, elsewhere(false)).expectStatus().isForbidden();

        // before the pickup: free
        post(owner, quoteUri, elsewhere(false)).expectStatus().isOk().expectBody(MAP).value(b -> {
            assertThat(b.get("phase")).isEqualTo("BEFORE_PICKUP");
            assertThat(((Number) b.get("feeAmount")).doubleValue()).isZero();
            assertThat(b.get("supplementRequired")).isEqualTo(false);
        });
        Map<String, Object> first = post(owner, requestUri, elsewhere(false)).expectStatus().isCreated()
                .expectBody(MAP).returnResult().getResponseBody();
        UUID firstId = UUID.fromString(String.valueOf(first.get("requestId")));
        assertThat(first.get("status")).isEqualTo("PENDING");
        post(owner, requestUri, elsewhere(false)).expectStatus().isEqualTo(409).expectBody(MAP)
                .value(b -> assertThat(b.get("code")).isEqualTo("DESTINATION_CHANGE_PENDING"));
        web.get().uri("/api/v1/destination-changes/pending").headers(h -> h.setBearerAuth(courier.token())).exchange()
                .expectStatus().isOk().expectBody(String.class).value(b -> assertThat(b).contains(firstId.toString()));
        web.get().uri("/api/v1/destination-changes/pending").headers(h -> h.setBearerAuth(stranger.token())).exchange()
                .expectStatus().isOk().expectBody(String.class).value(b -> assertThat(b).doesNotContain(firstId.toString()));
        // only the sender cancels, only the courier answers
        post(stranger, "/api/v1/destination-changes/" + firstId + "/cancel", null).expectStatus().isForbidden();
        post(owner, "/api/v1/destination-changes/" + firstId + "/accept", null).expectStatus().isForbidden();
        post(owner, "/api/v1/destination-changes/" + firstId + "/cancel", null).expectStatus().isOk().expectBody(MAP)
                .value(b -> assertThat(b.get("status")).isEqualTo("CANCELLED"));
        post(courier, "/api/v1/destination-changes/" + firstId + "/accept", null).expectStatus().isEqualTo(409);

        // refused by the courier: the destination stays
        UUID refusedId = UUID.fromString(String.valueOf(post(owner, requestUri, elsewhere(false)).expectStatus().isCreated()
                .expectBody(MAP).returnResult().getResponseBody().get("requestId")));
        post(courier, "/api/v1/destination-changes/" + refusedId + "/refuse", null).expectStatus().isOk().expectBody(MAP)
                .value(b -> assertThat(b.get("status")).isEqualTo("REFUSED"));
        assertThat(row("SELECT delivery_address_id FROM delivery_needs WHERE id = :id", need).get("delivery_address_id"))
                .isEqualTo(oldAddress);

        // unanswered: it lapses by itself, the destination stays
        UUID lapsedId = UUID.fromString(String.valueOf(post(owner, requestUri, elsewhere(false)).expectStatus().isCreated()
                .expectBody(MAP).returnResult().getResponseBody().get("requestId")));
        db.sql("UPDATE gofp_destination_change_requests SET expires_at = now() - interval '1 minute' WHERE id = :id")
                .bind("id", lapsedId).fetch().rowsUpdated().block(WAIT);
        assertThat(destinationChanges.expireDue(Instant.now()).block(WAIT)).isGreaterThanOrEqualTo(1L);
        assertThat(row("SELECT status FROM gofp_destination_change_requests WHERE id = :id", lapsedId).get("status"))
                .isEqualTo("EXPIRED");
        assertThat(row("SELECT delivery_address_id FROM delivery_needs WHERE id = :id", need).get("delivery_address_id"))
                .isEqualTo(oldAddress);

        // the pickup happens: now the change costs the kilometres it adds, on the road as it is
        status(courier, delivery, Map.of("status", "PICKED_UP", "confirmationCode", codes(owner, need).get("pickupCode")))
                .expectStatus().isOk();
        AtomicReference<Double> fee = new AtomicReference<>();
        post(owner, quoteUri, elsewhere(false)).expectStatus().isOk().expectBody(MAP).value(b -> {
            assertThat(b.get("phase")).isEqualTo("AFTER_PICKUP");
            assertThat(((Number) b.get("extraKm")).doubleValue()).isEqualTo(4.0);
            assertThat(((Number) b.get("roadFactor")).doubleValue()).isEqualTo(1.5);
            assertThat(b.get("supplementRequired")).isEqualTo(true);
            assertThat(String.valueOf(b.get("breakdown"))).contains("4.00 km");
            fee.set(((Number) b.get("feeAmount")).doubleValue());
        });
        assertThat(fee.get()).isGreaterThanOrEqualTo(200.0);
        // a busier road costs more for the same kilometres is checked in the unit tests; here: no route, no fee
        post(owner, requestUri, elsewhere(false)).expectStatus().isEqualTo(409).expectBody(MAP)
                .value(b -> assertThat(b.get("code")).isEqualTo("SUPPLEMENT_NOT_ACCEPTED"));
        org.mockito.Mockito.reset(roads);
        when(roads.estimate(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), anyString()))
                .thenReturn(Mono.error(new IllegalStateException("MAAS down")));
        post(owner, quoteUri, elsewhere(false)).expectStatus().isEqualTo(503).expectBody(MAP)
                .value(b -> assertThat(b.get("code")).isEqualTo("ROUTE_UNAVAILABLE"));
        roadsAre(2);

        Map<String, Object> accepted = post(owner, requestUri, elsewhere(true)).expectStatus().isCreated()
                .expectBody(MAP).returnResult().getResponseBody();
        UUID acceptedId = UUID.fromString(String.valueOf(accepted.get("requestId")));
        post(courier, "/api/v1/destination-changes/" + acceptedId + "/accept", null).expectStatus().isOk().expectBody(MAP)
                .value(b -> {
                    assertThat(b.get("status")).isEqualTo("ACCEPTED");
                    assertThat(((Number) b.get("feeAmount")).doubleValue()).isEqualTo(fee.get());
                });
        // the place moved, the line is journaled with its fee due, the administrator sees it
        assertThat(row("SELECT delivery_address_id FROM delivery_needs WHERE id = :id", need).get("delivery_address_id"))
                .isNotEqualTo(oldAddress);
        Map<String, Object> line = db.sql("SELECT * FROM gofp_recipient_changes WHERE delivery_need_id = :id AND kind = 'ADDRESS'")
                .bind("id", need).fetch().one().block(WAIT);
        assertThat(line.get("fee_status")).isEqualTo("DUE");
        assertThat(line.get("phase")).isEqualTo("AFTER_PICKUP");
        assertThat(line.get("courier_consent")).isEqualTo("ACCEPTED");
        web.get().uri("/api/v1/admin/recipient-change-supplements?limit=200").headers(h -> h.setBearerAuth(token(ADMIN)))
                .exchange().expectStatus().isOk().expectBody(String.class)
                .value(body -> assertThat(body).contains(String.valueOf(line.get("id"))));
        web.get().uri("/api/delivery-needs/" + need + "/destination-changes").headers(h -> h.setBearerAuth(owner.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).value(l -> assertThat(l).hasSize(4));
        // the administrator reads every request, by status; nobody else does
        web.get().uri("/api/v1/admin/destination-changes?status=ACCEPTED&limit=200").headers(h -> h.setBearerAuth(token(ADMIN)))
                .exchange().expectStatus().isOk().expectBody(String.class).value(b -> assertThat(b).contains(acceptedId.toString())
                        .doesNotContain(lapsedId.toString()));
        web.get().uri("/api/v1/admin/destination-changes?status=EXPIRED&limit=200").headers(h -> h.setBearerAuth(token(ADMIN)))
                .exchange().expectStatus().isOk().expectBody(String.class).value(b -> assertThat(b).contains(lapsedId.toString()));
        web.get().uri("/api/v1/admin/destination-changes?status=NOPE").headers(h -> h.setBearerAuth(token(ADMIN)))
                .exchange().expectStatus().isBadRequest();
        web.get().uri("/api/v1/admin/destination-changes").headers(h -> h.setBearerAuth(stranger.token())).exchange()
                .expectStatus().isForbidden();
        // the one-time answer cannot be replayed
        post(courier, "/api/v1/destination-changes/" + acceptedId + "/accept", null).expectStatus().isEqualTo(409);
        // the administrator's rules exist and are not for everyone
        web.get().uri("/api/v1/admin/destination-change-rules").headers(h -> h.setBearerAuth(stranger.token())).exchange()
                .expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/destination-change-rules").headers(h -> h.setBearerAuth(token(ADMIN))).exchange()
                .expectStatus().isOk().expectBody(MAP).value(b -> assertThat(b.get("referenceSpeedKmh")).isEqualTo(30));
    }

    @Test
    @DisplayName("a relay counter finds the next courier by name or phone: three characters minimum, reduced view, "
            + "counters of that relay point only (D-344)")
    void searchingTheNextCourier() {
        Account relayOwner = account();
        Account stranger = account();
        Account courier = account();
        UUID hub = relay(relayOwner, 3);
        courier(courier);
        String first = "Zach" + ThreadLocalRandom.current().nextInt(1000, 9999);
        String phone = "+2376" + ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999);
        assertThat(db.sql("UPDATE gofp_users SET first_name = :f, last_name = 'Mbarga', phone = :p WHERE core_user_id = :u")
                .bind("f", first).bind("p", phone).bind("u", courier.user()).fetch().rowsUpdated().block(WAIT)).isEqualTo(1L);
        assertThat(db.sql("UPDATE gofp_freelancers SET status = 'APPROVED', is_active = TRUE WHERE core_user_id = :u")
                .bind("u", courier.user()).fetch().rowsUpdated().block(WAIT)).isEqualTo(1L);
        String base = "/api/v1/parcel-codes/couriers/search?relayPointId=" + hub + "&q=";

        web.get().uri(base + first.toLowerCase().substring(0, 6)).headers(h -> h.setBearerAuth(relayOwner.token())).exchange()
                .expectStatus().isOk().expectBody(String.class).value(b -> {
                    assertThat(b).contains(courier.user().toString()).contains(first + " M.");
                    assertThat(b).doesNotContain("Mbarga").doesNotContain(phone).doesNotContain("phone").doesNotContain("email");
                });
        web.get().uri(base + phone.substring(1)).headers(h -> h.setBearerAuth(relayOwner.token())).exchange()
                .expectStatus().isOk().expectBody(String.class).value(b -> assertThat(b).contains(courier.user().toString()));
        web.get().uri(base + "Zz").headers(h -> h.setBearerAuth(relayOwner.token())).exchange()
                .expectStatus().isBadRequest().expectBody(MAP).value(b -> assertThat(b.get("code")).isEqualTo("SEARCH_TOO_SHORT"));
        web.get().uri(base + "Nobody-at-all").headers(h -> h.setBearerAuth(relayOwner.token())).exchange()
                .expectStatus().isOk().expectBody(String.class).value(b -> assertThat(b).isEqualTo("[]"));
        // someone who does not run that relay point cannot browse the couriers
        web.get().uri(base + first).headers(h -> h.setBearerAuth(stranger.token())).exchange().expectStatus().isForbidden();
        // a courier whose account is suspended is not offered
        db.sql("UPDATE gofp_freelancers SET status = 'SUSPENDED' WHERE core_user_id = :u").bind("u", courier.user())
                .fetch().rowsUpdated().block(WAIT);
        web.get().uri(base + first).headers(h -> h.setBearerAuth(relayOwner.token())).exchange()
                .expectStatus().isOk().expectBody(String.class).value(b -> assertThat(b).isEqualTo("[]"));
    }

    @Test
    @DisplayName("the relay counter sees how each expected parcel's recipient is reached, never the contact itself (D-314 §8)")
    void counterSeesTheRecipientMode() {
        Account relayOwner = account();
        Account owner = account();
        Account recipient = recipientWithEmail("counter." + UUID.randomUUID() + "@it.example");
        UUID hub = relay(relayOwner, 3);
        String email = "extern." + UUID.randomUUID() + "@it.example";
        UUID account = createdNeed(owner, hub, Map.of("recipientMode", "ACCOUNT", "recipientUserId", recipient.user().toString()));
        UUID external = createdNeed(owner, hub, Map.of("recipientMode", "EXTERNAL", "recipientEmail", email));
        UUID nobody = createdNeed(owner, hub, Map.of("recipientMode", "NO_CONTACT"));
        UUID self = createdNeed(owner, hub, Map.of("recipientMode", "SELF"));
        web.get().uri("/api/v1/gofp/relay-point-profiles/mine/expected-parcels").headers(h -> h.setBearerAuth(relayOwner.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).value(l -> {
                    Map<UUID, Map<String, Object>> byNeed = new HashMap<>();
                    l.forEach(m -> byNeed.put(UUID.fromString(String.valueOf(m.get("deliveryNeedId"))), m));
                    assertThat(byNeed.get(account)).containsEntry("recipientMode", "ACCOUNT").containsEntry("recipientContact", "ACCOUNT");
                    assertThat(byNeed.get(external)).containsEntry("recipientMode", "EXTERNAL").containsEntry("recipientContact", "CONTACT");
                    assertThat(byNeed.get(nobody)).containsEntry("recipientMode", "NO_CONTACT").containsEntry("recipientContact", "NONE");
                    assertThat(byNeed.get(self).get("recipientMode")).isEqualTo("SELF");
                    assertThat(String.valueOf(l)).doesNotContain(email).doesNotContain("it.example");
                });
    }
}
