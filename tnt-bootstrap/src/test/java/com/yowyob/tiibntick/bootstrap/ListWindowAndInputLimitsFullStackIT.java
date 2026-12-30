package com.yowyob.tiibntick.bootstrap;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * SEC-014 / SEC-015 / REA-017 on the assembled application: a list route serves a bounded window whatever the table
 * holds (and a caller cannot lift the ceiling), pages of one list never overlap, the administration directory is cut in
 * SQL (filters, search and total), and an oversize text in a request body is a 400 instead of a database error.
 */
@DisplayName("List windows, SQL-cut directory and input size limits on the assembled application")
class ListWindowAndInputLimitsFullStackIT extends RolesFullStackITBase {

    private static final String RUN = UUID.randomUUID().toString().substring(0, 8);

    @BeforeEach
    @AfterEach
    void clean() {
        db.sql("DELETE FROM gofp_clients WHERE core_user_id IN (SELECT core_user_id FROM gofp_users WHERE email LIKE 'it-window-%')")
                .fetch().rowsUpdated().block(WAIT);
        db.sql("DELETE FROM gofp_users WHERE email LIKE 'it-window-%'").fetch().rowsUpdated().block(WAIT);
    }

    private void seedUsers(int n) {
        db.sql("INSERT INTO gofp_users (core_user_id, first_name, last_name, email, status, is_active) "
                        + "SELECT gen_random_uuid(), 'It', 'Window' || g, 'it-window-' || g || '-" + RUN + "@example.org', 'ACTIVE', true "
                        + "FROM generate_series(1, " + n + ") g")
                .fetch().rowsUpdated().block(WAIT);
    }

    @Test
    @DisplayName("SEC-014: 250 rows, the route serves 100 by default, never more than 200, and pages do not overlap")
    void aListRouteIsBoundedAndPagesDoNotOverlap() {
        seedUsers(250);
        String admin = token(ADMIN);

        web.get().uri("/api/v1/gofp/users").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectHeader().valueEquals("X-Page-Limit", "100")
                .expectHeader().valueEquals("X-Page-Offset", "0")
                .expectHeader().valueEquals("X-Has-More", "true")
                .expectBody(LIST).value(l -> assertThat(l).hasSize(100));

        // asking for far more is lowered to the ceiling
        web.get().uri("/api/v1/gofp/users?limit=100000").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectHeader().valueEquals("X-Page-Limit", "200")
                .expectBody(LIST).value(l -> assertThat(l).hasSize(200));

        // two consecutive windows of the same list never share a row
        Set<Object> ids = new HashSet<>();
        for (int offset : new int[]{0, 100, 200}) {
            List<Map<String, Object>> page = web.get().uri("/api/v1/gofp/users?limit=100&offset=" + offset)
                    .headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk().expectBody(LIST)
                    .returnResult().getResponseBody();
            assertThat(page).isNotEmpty();
            page.forEach(row -> assertThat(ids.add(row.get("id"))).as("row %s repeated", row.get("id")).isTrue());
        }
        assertThat(ids.size()).isGreaterThanOrEqualTo(250);
    }

    @Test
    @DisplayName("REA-017: the administration directory filters, searches and counts in SQL")
    void theDirectoryIsCutInSql() {
        seedUsers(3);
        db.sql("INSERT INTO gofp_clients (core_client_id, core_user_id, status) "
                        + "SELECT gen_random_uuid(), core_user_id, 'ACTIVE' FROM gofp_users WHERE email LIKE 'it-window-%-" + RUN + "@example.org'")
                .fetch().rowsUpdated().block(WAIT);
        String admin = token(ADMIN);

        // search on the person's e-mail, status filter, total behind the filters
        web.get().uri("/api/v1/admin/tnt-go-freelancer/clients?q=IT-WINDOW-2-" + RUN + "&status=active&size=5")
                .headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectHeader().valueEquals("X-Total-Count", "1")
                .expectBody(LIST).value(l -> {
                    assertThat(l).hasSize(1);
                    assertThat(l.get(0)).containsEntry("status", "ACTIVE");
                });
        web.get().uri("/api/v1/admin/tnt-go-freelancer/clients?q=it-window&size=2&page=1")
                .headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectHeader().value("X-Total-Count", v -> assertThat(Long.parseLong(v)).isGreaterThanOrEqualTo(3))
                .expectBody(LIST).value(l -> assertThat(l).hasSizeLessThanOrEqualTo(2));
        // the other two populations (joins on the delivery persons and the users) run on the real schema
        for (String route : new String[]{"/freelancers?status=PENDING&q=" + RUN, "/relay-points?status=APPROVED&q=" + RUN,
                "/freelancers?q=it-window-1"}) {
            web.get().uri("/api/v1/admin/tnt-go-freelancer" + route).headers(h -> h.setBearerAuth(admin)).exchange()
                    .expectStatus().isOk().expectHeader().exists("X-Total-Count");
        }
        // the dashboard counts come from GROUP BY queries
        web.get().uri("/api/v1/admin/tnt-go-freelancer/stats").headers(h -> h.setBearerAuth(admin)).exchange();
    }

    @Test
    @DisplayName("SEC-015: an oversize text is a 400 before anything runs; a normal one is not refused by validation")
    void anOversizeTextIsRefusedWith400() {
        UUID user = UUID.randomUUID();
        String token = token(user);
        String path = "/api/v1/disputes/" + UUID.randomUUID() + "/comments";
        String tooLong = "x".repeat(6_000);

        web.post().uri(path).headers(h -> h.setBearerAuth(token)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("authorId", user.toString(), "authorType", "CLAIMANT", "content", tooLong,
                        "isInternal", false))
                .exchange().expectStatus().isBadRequest();

        // within the limit the request goes on to the dispute lookup (not a 400 from validation)
        web.post().uri(path).headers(h -> h.setBearerAuth(token)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("authorId", user.toString(), "authorType", "CLAIMANT", "content", "hello",
                        "isInternal", false))
                .exchange().expectStatus().value(s -> assertThat(s).isNotEqualTo(400));

        // a photo that is not a 2 MB data URL: the field limit is 2 000 000 characters
        web.post().uri("/api/v1/disputes/" + UUID.randomUUID() + "/evidences")
                .headers(h -> h.setBearerAuth(token)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("submittedBy", user.toString(), "submitterType", "CLAIMANT", "evidenceType", "PHOTO",
                        "fileKey", "k".repeat(1_500), "description", "d"))
                .exchange().expectStatus().isBadRequest();
    }
}
