package com.yowyob.tiibntick.bootstrap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** D-376: a reviewer who opens the identity documents of a person leaves a line in the immutable journal. */
@DisplayName("Journal of the sensitive reads (D-376) on the assembled application")
class SensitiveReadJournalFullStackIT extends RolesFullStackITBase {

    @Test
    @DisplayName("reading the KYC submissions of an actor is journaled with who, what and when")
    void kycReadIsJournaled() {
        String admin = token(ADMIN);
        UUID actor = UUID.randomUUID();
        web.get().uri("/api/v1/kyc/" + actor + "/submissions").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk();
        web.get().uri("/api/v1/admin/audit?action=READ_KYC_SUBMISSIONS").headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isOk().expectBody(String.class)
                .value(b -> assertThat(b).contains("READ_KYC_SUBMISSIONS").contains(actor.toString()).contains(ADMIN.toString()));
        // the journal is for the platform administrator only
        web.get().uri("/api/v1/admin/audit").headers(h -> h.setBearerAuth(token(UUID.randomUUID()))).exchange().expectStatus().isForbidden();
    }
}
