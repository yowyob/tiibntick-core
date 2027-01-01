package com.yowyob.tiibntick.bootstrap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shipments of a relay point on the real application and PostgreSQL (l7): they belong to the point, not to the client
 * profile of the account that typed them (D-422), the couriers still see them among the open announcements, and the point
 * can hand one directly to one of its own available drivers (D-423).
 */
@DisplayName("POINT — counter shipments: isolation from the client profile, direct dispatch to a driver")
class RelayCounterDispatchFullStackIT extends RolesFullStackITBase {

    private static final String MINE = "/api/v1/gofp/relay-point-profiles/mine";
    private static final String SHIPMENTS = MINE + "/shipments";

    private final double lat = 2.0 + ThreadLocalRandom.current().nextDouble(0, 2.0);
    private final double lon = 13.0 + ThreadLocalRandom.current().nextDouble(0, 2.0);

    @BeforeEach
    void roleDefinitions() {
        for (String[] r : new String[][]{{"RELAY_POINT_OWNER", "ORGANIZATION"}, {"RELAY_POINT_MANAGER", "AGENCY"},
                {"RELAY_POINT_DRIVER", "AGENCY"}, {"RELAY_OPERATOR", "AGENCY"}}) {
            db.sql("INSERT INTO tnt_roles (id, tenant_id, code, name, scope_type, permissions, system_role, editable) "
                            + "VALUES (gen_random_uuid(), :t, :c, :c, :s, '', true, false) ON CONFLICT DO NOTHING")
                    .bind("t", TENANT).bind("c", r[0]).bind("s", r[1]).fetch().rowsUpdated().block(WAIT);
        }
    }

    private record Point(UUID owner, UUID oid, UUID aid, String ownerToken, String id) {}

    private Point openPoint(String name) {
        UUID user = UUID.randomUUID();
        UUID oid = UUID.randomUUID();
        UUID aid = UUID.randomUUID();
        String token = token(user, oid, aid);
        web.post().uri("/api/v1/gofp/freelancer-profiles").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("coreFreelancerId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated();
        Map<String, Object> point = web.put().uri(MINE).headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("name", name, "parcelCapacity", 10))
                .exchange().expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        db.sql("UPDATE gofp_relay_points SET status = 'APPROVED' WHERE id = :id").bind("id", UUID.fromString(point.get("id").toString()))
                .fetch().rowsUpdated().block(WAIT);
        return new Point(user, oid, aid, token, point.get("id").toString());
    }

    private record Courier(UUID user, UUID profile, String coreFreelancerId, String token) {}

    /** An approved, active courier at the place of the shipments, with a vehicle; added to the point's team as a driver. */
    private Courier driver(Point at) {
        UUID user = UUID.randomUUID();
        String email = "it-" + user + "@example.org";
        db.sql("INSERT INTO gofp_users (core_user_id, first_name, last_name, email) VALUES (:u, 'Awa', 'Livreur', :e)")
                .bind("u", user).bind("e", email).fetch().rowsUpdated().block(WAIT);
        db.sql("INSERT INTO tnt_actor.tnt_user (user_id, first_seen_at, first_seen_tenant_id, last_seen_at, status_since, "
                        + "identity_kyc_status, identity_verified_at, created_at, updated_at) "
                        + "VALUES (:u, now(), :t, now(), now(), 'VERIFIED', now(), now(), now()) ON CONFLICT (user_id) DO NOTHING")
                .bind("u", user).bind("t", TENANT).fetch().rowsUpdated().block(WAIT);
        String token = token(user, at.oid(), at.aid());
        Map<String, Object> profile = web.post().uri("/api/v1/gofp/freelancer-profiles").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("coreFreelancerId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        db.sql("UPDATE gofp_freelancers SET status = 'APPROVED', is_active = true WHERE core_user_id = :u").bind("u", user)
                .fetch().rowsUpdated().block(WAIT);
        web.put().uri("/api/v1/gofp/freelancer-profiles/me/vehicle").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("vehicleType", "moto",
                        "plateNumber", "IT " + ThreadLocalRandom.current().nextInt(100_000, 999_999), "maxCapacityKg", 40))
                .exchange().expectStatus().isOk();
        web.put().uri("/api/v1/gofp/freelancer-profiles/me/location").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("latitude", lat, "longitude", lon))
                .exchange().expectStatus().is2xxSuccessful();
        web.post().uri(MINE + "/team").headers(h -> h.setBearerAuth(at.ownerToken())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("driverId", profile.get("coreFreelancerId").toString(), "roleCode", "RELAY_POINT_DRIVER",
                        "contractType", "PERMANENT")).exchange().expectStatus().isCreated();
        UUID gofpId = UUID.fromString(String.valueOf(db.sql("SELECT id FROM gofp_freelancers WHERE core_user_id = :u")
                .bind("u", user).fetch().one().block(WAIT).get("id")));
        return new Courier(user, gofpId, profile.get("coreFreelancerId").toString(), token);
    }

    private Map<String, Object> addressDto(String street) {
        return Map.of("address", Map.of("street", street, "city", "Douala", "country", "CM",
                "coordinates", Map.of("latitude", lat, "longitude", lon)));
    }

    private Map<String, Object> quoteBody(String title) {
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
        return body;
    }

    private Map<String, Object> needBody(String title) {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("paymentMethod", "CASH");
        body.put("pickupAddress", addressDto("Rue de la Joie"));
        body.put("deliveryAddress", addressDto("Avenue Kennedy"));
        body.put("packet", Map.of("weight", 1.0, "description", "Livres"));
        body.put("recipientFirstName", "Marie");
        body.put("recipientPhone", "+237677000001");
        return body;
    }

    private static boolean has(List<Map<String, Object>> list, Object id) {
        return list.stream().anyMatch(a -> id.toString().equals(String.valueOf(a.get("id"))));
    }

    @Test
    @DisplayName("D-422: a shipment taken at the counter is the point's, not in the client profile of the account; couriers still see it")
    void counterShipmentStaysOutOfTheClientProfile() {
        Point p = openPoint("Relais isolement");
        Courier c = driver(p);
        Map<String, Object> created = web.post().uri(SHIPMENTS + "/announcements").headers(h -> h.setBearerAuth(p.ownerToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(quoteBody("Colis guichet IT D-422"))
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        UUID id = UUID.fromString(created.get("id").toString());

        // the point reads it; the same account's client profile (GO) does not
        assertThat(has(web.get().uri(SHIPMENTS).headers(h -> h.setBearerAuth(p.ownerToken())).exchange().expectStatus().isOk()
                .expectBody(LIST).returnResult().getResponseBody(), id)).isTrue();
        for (String uri : List.of("/api/announcements/mine", "/api/announcements/client/" + p.owner())) {
            assertThat(has(web.get().uri(uri).headers(h -> h.setBearerAuth(p.ownerToken())).exchange().expectStatus().isOk()
                    .expectBody(LIST).returnResult().getResponseBody(), id)).as(uri).isFalse();
        }
        // the couriers keep seeing it among the open announcements
        assertThat(has(web.get().uri("/api/announcements").headers(h -> h.setBearerAuth(c.token())).exchange().expectStatus().isOk()
                .expectBody(LIST).returnResult().getResponseBody(), id)).isTrue();
        assertThat(has(web.get().uri("/api/announcements/nearby?lat=" + lat + "&lng=" + lon).headers(h -> h.setBearerAuth(c.token()))
                .exchange().expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody(), id)).isTrue();
        // an announcement of the same account made in GO (not at a counter) stays in its client profile
        Map<String, Object> goOwn = web.post().uri("/api/announcements").headers(h -> h.setBearerAuth(p.ownerToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(quoteBody("Colis GO IT D-422"))
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        assertThat(has(web.get().uri("/api/announcements/mine").headers(h -> h.setBearerAuth(p.ownerToken())).exchange()
                .expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody(), goOwn.get("id"))).isTrue();
    }

    @Test
    @DisplayName("D-423: an available driver of the point gets the shipment at once; a busy, paused or foreign one is refused")
    void dispatchToAnAvailableDriver() {
        Point p = openPoint("Relais affectation");
        Courier free = driver(p);
        Courier paused = driver(p);
        db.sql("UPDATE gofp_freelancers SET availability_status = 'PAUSED' WHERE id = :id").bind("id", paused.profile())
                .fetch().rowsUpdated().block(WAIT);
        Point other = openPoint("Relais voisin");
        Courier foreign = driver(other);

        List<Map<String, Object>> drivers = web.get().uri(SHIPMENTS + "/dispatch/drivers").headers(h -> h.setBearerAuth(p.ownerToken()))
                .exchange().expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(drivers).extracting(d -> d.get("id")).containsExactlyInAnyOrder(free.profile().toString(), paused.profile().toString());
        assertThat(drivers.stream().filter(d -> free.profile().toString().equals(d.get("id"))).findFirst().orElseThrow().get("availability"))
                .isEqualTo("AVAILABLE");
        assertThat(drivers.stream().filter(d -> paused.profile().toString().equals(d.get("id"))).findFirst().orElseThrow().get("availability"))
                .isEqualTo("PAUSED");
        assertThat(String.valueOf(drivers)).doesNotContain("@example.org");

        // refused before anything is created
        long before = count("SELECT count(*) AS n FROM gofp_relay_point_shipments");
        for (Courier refused : List.of(paused, foreign)) {
            web.post().uri(SHIPMENTS + "/dispatch").headers(h -> h.setBearerAuth(p.ownerToken())).contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(Map.of("need", needBody("Refusé"), "driverId", refused.profile().toString()))
                    .exchange().expectStatus().value(s -> assertThat(s).isIn(409, 422));
        }
        assertThat(count("SELECT count(*) AS n FROM gofp_relay_point_shipments")).isEqualTo(before);

        // the available one: shipment created, linked to the point, driver elected, delivery exists
        Map<String, Object> done = web.post().uri(SHIPMENTS + "/dispatch").headers(h -> h.setBearerAuth(p.ownerToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("need", needBody("Colis affecté IT D-423"),
                        "driverId", free.profile().toString()))
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        UUID announcement = UUID.fromString(done.get("announcementId").toString());
        assertThat(count("SELECT count(*) AS n FROM gofp_relay_point_shipments WHERE announcement_id = '" + announcement + "'")).isEqualTo(1);
        Map<String, Object> delivery = db.sql("SELECT status, delivery_person_id FROM tnt_deliveries WHERE announcement_id = :a")
                .bind("a", announcement).fetch().one().block(WAIT);
        assertThat(String.valueOf(delivery.get("status"))).isEqualTo("ASSIGNED");
        assertThat(String.valueOf(delivery.get("delivery_person_id"))).isIn(free.profile().toString(), free.coreFreelancerId());
        // and the same account's client profile does not list it
        assertThat(has(web.get().uri("/api/announcements/mine").headers(h -> h.setBearerAuth(p.ownerToken())).exchange()
                .expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody(), announcement)).isFalse();

        // now on a delivery, the driver is busy: a second dispatch is refused
        web.post().uri(SHIPMENTS + "/dispatch").headers(h -> h.setBearerAuth(p.ownerToken())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("need", needBody("Deuxième"), "driverId", free.profile().toString()))
                .exchange().expectStatus().isEqualTo(409);
    }

    private long count(String sql) {
        return db.sql(sql).fetch().one().map(m -> ((Number) m.get("n")).longValue()).block(WAIT);
    }
}
