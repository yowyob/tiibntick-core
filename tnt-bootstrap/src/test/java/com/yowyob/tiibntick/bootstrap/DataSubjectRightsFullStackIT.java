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

    private Long messages(UUID person) {
        return db.sql("SELECT count(*) AS n FROM tnt_actor.tnt_user_support_message WHERE user_id = :u").bind("u", person)
                .map((r, m) -> r.get("n", Long.class)).one().block(WAIT);
    }
}
