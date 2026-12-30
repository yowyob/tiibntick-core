package com.yowyob.tiibntick.bootstrap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The administration routes of the person registry and of the automatic sending system, and the person's own view,
 * answered by the real assembled application (real security chains and permission aspect, real services on
 * PostgreSQL): no token is a 401, an ordinary account a 403, the platform administrator a 200 with the shape the
 * administration platform reads. A sanction closes the person's own routes at once, the support door stays open.
 */
@DisplayName("Administration routes on the assembled application: persons, notification engine, users/me")
class AdminRoutesFullStackIT extends RolesFullStackITBase {

    /** The gate refuses in ENFORCE mode only; the application default is OBSERVE (rollout switch, D-262). */
    @DynamicPropertySource
    static void enforceTheGate(DynamicPropertyRegistry registry) {
        registry.add("tnt.user.gate.mode", () -> "ENFORCE");
    }

    private static final String[] ENGINE_READS = {"/settings", "/rules", "/outbox", "/stats"};

    @Test
    @DisplayName("without a token every route is a 401; an ordinary account is refused 403; the administrator reads them")
    void everyAdministrationRouteIsGuarded() {
        UUID ordinary = UUID.randomUUID();
        String admin = token(ADMIN);
        String user = token(ordinary);

        web.get().uri("/api/v1/users/me").exchange().expectStatus().isUnauthorized();
        web.get().uri("/api/v1/admin/persons").exchange().expectStatus().isUnauthorized();
        web.get().uri("/api/v1/admin/persons/" + ordinary).exchange().expectStatus().isUnauthorized();
        for (String route : ENGINE_READS) {
            web.get().uri("/api/v1/admin/notification-engine" + route).exchange().expectStatus().isUnauthorized();
            web.get().uri("/api/v1/admin/notification-engine" + route).headers(h -> h.setBearerAuth(user)).exchange()
                    .expectStatus().isForbidden();
            web.get().uri("/api/v1/admin/notification-engine" + route).headers(h -> h.setBearerAuth(admin)).exchange()
                    .expectStatus().isOk();
        }
        web.get().uri("/api/v1/admin/persons").headers(h -> h.setBearerAuth(user)).exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/persons/support-messages").headers(h -> h.setBearerAuth(user)).exchange()
                .expectStatus().isForbidden();

        // the person's own view: found, standing ACTIVE, no name nor e-mail
        web.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(user)).exchange().expectStatus().isOk()
                .expectBody(MAP).value(b -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) b.get("data");
                    assertThat(data.get("userId")).isEqualTo(ordinary.toString());
                    assertThat(data.get("status")).isEqualTo("ACTIVE");
                    assertThat(data).doesNotContainKeys("firstName", "lastName", "email", "phone");
                });
        // the registry lists the person once seen, and the file carries the first lines of history
        web.get().uri("/api/v1/admin/persons?userId=" + ordinary).headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isOk().expectBody(LIST).value(l -> {
                    assertThat(l).hasSize(1);
                    assertThat(l.get(0).get("userId")).isEqualTo(ordinary.toString());
                    assertThat(l.get(0).get("status")).isEqualTo("ACTIVE");
                });
        web.get().uri("/api/v1/admin/persons/" + ordinary).headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isOk().expectBody(MAP).value(b -> assertThat(b).containsKeys("person", "history"));
        web.get().uri("/api/v1/admin/persons/" + UUID.randomUUID()).headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isNotFound();
        web.get().uri("/api/v1/admin/persons?status=NOPE").headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isBadRequest();
        // an unknown settings change without a reason is refused, not applied
        web.put().uri("/api/v1/admin/notification-engine/rules").headers(h -> h.setBearerAuth(user))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON).bodyValue(Map.of())
                .exchange().expectStatus().isForbidden();
    }

    @Test
    @DisplayName("BOOT-003: the operations endpoints are for the administrator only; the public info route lists no variable")
    void actuatorIsForTheAdministrator() {
        String admin = token(ADMIN);
        String user = token(UUID.randomUUID());
        for (String route : new String[]{"/actuator/loggers", "/actuator/metrics", "/actuator/tnt-modules"}) {
            web.get().uri(route).exchange().expectStatus().isUnauthorized();
            web.get().uri(route).headers(h -> h.setBearerAuth(user)).exchange().expectStatus().isForbidden();
            web.get().uri(route).headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk();
        }
        // not exposed at all any more
        web.get().uri("/actuator/env").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isNotFound();
        web.get().uri("/actuator/beans").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isNotFound();
        // the public routes stay public and carry no list of variables
        web.get().uri("/actuator/health").exchange().expectStatus().value(c -> assertThat(c).isIn(200, 503));
        web.get().uri("/actuator/info").exchange().expectStatus().isOk().expectBody(String.class)
                .value(b -> assertThat(b).doesNotContain("requiredEnvVars").doesNotContain("missingEnvVars"));
    }

    @Test
    @DisplayName("MET-011: accepting the terms records the version and the date, once per version, with a history line")
    void acceptingTheTerms() {
        UUID person = UUID.randomUUID();
        String own = token(person);
        web.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk();

        web.post().uri("/api/v1/users/me/terms").headers(h -> h.setBearerAuth(own))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON).bodyValue(Map.of("version", "bad version"))
                .exchange().expectStatus().isBadRequest();
        for (int i = 0; i < 2; i++) { // the second call, same version: nothing more is written
            web.post().uri("/api/v1/users/me/terms").headers(h -> h.setBearerAuth(own))
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON).bodyValue(Map.of("version", "2026-12"))
                    .exchange().expectStatus().isOk().expectBody(MAP).value(b -> {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) b.get("data");
                        assertThat(data.get("termsVersion")).isEqualTo("2026-12");
                        assertThat(data.get("termsAcceptedAt")).isNotNull();
                    });
        }
        web.post().uri("/api/v1/users/me/terms").headers(h -> h.setBearerAuth(own))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON).bodyValue(Map.of("version", "2027-01"))
                .exchange().expectStatus().isOk();
        assertThat(db.sql("SELECT string_agg(coalesce(from_value,'-') || '>' || to_value, ',' ORDER BY at, to_value) AS h "
                + "FROM tnt_actor.tnt_user_history WHERE user_id = :u AND kind = 'TERMS'").bind("u", person)
                .fetch().one().block(WAIT).get("h")).isEqualTo("->2026-12,2026-12>2027-01");
    }

    @Test
    @DisplayName("a sanction closes the person's routes at once (403 ACCOUNT_BANNED), the support door stays open, "
            + "lifting lets the person back")
    void sanctionAndLift() {
        UUID person = UUID.randomUUID();
        String admin = token(ADMIN);
        String own = token(person);

        web.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk();
        web.post().uri("/api/v1/admin/persons/" + person + "/sanction").headers(h -> h.setBearerAuth(admin))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("status", "BANNED", "reason", "IT regression", "immediate", true))
                .exchange().expectStatus().isOk().expectBody(MAP).value(b -> assertThat(b.get("status")).isEqualTo("BANNED"));
        web.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isForbidden()
                .expectBody(MAP).value(b -> {
                    assertThat(b.get("code")).isEqualTo("ACCOUNT_BANNED");
                    assertThat(b.get("support")).isEqualTo("/api/v1/users/me/support-message");
                });
        web.post().uri("/api/v1/users/me/support-message").headers(h -> h.setBearerAuth(own))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON).bodyValue(Map.of("body", "IT: please review"))
                .exchange().expectStatus().isAccepted();
        web.get().uri("/api/v1/admin/persons/support-messages").headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isOk().expectBody(LIST).value(l -> assertThat(l)
                        .anyMatch(m -> person.toString().equals(String.valueOf(m.get("userId")))));
        web.post().uri("/api/v1/admin/persons/" + person + "/lift").headers(h -> h.setBearerAuth(admin))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON).bodyValue(Map.of("reason", "IT closed"))
                .exchange().expectStatus().isOk();
        web.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk();
        web.get().uri("/api/v1/admin/persons/" + person).headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectBody(MAP).value(b -> {
                    @SuppressWarnings("unchecked")
                    java.util.List<Object> history = (java.util.List<Object>) b.get("history");
                    assertThat(history).hasSizeGreaterThanOrEqualTo(2);
                });
    }
}
