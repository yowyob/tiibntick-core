package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility;
import com.yowyob.tiibntick.core.auth.domain.exception.TermsRequiredException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** D-377 on the assembled application: the administrator publishes a terms version; sensitive actions ask for it. */
@DisplayName("Terms of use: published by the administrator, asked before a sensitive action, accepted by the person")
class TermsGateFullStackIT extends RolesFullStackITBase {

    @Autowired IAccountEligibility eligibility;

    @Test
    void publishedVersionIsAskedUntilAccepted() {
        String admin = token(ADMIN);
        UUID person = UUID.randomUUID();
        String own = token(person);
        // the database of the container outlives a run: start from "nothing published" whatever an earlier run left
        web.put().uri("/api/v1/admin/terms").headers(h -> h.setBearerAuth(admin)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("version", "", "reason", "start of test")).exchange().expectStatus().isOk();
        web.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(own)).exchange().expectStatus().isOk();

        // an ordinary account cannot publish; a bad version or a missing reason is refused
        web.put().uri("/api/v1/admin/terms").headers(h -> h.setBearerAuth(own)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("version", "2027-01", "reason", "new terms")).exchange().expectStatus().isForbidden();
        web.put().uri("/api/v1/admin/terms").headers(h -> h.setBearerAuth(admin)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("version", "bad version", "reason", "new terms")).exchange().expectStatus().isBadRequest();
        web.put().uri("/api/v1/admin/terms").headers(h -> h.setBearerAuth(admin)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("version", "2027-01")).exchange().expectStatus().isBadRequest();

        // nothing published: nothing asked
        eligibility.requireTerms(person, TENANT).block(WAIT);

        web.put().uri("/api/v1/admin/terms").headers(h -> h.setBearerAuth(admin)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("version", "2027-01", "reason", "new terms")).exchange().expectStatus().isOk()
                .expectBody(MAP).value(b -> assertThat(b.get("currentVersion")).isEqualTo("2027-01"));

        // the cache of the service is invalidated by the change: the very next check asks for the version
        assertThatThrownBy(() -> eligibility.requireTerms(person, TENANT).block(WAIT))
                .isInstanceOf(TermsRequiredException.class)
                .satisfies(e -> assertThat(((TermsRequiredException) e).termsVersion()).isEqualTo("2027-01"));

        web.post().uri("/api/v1/users/me/terms").headers(h -> h.setBearerAuth(own)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("version", "2027-01")).exchange().expectStatus().isOk();
        eligibility.requireTerms(person, TENANT).block(WAIT);

        web.get().uri("/api/v1/admin/terms").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectBody(MAP).value(b -> {
                    assertThat(b.get("currentVersion")).isEqualTo("2027-01");
                    assertThat(((Number) b.get("acceptedCurrent")).longValue()).isGreaterThanOrEqualTo(1L);
                });
        assertThat(db.sql("SELECT count(*) AS n FROM administration.tnt_admin_actions WHERE action = 'PLATFORM_TERMS_VERSION_CHANGED'")
                .fetch().one().block(WAIT).get("n")).isNotNull().satisfies(n -> assertThat(((Number) n).longValue()).isGreaterThanOrEqualTo(1L));

        // leave the tenant as it was found: other tests of the same container ask nothing
        web.put().uri("/api/v1/admin/terms").headers(h -> h.setBearerAuth(admin)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("version", "", "reason", "end of test")).exchange().expectStatus().isOk();
    }
}
