package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder.AdminAction;
import com.yowyob.tiibntick.core.administration.support.PostgisTestDatabase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.test.StepVerifier;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The admin journal on a real PostGIS migrated by the real master changelog: append, search, and immutability. */
@Tag("integration")
@DisplayName("Admin actions journal — append-only on PostGIS")
class AdminActionJournalIntegrationTest {

    static PostgisTestDatabase db;
    static AdminActionJournal journal;
    static final UUID ADMIN = UUID.randomUUID();
    static final UUID OTHER_ADMIN = UUID.randomUUID();
    static final UUID TENANT = UUID.randomUUID();

    @BeforeAll
    static void migrate() throws Exception {
        db = PostgisTestDatabase.start();
        db.migrate();
        journal = new AdminActionJournal(DatabaseClient.create(db.connectionFactory()));
    }

    @AfterAll
    static void stop() throws Exception {
        if (db != null) {
            db.close();
        }
    }

    @Test
    @DisplayName("an action is recorded and found by actor, object, action and period; newest first; paged")
    void recordAndSearch() {
        StepVerifier.create(journal.record(new AdminAction(ADMIN, "DELIVERY_CANCEL", "DELIVERY", "d-1", TENANT,
                "client unreachable", Map.of("previousStatus", "PICKED_UP")))).verifyComplete();
        StepVerifier.create(journal.record(new AdminAction(OTHER_ADMIN, "ESCROW_REFUND", "ESCROW", "d-2", null,
                "dispute won", null))).verifyComplete();

        var all = journal.search(null, null, null, null, null, null, 0, 50).block();
        assertThat(all).hasSizeGreaterThanOrEqualTo(2);
        assertThat(all.get(0)).containsEntry("action", "ESCROW_REFUND"); // newest first

        var mine = journal.search(ADMIN, null, null, null, null, null, 0, 50).block();
        assertThat(mine).hasSize(1);
        assertThat(mine.get(0)).containsEntry("object_id", "d-1").containsEntry("reason", "client unreachable")
                .containsEntry("object_tenant_id", TENANT);
        assertThat((String) mine.get(0).get("details")).contains("PICKED_UP");

        assertThat(journal.search(null, "ESCROW_REFUND", "ESCROW", "d-2", Instant.now().minusSeconds(60),
                Instant.now().plusSeconds(60), 0, 50).block()).hasSize(1);
        assertThat(journal.search(null, null, null, null, Instant.now().plusSeconds(3600), null, 0, 50).block())
                .isEmpty();
        assertThat(journal.search(null, null, null, null, null, null, 1, 1).block()).hasSize(1);
    }

    @Test
    @DisplayName("an incomplete action is ignored, never an error")
    void incompleteIsIgnored() {
        StepVerifier.create(journal.record(new AdminAction(null, "X", "Y", "z", null, null, null))).verifyComplete();
        StepVerifier.create(journal.record(null)).verifyComplete();
    }

    @Test
    @DisplayName("the database refuses to update or delete a recorded action")
    void immutable() throws SQLException {
        journal.record(new AdminAction(ADMIN, "IMMUTABLE_CHECK", "TEST", "t-1", null, "r", null)).block();
        try (Connection c = db.jdbc(); Statement st = c.createStatement()) {
            assertThatThrownBy(() -> st.executeUpdate(
                    "UPDATE administration.tnt_admin_actions SET reason = 'tampered' WHERE action = 'IMMUTABLE_CHECK'"))
                    .hasMessageContaining("append-only");
            assertThatThrownBy(() -> st.executeUpdate(
                    "DELETE FROM administration.tnt_admin_actions WHERE action = 'IMMUTABLE_CHECK'"))
                    .hasMessageContaining("append-only");
        }
    }
}
