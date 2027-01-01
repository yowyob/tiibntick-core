package com.yowyob.tiibntick.bootstrap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-424 on the real application and PostgreSQL: an approved, active relay point whose geo hub was provisioned under
 * another tenant than the platform's (as the hubs created before the unique tenant are) is still found by the public
 * search, with its free places, and can still receive a parcel. It used to disappear from the search: the hub was
 * looked up in the platform tenant only, and the "not found" was swallowed.
 */
@DisplayName("POINT — public search of a relay point whose hub lives in another tenant (D-424)")
class RelayNearbyOtherTenantHubFullStackIT extends RolesFullStackITBase {

    private final double lat = 2.0 + ThreadLocalRandom.current().nextDouble(0, 2.0);
    private final double lon = 13.0 + ThreadLocalRandom.current().nextDouble(0, 2.0);

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("the relay point stays in the search, with its free places, when its hub is in another tenant")
    void foundWhateverTheTenantOfItsHub() {
        UUID owner = UUID.randomUUID();
        String token = token(owner);
        db.sql("INSERT INTO tnt_actor.tnt_user (user_id, first_seen_at, first_seen_tenant_id, last_seen_at, status_since, "
                        + "identity_kyc_status, identity_verified_at, created_at, updated_at) "
                        + "VALUES (:u, now(), :t, now(), now(), 'VERIFIED', now(), now(), now()) ON CONFLICT (user_id) DO NOTHING")
                .bind("u", owner).bind("t", TENANT).fetch().rowsUpdated().block(WAIT);
        web.post().uri("/api/v1/gofp/freelancer-profiles").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("coreFreelancerId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated();
        Map<String, Object> address = web.post().uri("/api/addresses").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("address", Map.of("street", "Rue ABC", "city", "Douala", "country", "CM",
                        "coordinates", Map.of("latitude", lat, "longitude", lon))))
                .exchange().expectStatus().is2xxSuccessful().expectBody(MAP).returnResult().getResponseBody();
        String name = "ABC-STORE IT " + UUID.randomUUID();
        Map<String, Object> rp = web.put().uri("/api/v1/gofp/relay-point-profiles/mine").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", name, "physicalAccessAddressId", String.valueOf(address.get("id")), "parcelCapacity", 300))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        UUID hub = UUID.fromString(String.valueOf(db.sql("SELECT core_relay_point_id FROM gofp_relay_points WHERE id = :id")
                .bind("id", UUID.fromString(String.valueOf(rp.get("id")))).fetch().one().block(WAIT).get("core_relay_point_id")));

        assertThat(search(name)).as("found while the hub is in the platform tenant").isNotNull();

        // the hub now belongs to another tenant, as a hub provisioned before the unique tenant does
        db.sql("UPDATE tnt_geography.relay_hubs SET tenant_id = :t WHERE id = :id").bind("t", UUID.randomUUID()).bind("id", hub)
                .fetch().rowsUpdated().block(WAIT);

        Map<String, Object> view = search(name);
        assertThat(view).as("still found with the hub in another tenant").isNotNull();
        assertThat(((Number) view.get("freePlaces")).longValue()).isEqualTo(300L);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> search(String name) {
        return web.get().uri("/api/v1/gofp/relay-point-profiles/nearby?lat={la}&lon={lo}&radiusKm=2&limit=50", lat, lon)
                .header("X-Forwarded-For", "198.51.100." + ThreadLocalRandom.current().nextInt(1, 250))
                .exchange().expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<Map<String, Object>>>() {}).returnResult().getResponseBody()
                .stream().map(n -> (Map<String, Object>) n.get("relayPoint"))
                .filter(v -> name.equals(v.get("name"))).findFirst().orElse(null);
    }
}
