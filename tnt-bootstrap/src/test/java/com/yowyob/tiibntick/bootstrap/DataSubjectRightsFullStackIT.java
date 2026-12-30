package com.yowyob.tiibntick.bootstrap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** D-375: export and erasure of a person's data, asked by the person, decided by the administrator. */
@DisplayName("Rights of persons over their data (D-375) on the assembled application")
class DataSubjectRightsFullStackIT extends RolesFullStackITBase {

    @DynamicPropertySource
    static void enforceTheGate(DynamicPropertyRegistry registry) {
        registry.add("tnt.user.gate.mode", () -> "ENFORCE");
    }

    @Autowired DatabaseClient db;

    @SuppressWarnings("unchecked")
    private String ask(String bearer, String kind) {
        Map<String, Object> r = web.post().uri("/api/v1/users/me/data-requests").headers(h -> h.setBearerAuth(bearer))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("kind", kind)).exchange()
                .expectStatus().isCreated().expectBody(MAP).returnResult().getResponseBody();
        assertThat(r.get("status")).isEqualTo("PENDING");
        assertThat(r.get("overdue")).isEqualTo(false);
        return r.get("id").toString();
    }

    private void decide(String admin, String id, Object approve, String note, int status) {
        web.post().uri("/api/v1/admin/data-requests/" + id + "/decision").headers(h -> h.setBearerAuth(admin))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(note == null ? Map.of("approve", approve)
                        : Map.of("approve", approve, "note", note)).exchange().expectStatus().isEqualTo(status);
    }

    @Test
    @DisplayName("the person asks once per kind; the administrator decides with a reason; the export is the person's own")
    void exportFlow() {
        UUID person = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        String own = token(person), stranger = token(other), admin = token(ADMIN);
        web.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk();
        web.post().uri("/api/v1/users/me/support-message").headers(h -> h.setBearerAuth(own))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("body", "Bonjour")).exchange().expectStatus().isAccepted();

        web.post().uri("/api/v1/users/me/data-requests").headers(h -> h.setBearerAuth(own))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("kind", "NOPE")).exchange().expectStatus().isBadRequest();
        String id = ask(own, "EXPORT");
        web.post().uri("/api/v1/users/me/data-requests").headers(h -> h.setBearerAuth(own))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("kind", "EXPORT")).exchange().expectStatus().isEqualTo(409);

        web.get().uri("/api/v1/admin/data-requests").exchange().expectStatus().isUnauthorized();
        web.get().uri("/api/v1/admin/data-requests").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/data-requests?status=PENDING").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectBody(String.class).value(b -> assertThat(b).contains(id));
        decide(own, id, true, "validé par moi-même", 403);
        decide(admin, id, true, "court", 400);
        // the export is not readable before the decision
        web.get().uri("/api/v1/users/me/data-requests/" + id + "/export").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isNotFound();
        decide(admin, id, true, "Demande légitime de la personne", 200);
        decide(admin, id, true, "Demande légitime de la personne", 409);

        web.get().uri("/api/v1/users/me/data-requests/" + id + "/export").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk()
                .expectBody(String.class).value(json -> assertThat(json).contains(person.toString()).contains("\"account\":[")
                        .contains("Bonjour").contains("notHeldHere"));
        web.get().uri("/api/v1/users/me/data-requests/" + id + "/export").headers(h -> h.setBearerAuth(stranger)).exchange().expectStatus().isNotFound();
        web.get().uri("/api/v1/users/me/data-requests").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk()
                .expectBody(String.class).value(b -> assertThat(b).contains("COMPLETED"));
    }

    @Test
    @DisplayName("a refused erasure keeps the data; an approved one deletes what the Core may delete and says what it keeps")
    void erasureFlow() {
        UUID person = UUID.randomUUID();
        String own = token(person), admin = token(ADMIN);
        web.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk();
        web.post().uri("/api/v1/users/me/support-message").headers(h -> h.setBearerAuth(own))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of("body", "Mon message")).exchange().expectStatus().isAccepted();

        String first = ask(own, "ERASURE");
        decide(admin, first, false, "Litige ouvert, obligation de conservation", 200);
        assertThat(messages(person)).isEqualTo(1L);

        String second = ask(own, "ERASURE");   // a refused request does not block a new one
        decide(admin, second, true, "Plus aucun litige, effacement accepté", 200);
        assertThat(messages(person)).isZero();
        // the journal of sanctions and checks is append-only and stays
        assertThat(db.sql("SELECT count(*) AS n FROM tnt_actor.tnt_user WHERE user_id = :u").bind("u", person).map((r, m) -> r.get("n", Long.class))
                .one().block(WAIT)).isEqualTo(1L);
    }

    @Test
    @DisplayName("the Go account is exported and anonymised on an approved erasure")
    void goAccountIsExportedAndAnonymised() {
        UUID person = UUID.randomUUID();
        String own = token(person), admin = token(ADMIN);
        web.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk();
        db.sql("INSERT INTO gofp_users (core_user_id, first_name, last_name, email, phone, cni_number) "
                        + "VALUES (:u, 'Awa', 'Mbarga', :e, '+237600000000', 'CNI-123456') "
                        + "ON CONFLICT (core_user_id) DO UPDATE SET first_name = 'Awa', last_name = 'Mbarga', "
                        + "phone = '+237600000000', cni_number = 'CNI-123456'")
                .bind("u", person).bind("e", "awa+" + person + "@example.org").fetch().rowsUpdated().block(WAIT);

        String exportId = ask(own, "EXPORT");
        decide(admin, exportId, true, "Demande légitime de la personne", 200);
        web.get().uri("/api/v1/users/me/data-requests/" + exportId + "/export").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk()
                .expectBody(String.class).value(json -> assertThat(json).contains("\"goAccount\":[").contains("Mbarga")
                        .contains("CNI-123456").doesNotContain("password"));

        String erasureId = ask(own, "ERASURE");
        decide(admin, erasureId, true, "Plus aucun litige, effacement accepté", 200);
        var row = db.sql("SELECT first_name, last_name, email, phone, cni_number, status FROM gofp_users WHERE core_user_id = :u")
                .bind("u", person).map((r, m) -> String.join("|", r.get("first_name", String.class), r.get("last_name", String.class),
                        r.get("email", String.class), String.valueOf(r.get("phone", String.class)),
                        String.valueOf(r.get("cni_number", String.class)), r.get("status", String.class)))
                .one().block(WAIT);
        assertThat(row).startsWith("Deleted|person|erased+").endsWith("@invalid.local|null|null|ERASED").doesNotContain("Mbarga");
    }

    @Test
    @DisplayName("relay point owner contact, agency application, agency staff row and addresses are exported and erased")
    void otherProfilesAndAddressesAreExportedAndErased() {
        UUID person = UUID.randomUUID(), freelancer = UUID.randomUUID(), relay = UUID.randomUUID(), agency = UUID.randomUUID();
        UUID home = UUID.randomUUID(), shared = UUID.randomUUID(), other = UUID.randomUUID();
        String own = token(person), admin = token(ADMIN);
        String mail = "awa+" + person + "@example.org";
        web.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk();
        exec("INSERT INTO gofp_users (core_user_id, first_name, last_name, email, phone) VALUES (:u, 'Awa', 'Mbarga', :e, :ph) "
                + "ON CONFLICT (core_user_id) DO UPDATE SET first_name = 'Awa', last_name = 'Mbarga', email = :e, phone = :ph",
                Map.of("u", person, "e", mail, "ph", "+237611" + (100000 + person.hashCode() % 899999)));
        exec("INSERT INTO gofp_freelancers (core_freelancer_id, core_user_id) VALUES (:f, :u)", Map.of("f", freelancer, "u", person));
        exec("INSERT INTO gofp_relay_points (core_relay_point_id, core_freelancer_id, name, owner_first_name, owner_last_name, owner_email, owner_phone) "
                + "VALUES (:r, :f, 'Chez Awa', 'Awa', 'Mbarga', :e, '+237699999999')", Map.of("r", relay, "f", freelancer, "e", mail));
        exec("INSERT INTO agency_org.agencies (id, tenant_id, name, agency_code, type, registration_number, addr_city, addr_country, contact_email, contact_phone) "
                + "VALUES (:a, :t, 'Agence Awa', :c, 'AGENCY', :c, 'Douala', 'CM', 'a@example.org', '+237600000001')",
                Map.of("a", agency, "t", UUID.randomUUID(), "c", "A" + agency.toString().substring(0, 8)));
        exec("INSERT INTO agency_onboarding.onboarding_applications (tenant_id, agency_id, applicant_user_id, owner_name, owner_email, owner_phone, owner_national_id) "
                + "VALUES (:t, :a, :u, 'Awa Mbarga', :e, '+237600000002', 'NID-998877')", Map.of("t", UUID.randomUUID(), "a", agency, "u", person, "e", mail));
        exec("INSERT INTO agency_hr.staff_members (tenant_id, agency_id, full_name, phone, email, role) VALUES (:t, :a, 'Awa Mbarga', '+237600000003', :e, 'MANAGER')",
                Map.of("t", UUID.randomUUID(), "a", agency, "e", mail.toUpperCase()));
        exec("INSERT INTO tnt_geography.tnt_addresses (id, street, landmark, city, country, latitude, longitude) VALUES (:i, 'Rue des Palmiers', 'Pres du marche', 'Douala', 'CM', 4.05, 9.7)", Map.of("i", home));
        exec("INSERT INTO tnt_geography.tnt_addresses (id, street, city, country) VALUES (:i, 'Avenue Commune', 'Douala', 'CM')", Map.of("i", shared));
        exec("INSERT INTO tnt_geography.tnt_address_links (id, owner_id, address_id, label) VALUES (:l, :o, :a, 'home')", Map.of("l", UUID.randomUUID(), "o", person, "a", home));
        exec("INSERT INTO tnt_geography.tnt_address_links (id, owner_id, address_id, label) VALUES (:l, :o, :a, 'work')", Map.of("l", UUID.randomUUID(), "o", person, "a", shared));
        exec("INSERT INTO tnt_geography.tnt_address_links (id, owner_id, address_id, label) VALUES (:l, :o, :a, 'work')", Map.of("l", UUID.randomUUID(), "o", other, "a", shared));

        String exportId = ask(own, "EXPORT");
        decide(admin, exportId, true, "Demande légitime de la personne", 200);
        web.get().uri("/api/v1/users/me/data-requests/" + exportId + "/export").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk()
                .expectBody(String.class).value(json -> assertThat(json)
                        .contains("\"relayPointsOwned\":[").contains("Chez Awa").contains("+237699999999")
                        .contains("\"agencyOnboarding\":[").contains("NID-998877")
                        .contains("\"agencyStaff\":[").contains("MANAGER")
                        .contains("\"addresses\":[").contains("Rue des Palmiers"));

        String erasureId = ask(own, "ERASURE");
        decide(admin, erasureId, true, "Plus aucun litige, effacement accepté", 200);

        assertThat(one("SELECT coalesce(owner_first_name || owner_email || owner_phone, 'null') AS v FROM gofp_relay_points WHERE core_relay_point_id = :x", relay)).isEqualTo("null");
        assertThat(one("SELECT name AS v FROM gofp_relay_points WHERE core_relay_point_id = :x", relay)).isEqualTo("Chez Awa"); // the business stays
        assertThat(one("SELECT owner_name || '|' || owner_phone || '|' || coalesce(owner_national_id, 'null') AS v FROM agency_onboarding.onboarding_applications WHERE agency_id = :x", agency))
                .isEqualTo("Deleted person||null");
        assertThat(one("SELECT full_name || '|' || phone || '|' || email AS v FROM agency_hr.staff_members WHERE agency_id = :x", agency)).isEqualTo("Deleted person||");
        assertThat(one("SELECT coalesce(street, 'null') || '|' || city AS v FROM tnt_geography.tnt_addresses WHERE id = :x", home)).isEqualTo("null|Douala");
        assertThat(one("SELECT street AS v FROM tnt_geography.tnt_addresses WHERE id = :x", shared)).isEqualTo("Avenue Commune"); // still another person's
        assertThat(one("SELECT count(*)::text AS v FROM tnt_geography.tnt_address_links WHERE owner_id = :x", person)).isEqualTo("0");
        assertThat(one("SELECT count(*)::text AS v FROM tnt_geography.tnt_address_links WHERE owner_id = :x", other)).isEqualTo("1");
    }

    private void exec(String sql, Map<String, Object> params) {
        var spec = db.sql(sql);
        for (var e : params.entrySet()) {
            spec = spec.bind(e.getKey(), e.getValue());
        }
        spec.fetch().rowsUpdated().block(WAIT);
    }

    private String one(String sql, UUID x) {
        return db.sql(sql).bind("x", x).map((r, m) -> r.get("v", String.class)).one().block(WAIT);
    }

    private Long messages(UUID person) {
        return db.sql("SELECT count(*) AS n FROM tnt_actor.tnt_user_support_message WHERE user_id = :u").bind("u", person)
                .map((r, m) -> r.get("n", Long.class)).one().block(WAIT);
    }
}
