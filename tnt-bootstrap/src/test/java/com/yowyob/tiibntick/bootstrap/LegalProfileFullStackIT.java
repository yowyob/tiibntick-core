package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.billing.invoice.application.port.out.LegalProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-381: the legal profile per country, seeded by the changeset (Cameroon confirmed, the others to be confirmed),
 * read by the invoice and changed by the platform administrator only, with a reason.
 */
@DisplayName("Legal profile per country (D-381) on the assembled application")
class LegalProfileFullStackIT extends RolesFullStackITBase {

    @Autowired LegalProfileRepository profiles;

    @Test
    @DisplayName("seeded profiles are readable; Cameroon is confirmed at 19.25 %, the others wait for their accounting")
    void seededProfiles() {
        var cm = profiles.findByCountry("cm").block(java.time.Duration.ofSeconds(20));
        assertThat(cm).isNotNull();
        assertThat(cm.vatRatePercent()).isEqualByComparingTo("19.25");
        assertThat(cm.taxIdLabel()).isEqualTo("NIU");
        assertThat(cm.confirmed()).isTrue();
        var ga = profiles.findByCountry("GA").block(java.time.Duration.ofSeconds(20));
        assertThat(ga).isNotNull();
        assertThat(ga.confirmed()).isFalse();
        assertThat(profiles.findByCountry("ZZ").block(java.time.Duration.ofSeconds(20))).isNull();
    }

    @Test
    @DisplayName("the routes are for the administrator; a change needs a reason and is kept")
    void adminRoutes() {
        String admin = token(ADMIN);
        String user = token(UUID.randomUUID());
        web.get().uri("/api/v1/admin/legal-profiles").exchange().expectStatus().isUnauthorized();
        web.get().uri("/api/v1/admin/legal-profiles").headers(h -> h.setBearerAuth(user)).exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/legal-profiles").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectBody(String.class).value(b -> assertThat(b).contains("\"countryCode\":\"CM\"").contains("\"countryCode\":\"GA\""));

        Map<String, Object> body = new java.util.HashMap<>(Map.of("countryName", "Rwanda", "taxIdLabel", "TIN",
                "vatName", "TVA Rwanda", "vatCode", "RW-TVA-1800", "vatRatePercent", 18, "defaultCurrency", "RWF",
                "footerText", "Mention du Rwanda.", "confirmed", false));
        web.put().uri("/api/v1/admin/legal-profiles/RW").headers(h -> h.setBearerAuth(user))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange().expectStatus().isForbidden();
        web.put().uri("/api/v1/admin/legal-profiles/RW").headers(h -> h.setBearerAuth(admin))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange().expectStatus().isBadRequest();
        body.put("reason", "Taux communiqué par la comptabilité locale");
        web.put().uri("/api/v1/admin/legal-profiles/RW").headers(h -> h.setBearerAuth(admin))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange().expectStatus().isOk()
                .expectBody(String.class).value(b -> assertThat(b).contains("\"countryCode\":\"RW\"").contains("RW-TVA-1800"));
        assertThat(profiles.findByCountry("RW").block(java.time.Duration.ofSeconds(20)).vatRatePercent()).isEqualByComparingTo("18");

        body.put("vatRatePercent", 150);
        web.put().uri("/api/v1/admin/legal-profiles/RW").headers(h -> h.setBearerAuth(admin))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange().expectStatus().isBadRequest();
    }
}
