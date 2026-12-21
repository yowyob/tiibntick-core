package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.core.geo.application.port.in.IManageRelayHubUseCase;
import com.yowyob.tiibntick.core.geo.application.port.in.IManageRoadNetworkUseCase;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.geo.domain.model.NodeType;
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
 * D-225 on the real application and PostgreSQL (l7), through the routes the BFF calls: an owner of TiiBnTick POINT
 * relay points works in two Kernel agencies of his organization (two {@code aid} in two tokens) and gets two relay
 * points; the point of the token's {@code aid} is the current one; the Kernel ids come from the token, never from
 * the body; the geo-core hub of a point records them.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "PT60S")
@EnabledIfEnvironmentVariable(named = "TNT_IT_KAFKA_BOOTSTRAP", matches = ".+")
@DisplayName("D-225 — several POINT relay points per owner, one per Kernel agency")
class PointKernelAgenciesFullStackIT {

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
    @Autowired IManageRelayHubUseCase manageRelayHub;
    @Autowired IManageRoadNetworkUseCase roadNetwork;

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

    private Map<String, Object> putMine(String token, Map<String, Object> body) {
        return web.put().uri("/api/v1/gofp/relay-point-profiles/mine").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body)
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
    }

    private Map<String, Object> getMine(String token) {
        return web.get().uri("/api/v1/gofp/relay-point-profiles/mine").headers(h -> h.setBearerAuth(token))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
    }

    @Test
    @DisplayName("two Kernel agencies of one organization give one owner two relay points; the aid picks the current one")
    void twoAgenciesTwoPoints() {
        UUID user = UUID.randomUUID();
        UUID oid = UUID.randomUUID();
        UUID aidA = UUID.randomUUID();
        UUID aidB = UUID.randomUUID();
        String inA = token(user, oid, aidA);
        String inB = token(user, oid, aidB);

        web.post().uri("/api/v1/gofp/freelancer-profiles").headers(h -> h.setBearerAuth(inA))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("coreFreelancerId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated();

        // the body tries to impose Kernel ids: they are ignored, the token's are used
        Map<String, Object> a = putMine(inA, Map.of("name", "Relais A", "parcelCapacity", 5,
                "kernelAgencyId", UUID.randomUUID().toString(), "kernelOrganizationId", UUID.randomUUID().toString()));
        Map<String, Object> b = putMine(inB, Map.of("name", "Relais B", "parcelCapacity", 8));

        assertThat(a.get("kernelAgencyId")).isEqualTo(aidA.toString());
        assertThat(a.get("kernelOrganizationId")).isEqualTo(oid.toString());
        assertThat(b.get("kernelAgencyId")).isEqualTo(aidB.toString());
        assertThat(b.get("id")).isNotEqualTo(a.get("id"));
        assertThat(b.get("coreRelayPointId")).isNotEqualTo(a.get("coreRelayPointId"));

        // the aid of the token picks the current point
        assertThat(getMine(inA).get("name")).isEqualTo("Relais A");
        assertThat(getMine(inB).get("name")).isEqualTo("Relais B");

        // an update in the agency A changes A only
        putMine(inA, Map.of("name", "Relais A bis"));
        assertThat(getMine(inA).get("name")).isEqualTo("Relais A bis");
        assertThat(getMine(inB).get("name")).isEqualTo("Relais B");

        // the owner lists both, wherever he works
        List<Map<String, Object>> all = web.get().uri("/api/v1/gofp/relay-point-profiles/mine/all")
                .headers(h -> h.setBearerAuth(inA)).exchange().expectStatus().isOk()
                .expectBody(LIST).returnResult().getResponseBody();
        assertThat(all).extracting(m -> m.get("name")).containsExactlyInAnyOrder("Relais A bis", "Relais B");

        // one Kernel agency is at most one relay point
        assertThat(((Number) db.sql("SELECT count(*) AS n FROM gofp_relay_points WHERE kernel_agency_id = :a")
                .bind("a", aidA).fetch().one().block(WAIT).get("n")).intValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("the geo-core hub of a POINT relay point records the Kernel organization and agency; one agency, one hub")
    void geoHubRecordsKernelIds() {
        UUID oid = UUID.randomUUID();
        UUID aid = UUID.randomUUID();
        double lat = 2.0 + ThreadLocalRandom.current().nextDouble(0, 2.0);
        double lon = 13.0 + ThreadLocalRandom.current().nextDouble(0, 2.0);
        var node = roadNetwork.createNode(TENANT, NodeType.RELAY_HUB, GeoPoint.of(lat, lon), "Relais IT D-225", "DLA", 5)
                .block(WAIT);
        var hub = manageRelayHub.createHub(TENANT, null, node.id().value(), 5, null).block(WAIT);

        var tagged = manageRelayHub.assignKernelAgency(hub.id(), TENANT, oid, aid).block(WAIT);
        assertThat(tagged.kernelAgencyId()).isEqualTo(aid);
        Map<String, Object> row = db.sql("SELECT branch_id, kernel_organization_id, kernel_agency_id "
                        + "FROM tnt_geography.relay_hubs WHERE id = :id").bind("id", hub.id()).fetch().one().block(WAIT);
        assertThat(row.get("branch_id")).isNull();
        assertThat(row.get("kernel_organization_id")).isEqualTo(oid);
        assertThat(row.get("kernel_agency_id")).isEqualTo(aid);

        // a save of the hub (occupancy, approval, resize…) must not lose them
        manageRelayHub.resizeHub(hub.id(), TENANT, 9).block(WAIT);
        Map<String, Object> after = db.sql("SELECT kernel_agency_id, capacity_slots FROM tnt_geography.relay_hubs "
                + "WHERE id = :id").bind("id", hub.id()).fetch().one().block(WAIT);
        assertThat(after.get("kernel_agency_id")).isEqualTo(aid);
        assertThat(after.get("capacity_slots")).isEqualTo(9);
    }
}
