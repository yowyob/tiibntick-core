package com.yowyob.tiibntick.bootstrap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The roles of a POINT relay point on the real application and PostgreSQL (l7): the owner by ownership, the team added
 * by the owner and by a manager, what each role may and may not do on each route, isolation between two points, the
 * automatic grants (owner role, driver through the fleet) and their revocation.
 */
@DisplayName("POINT — owner, manager, operator and driver on the real stack")
class RelayPointTeamFullStackIT extends RolesFullStackITBase {

    private static final String PROFILES = "/api/v1/gofp/relay-point-profiles";
    private static final String MINE = PROFILES + "/mine";
    private static final String TEAM = MINE + "/team";
    private static final String FLEET = MINE + "/fleet";

    /** The role definitions the Core grants (startup provisioning is off in ITs, as in the other ones). */
    @BeforeEach
    void roleDefinitions() {
        for (String[] r : new String[][]{{"RELAY_POINT_OWNER", "ORGANIZATION"}, {"RELAY_POINT_MANAGER", "AGENCY"},
                {"RELAY_POINT_DRIVER", "AGENCY"}, {"RELAY_OPERATOR", "AGENCY"}}) {
            db.sql("INSERT INTO tnt_roles (id, tenant_id, code, name, scope_type, permissions, system_role, editable) "
                            + "VALUES (gen_random_uuid(), :t, :c, :c, :s, '', true, false) ON CONFLICT DO NOTHING")
                    .bind("t", TENANT).bind("c", r[0]).bind("s", r[1]).fetch().rowsUpdated().block(WAIT);
        }
    }

    /** One relay point and the account of its owner. */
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
        String id = point.get("id").toString();
        db.sql("UPDATE gofp_relay_points SET status = 'APPROVED' WHERE id = :id").bind("id", UUID.fromString(id))
                .fetch().rowsUpdated().block(WAIT);
        return new Point(user, oid, aid, token, id);
    }

    /** An account known to TiiBnTick (so that it can be found by e-mail), returns its e-mail. */
    private String account(UUID user) {
        String email = "it-" + user + "@example.org";
        db.sql("INSERT INTO gofp_users (core_user_id, first_name, last_name, email) VALUES (:u, 'Test', 'Membre', :e)")
                .bind("u", user).bind("e", email).fetch().rowsUpdated().block(WAIT);
        return email;
    }

    /** An approved, active courier account: the courier id and its e-mail. */
    private record Courier(UUID user, String freelancerId, String email, String token) {}

    private Courier courier(Point at) {
        UUID user = UUID.randomUUID();
        String email = account(user);
        String token = token(user, at.oid(), at.aid());
        Map<String, Object> profile = web.post().uri("/api/v1/gofp/freelancer-profiles").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("coreFreelancerId", UUID.randomUUID().toString()))
                .exchange().expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        db.sql("UPDATE gofp_freelancers SET status = 'APPROVED', is_active = true WHERE core_user_id = :u").bind("u", user)
                .fetch().rowsUpdated().block(WAIT);
        return new Courier(user, profile.get("coreFreelancerId").toString(), email, token);
    }

    private Map<String, Object> add(String token, Map<String, Object> body, int status) {
        return web.post().uri(TEAM).headers(h -> h.setBearerAuth(token)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body).exchange().expectStatus().isEqualTo(status).expectBody(MAP).returnResult().getResponseBody();
    }

    private Map<String, Object> member(String email, String role) {
        return Map.of("email", email, "roleCode", role);
    }

    private long assignments(UUID user, String roleCode) {
        return db.sql("SELECT count(*) AS n FROM tnt_user_role_assignments a JOIN tnt_roles r ON r.id = a.role_id "
                        + "WHERE a.user_id = :u AND r.code = :c").bind("u", user).bind("c", roleCode)
                .fetch().one().map(m -> ((Number) m.get("n")).longValue()).block(WAIT);
    }

    private String memberToken(UUID user, Point at) {
        return token(user, at.oid(), at.aid());
    }

    @Test
    @DisplayName("the owner keeps his rights by ownership and receives the owner role when the point is opened (once)")
    void ownerByOwnershipAndRoleAtCreation() {
        Point p = openPoint("Relais propriétaire");
        assertThat(assignments(p.owner(), "RELAY_POINT_OWNER")).isEqualTo(1);
        // saving the point again does not duplicate the grant
        web.put().uri(MINE).headers(h -> h.setBearerAuth(p.ownerToken())).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Relais propriétaire 2", "parcelCapacity", 12)).exchange().expectStatus().isOk();
        assertThat(assignments(p.owner(), "RELAY_POINT_OWNER")).isEqualTo(1);

        Map<String, Object> place = web.get().uri(MINE + "/place").headers(h -> h.setBearerAuth(p.ownerToken())).exchange()
                .expectStatus().isOk().expectBody(MAP).returnResult().getResponseBody();
        assertThat(place.get("owner")).isEqualTo(true);
        assertThat(((List<?>) place.get("permissions")).stream().map(Object::toString).toList()).contains("relay-point-team:manage", "relay-point:pricing");
        web.get().uri(TEAM).headers(h -> h.setBearerAuth(p.ownerToken())).exchange().expectStatus().isOk();
    }

    @Test
    @DisplayName("a counter operator reads and serves the counter, nothing else; revoking him closes the door and the role")
    void operatorAndRevocation() {
        Point p = openPoint("Relais guichet");
        UUID op = UUID.randomUUID();
        String email = account(op);
        Map<String, Object> added = add(p.ownerToken(), member(email, "RELAY_OPERATOR"), 201);
        assertThat(assignments(op, "RELAY_OPERATOR")).isEqualTo(1);
        String t = memberToken(op, p);

        web.get().uri(MINE).headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isOk();
        web.get().uri(MINE + "/opening-hours").headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isOk();
        web.get().uri("/api/relay-deposits/mine").headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isOk();
        web.get().uri(PROFILES + "/" + p.id() + "/pricing").headers(h -> h.setBearerAuth(t)).exchange()
                .expectStatus().value(s -> assertThat(s).isIn(200, 404));
        // what the operator must not do
        web.get().uri(TEAM).headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isForbidden();
        web.put().uri(MINE + "/opening-hours").headers(h -> h.setBearerAuth(t)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of()).exchange().expectStatus().isForbidden();
        web.patch().uri(PROFILES + "/" + p.id() + "/active?active=false").headers(h -> h.setBearerAuth(t)).exchange()
                .expectStatus().isForbidden();
        web.put().uri(PROFILES + "/" + p.id() + "/pricing").headers(h -> h.setBearerAuth(t)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("pricePerKg", 1, "baseFee", 1, "currency", "XAF")).exchange().expectStatus().isForbidden();
        web.get().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isForbidden();
        add(t, member(account(UUID.randomUUID()), "RELAY_OPERATOR"), 403);

        // the owner removes him: no role, no access to the point
        web.post().uri(TEAM + "/" + added.get("id") + "/revoke").headers(h -> h.setBearerAuth(p.ownerToken())).exchange()
                .expectStatus().isNoContent();
        assertThat(assignments(op, "RELAY_OPERATOR")).isZero();
        web.get().uri(MINE).headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isNotFound();
        web.get().uri(PROFILES + "/" + p.id()).headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isForbidden();
    }

    @Test
    @DisplayName("a manager runs the point and its team but cannot touch managers, fees or retire a vehicle")
    void managerLimits() {
        Point p = openPoint("Relais gérant");
        UUID mg = UUID.randomUUID();
        Map<String, Object> manager = add(p.ownerToken(), member(account(mg), "RELAY_POINT_MANAGER"), 201);
        String t = memberToken(mg, p);

        web.get().uri(TEAM).headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isOk();
        web.patch().uri(PROFILES + "/" + p.id() + "/active?active=true").headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isOk();
        web.get().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isOk();
        // may appoint an operator...
        Map<String, Object> op = add(t, member(account(UUID.randomUUID()), "RELAY_OPERATOR"), 201);
        // ...but never a manager, nor remove or change one
        add(t, member(account(UUID.randomUUID()), "RELAY_POINT_MANAGER"), 403);
        web.post().uri(TEAM + "/" + manager.get("id") + "/revoke").headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isForbidden();
        web.post().uri(TEAM + "/" + op.get("id") + "/role").headers(h -> h.setBearerAuth(t)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("roleCode", "RELAY_POINT_MANAGER")).exchange().expectStatus().isForbidden();
        // fees and retirement are the owner's
        web.put().uri(PROFILES + "/" + p.id() + "/pricing").headers(h -> h.setBearerAuth(t)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("pricePerKg", 1, "baseFee", 1, "currency", "XAF")).exchange().expectStatus().isForbidden();
        web.post().uri(FLEET + "/vehicles/" + UUID.randomUUID() + "/retire").headers(h -> h.setBearerAuth(t)).exchange()
                .expectStatus().isForbidden();
        // and he may remove the operator he appointed
        web.post().uri(TEAM + "/" + op.get("id") + "/revoke").headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isNoContent();
    }

    @Test
    @DisplayName("a driver sees his own vehicles only, and nothing of the team, the fees or the registration")
    void driverAndFleetLink() {
        Point p = openPoint("Relais livreur");
        Courier c = courier(p);
        // no contract type: refused; not a courier: refused; unknown e-mail: refused
        add(p.ownerToken(), Map.of("driverId", c.freelancerId(), "roleCode", "RELAY_POINT_DRIVER"), 422);
        add(p.ownerToken(), member("nobody-" + UUID.randomUUID() + "@example.org", "RELAY_OPERATOR"), 404);
        add(p.ownerToken(), Map.of("email", account(UUID.randomUUID()), "roleCode", "RELAY_POINT_DRIVER",
                "contractType", "PERMANENT"), 422);
        Map<String, Object> driver = add(p.ownerToken(), Map.of("driverId", c.freelancerId(),
                "roleCode", "RELAY_POINT_DRIVER", "contractType", "PERMANENT"), 201);
        assertThat(driver.get("contractType")).isEqualTo("PERMANENT");
        assertThat(assignments(c.user(), "RELAY_POINT_DRIVER")).isEqualTo(1);
        // the same person twice in the same role: 409
        add(p.ownerToken(), Map.of("driverId", c.freelancerId(), "roleCode", "RELAY_POINT_DRIVER",
                "contractType", "PERMANENT"), 409);

        String t = c.token();
        web.get().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isOk();
        web.get().uri(TEAM).headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isForbidden();
        web.post().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(t)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("registrationNumber", "ZZ-" + java.util.concurrent.ThreadLocalRandom.current().nextInt(1000, 9999) + "-IT", "brand", "Y", "model", "C", "yearOfManufacture", 2022,
                        "type", "MOTORCYCLE", "maxWeightKg", 60, "maxVolumeM3", 0.3)).exchange().expectStatus().isForbidden();
        web.get().uri(PROFILES + "/" + p.id() + "/pricing").headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isForbidden();

        // a courier put at the wheel by the fleet becomes an independent driver of the point, then leaves it on release
        Courier other = courier(p);
        Map<String, Object> vehicle = web.post().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(p.ownerToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("registrationNumber", "FL-" + java.util.concurrent.ThreadLocalRandom.current().nextInt(1000, 9999) + "-IT", "brand", "Yamaha", "model", "Crypton", "yearOfManufacture", 2022,
                        "type", "MOTORCYCLE", "maxWeightKg", 60, "maxVolumeM3", 0.3))
                .exchange().expectStatus().is2xxSuccessful().expectBody(MAP).returnResult().getResponseBody();
        web.post().uri(FLEET + "/vehicles/" + vehicle.get("id") + "/driver").headers(h -> h.setBearerAuth(p.ownerToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("driverId", other.freelancerId()))
                .exchange().expectStatus().is2xxSuccessful();
        assertThat(assignments(other.user(), "RELAY_POINT_DRIVER")).isEqualTo(1);
        List<Map<String, Object>> mine = web.get().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(other.token())).exchange()
                .expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(mine).extracting(v -> v.get("id")).containsExactly(vehicle.get("id"));
        // the first driver sees none of it
        List<Map<String, Object>> first = web.get().uri(FLEET + "/vehicles").headers(h -> h.setBearerAuth(t)).exchange()
                .expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(first).isEmpty();

        web.post().uri(FLEET + "/vehicles/" + vehicle.get("id") + "/driver/release").headers(h -> h.setBearerAuth(p.ownerToken()))
                .exchange().expectStatus().is2xxSuccessful();
        assertThat(assignments(other.user(), "RELAY_POINT_DRIVER")).isZero();
        // the permanent driver, added through the team, stays
        assertThat(assignments(c.user(), "RELAY_POINT_DRIVER")).isEqualTo(1);
    }

    @Test
    @DisplayName("two points are sealed from each other: owners, members and the team lists")
    void isolation() {
        Point a = openPoint("Relais A équipe");
        Point b = openPoint("Relais B équipe");
        UUID op = UUID.randomUUID();
        add(a.ownerToken(), member(account(op), "RELAY_OPERATOR"), 201);
        String t = memberToken(op, a);

        web.get().uri(PROFILES + "/" + b.id()).headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isForbidden();
        web.get().uri(PROFILES + "/" + b.id()).headers(h -> h.setBearerAuth(a.ownerToken())).exchange().expectStatus().isForbidden();
        web.get().uri(PROFILES + "/" + a.id()).headers(h -> h.setBearerAuth(b.ownerToken())).exchange().expectStatus().isForbidden();
        List<Map<String, Object>> teamB = web.get().uri(TEAM).headers(h -> h.setBearerAuth(b.ownerToken())).exchange()
                .expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody();
        assertThat(teamB).isEmpty();
        // a member of A is not a member of B, even with B's agency in his token
        web.get().uri(MINE).headers(h -> h.setBearerAuth(token(op, b.oid(), b.aid()))).exchange().expectStatus().isOk()
                .expectBody(MAP).consumeWith(r -> assertThat(r.getResponseBody().get("id")).isEqualTo(a.id()));
        // revoking a member of A through B's owner finds nothing
        Map<String, Object> memberOfA = web.get().uri(TEAM).headers(h -> h.setBearerAuth(a.ownerToken())).exchange()
                .expectStatus().isOk().expectBody(LIST).returnResult().getResponseBody().get(0);
        web.post().uri(TEAM + "/" + memberOfA.get("id") + "/revoke").headers(h -> h.setBearerAuth(b.ownerToken())).exchange()
                .expectStatus().isNotFound();
    }

    @Test
    @DisplayName("D-230: shipments at the counter follow the role (operator creates, manager and owner pay), per point")
    void counterShipmentsFollowTheRole() {
        Point p = openPoint("Relais envois");
        Point other = openPoint("Relais voisin");
        UUID op = UUID.randomUUID();
        UUID mgr = UUID.randomUUID();
        add(p.ownerToken(), member(account(op), "RELAY_OPERATOR"), 201);
        add(p.ownerToken(), member(account(mgr), "RELAY_POINT_MANAGER"), 201);
        String operator = memberToken(op, p);
        String manager = memberToken(mgr, p);
        String shipments = MINE + "/shipments";
        UUID unknown = UUID.randomUUID();

        // the whole team reads the shipments of the point (those published for its owner)
        for (String t : List.of(p.ownerToken(), operator, manager)) {
            web.get().uri(shipments).headers(h -> h.setBearerAuth(t)).exchange().expectStatus().isOk();
        }
        // creating is for the team: the permission is let through (what follows depends on the body, never a 403)
        for (String t : List.of(p.ownerToken(), operator, manager)) {
            web.post().uri(shipments + "/announcements").headers(h -> h.setBearerAuth(t))
                    .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of())
                    .exchange().expectStatus().value(st -> assertThat(st).isNotIn(401, 403));
        }
        // reading the applications and paying are for the owner and the managers only
        web.get().uri(shipments + "/" + unknown + "/responses").headers(h -> h.setBearerAuth(operator)).exchange()
                .expectStatus().isForbidden();
        web.post().uri(shipments + "/" + unknown + "/responses/" + unknown + "/selection/challenge")
                .headers(h -> h.setBearerAuth(operator)).contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of())
                .exchange().expectStatus().isForbidden();
        for (String t : List.of(p.ownerToken(), manager)) {
            // permission granted: the unknown shipment is a 404, not a refusal
            web.get().uri(shipments + "/" + unknown + "/responses").headers(h -> h.setBearerAuth(t)).exchange()
                    .expectStatus().isNotFound();
            web.post().uri(shipments + "/" + unknown + "/responses/" + unknown + "/selection/challenge")
                    .headers(h -> h.setBearerAuth(t)).contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of())
                    .exchange().expectStatus().isNotFound();
        }
        // somebody who works on no point at all, and the owner of another point's staff: nothing here
        web.get().uri(shipments).headers(h -> h.setBearerAuth(token(UUID.randomUUID(), null, null))).exchange()
                .expectStatus().isNotFound();
        web.get().uri(shipments).headers(h -> h.setBearerAuth(other.ownerToken())).exchange().expectStatus().isOk();
    }
}
