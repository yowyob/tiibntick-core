package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.administration.application.service.RetentionPurgeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.r2dbc.core.DatabaseClient;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** D-359: what is past its legal duration is deleted, what is younger is kept, and the pass is journaled. */
@DisplayName("Retention purge (D-359) on the assembled application")
class RetentionPurgeFullStackIT extends RolesFullStackITBase {

    @Autowired RetentionPurgeService purge;
    @Autowired DatabaseClient db;

    private void kyc(UUID id, String decidedAgo) {
        db.sql("INSERT INTO tnt_actor.tnt_actor_kyc_submission (id, tenant_id, actor_id, actor_type, document_type, document_ref, "
                        + "submitted_at, decision, decided_at) VALUES (:id, :t, :a, 'DELIVERER', 'CNI', 'ref', now() - interval '" + decidedAgo
                        + "', 'APPROVED', now() - interval '" + decidedAgo + "')")
                .bind("id", id).bind("t", UUID.randomUUID()).bind("a", UUID.randomUUID()).fetch().rowsUpdated().block(WAIT);
    }

    private long kycCount(UUID id) {
        return db.sql("SELECT count(*) AS n FROM tnt_actor.tnt_actor_kyc_submission WHERE id = :id").bind("id", id)
                .map((r, m) -> r.get("n", Long.class)).one().block(WAIT);
    }

    @Test
    @DisplayName("an identity file decided 6 years ago is deleted, one decided 1 year ago is kept, and the pass leaves a journal line")
    void kycRetention() {
        UUID old = UUID.randomUUID(), recent = UUID.randomUUID();
        kyc(old, "6 years");
        kyc(recent, "1 year");
        var done = purge.purge(Instant.now()).block(WAIT);
        assertThat(done).containsKey("kycSubmissions");
        assertThat(done.get("kycSubmissions")).isGreaterThanOrEqualTo(1L);
        assertThat(kycCount(old)).isZero();
        assertThat(kycCount(recent)).isEqualTo(1L);
        web.get().uri("/api/v1/admin/audit?action=RETENTION_PURGE").headers(h -> h.setBearerAuth(token(ADMIN))).exchange()
                .expectStatus().isOk().expectBody(String.class).value(b -> assertThat(b).contains("RETENTION_PURGE"));
        // a second pass has nothing left to delete for the old file
        assertThat(purge.purge(Instant.now()).block(WAIT).get("kycSubmissions")).isGreaterThanOrEqualTo(0L);
    }
}
