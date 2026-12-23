package com.yowyob.tiibntick.bootstrap;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A registered Market backend client (key, scope {@code MARKET:*}) and helpers to call the Market platform routes. */
abstract class MarketPlatformITBase extends RolesFullStackITBase {

    protected String clientId;
    protected String apiKey;

    @BeforeEach
    void marketBackendClient() {
        for (String[] r : new String[][]{{"MARKET_PROVIDER", "TENANT"}, {"CLIENT", "TENANT"}}) {
            db.sql("INSERT INTO tnt_roles (id, tenant_id, code, name, scope_type, permissions, system_role, editable) "
                            + "VALUES (gen_random_uuid(), :t, :c, :c, :s, '', true, false) ON CONFLICT DO NOTHING")
                    .bind("t", TENANT).bind("c", r[0]).bind("s", r[1]).fetch().rowsUpdated().block(WAIT);
        }
        UUID id = UUID.randomUUID();
        clientId = "it-market-" + id.toString().substring(0, 8);
        apiKey = "tnt_it" + UUID.randomUUID().toString().replace("-", "");
        db.sql("INSERT INTO tnt_platform_clients (id, client_id, name, platform_code, environment, status) "
                        + "VALUES (:i, :c, 'IT Market backend', 'MARKET', 'DEV', 'ACTIVE')")
                .bind("i", id.toString()).bind("c", clientId).fetch().rowsUpdated().block(WAIT);
        db.sql("INSERT INTO tnt_api_keys (id, platform_client_id, key_prefix, key_hash, status) "
                        + "VALUES (:k, :i, :p, :h, 'ACTIVE')")
                .bind("k", UUID.randomUUID().toString()).bind("i", id.toString()).bind("p", apiKey.substring(0, 12))
                .bind("h", new BCryptPasswordEncoder().encode(apiKey)).fetch().rowsUpdated().block(WAIT);
        db.sql("INSERT INTO tnt_client_permissions (id, platform_client_id, scope) VALUES (:k, :i, 'MARKET:*')")
                .bind("k", UUID.randomUUID().toString()).bind("i", id.toString()).fetch().rowsUpdated().block(WAIT);
    }

    /** A token whose permissions are exactly these (what the Kernel put in the JWT). */
    /** A token of {@code user} working in the Kernel organization {@code org}. */
    protected static String tokenWith(UUID user, UUID org, String... permissions) {
        String value = "it-" + UUID.randomUUID();
        TOKENS.put(value, Jwt.withTokenValue(value).header("alg", "none").subject(user.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .claim("tid", TENANT.toString()).claim("oid", org.toString())
                .claim("permissions", List.of(permissions)).build());
        return value;
    }

    protected static String tokenWith(UUID user, String... permissions) {
        String value = "it-" + UUID.randomUUID();
        TOKENS.put(value, Jwt.withTokenValue(value).header("alg", "none").subject(user.toString())
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .claim("tid", TENANT.toString()).claim("permissions", List.of(permissions)).build());
        return value;
    }

    protected org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec unpublish(String bearer, String key) {
        return unpublish(UUID.randomUUID(), bearer, key);
    }

    protected org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec unpublish(UUID listing, String bearer, String key) {
        var request = web.post().uri("/api/v1/platform/market/listings/" + listing + "/unpublish")
                .header("X-Client-Id", clientId).header("X-Api-Key", key).contentType(MediaType.APPLICATION_JSON);
        if (bearer != null) request.headers(h -> h.setBearerAuth(bearer));
        return request.exchange();
    }

    protected org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec cancelOrder(String bearer) {
        var request = web.post().uri("/api/v1/platform/market/orders/" + UUID.randomUUID() + "/cancel")
                .header("X-Client-Id", clientId).header("X-Api-Key", apiKey).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"reason\":\"it\"}");
        if (bearer != null) request.headers(h -> h.setBearerAuth(bearer));
        return request.exchange();
    }
}
