package com.yowyob.tiibntick.core.tp.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.tp.support.PostgisTestDatabase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Rating moderation on a real PostGIS migrated by the real tp changelog (including the new changeset). */
@Tag("integration")
@DisplayName("Rating moderation — PostGIS")
class RatingModerationIntegrationTest {

    static PostgisTestDatabase db;
    static RatingModerationService service;
    static final List<IAdminActionRecorder.AdminAction> JOURNAL = new ArrayList<>();
    static final UUID TENANT = UUID.randomUUID();
    static final UUID RATED = UUID.randomUUID();
    static final UUID ADMIN = UUID.randomUUID();

    @BeforeAll
    static void migrate() throws Exception {
        db = PostgisTestDatabase.start();
        db.migrate();
        service = new RatingModerationService(DatabaseClient.create(db.connectionFactory()));
        service.setJournal(a -> {
            JOURNAL.add(a);
            return Mono.empty();
        });
    }

    @AfterAll
    static void stop() throws Exception {
        if (db != null) {
            db.close();
        }
    }

    private UUID rating(double score, String mission) throws SQLException {
        UUID id = UUID.randomUUID();
        db.execute("INSERT INTO tnt_tp_ratings (id, tenant_id, rated_third_party_id, rater_actor_id, mission_id, score, comment)"
                + " VALUES ('" + id + "', '" + TENANT + "', '" + RATED + "', '" + UUID.randomUUID() + "', '" + mission
                + "', " + score + ", 'c')");
        return id;
    }

    private String profile() throws SQLException {
        try (Connection c = db.jdbc(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT average_rating, rating_count FROM tnt_client_profiles WHERE third_party_id = '"
                     + RATED + "'")) {
            rs.next();
            return rs.getString(1) + "/" + rs.getInt(2);
        }
    }

    @Test
    @DisplayName("removing a rating keeps the row, drops it from the profile figures, journals it, and refuses a repeat")
    void removeRecomputesAndIsJournaled() throws Exception {
        UUID five = rating(5.0, "m1");
        UUID one = rating(1.0, "m2");
        UUID four = rating(4.0, "m3");
        db.execute("INSERT INTO tnt_client_profiles (tenant_id, third_party_id, average_rating, rating_count) VALUES ('"
                + TENANT + "', '" + RATED + "', 3.3, 3)");

        StepVerifier.create(service.remove(one, ADMIN, "insulting comment")).expectNextCount(1).verifyComplete();

        assertThat(profile()).isEqualTo("4.5/2"); // (5 + 4) / 2
        assertThat(service.get(one).block()).containsEntry("moderation_reason", "insulting comment");
        assertThat(service.get(one).block().get("moderated_at")).isNotNull();
        assertThat(JOURNAL).hasSize(1);
        assertThat(JOURNAL.get(0).action()).isEqualTo("RATING_REMOVE");
        assertThat(JOURNAL.get(0).actorUserId()).isEqualTo(ADMIN);

        StepVerifier.create(service.remove(one, ADMIN, "again"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(409))
                .verify();
        assertThat(JOURNAL).hasSize(1);

        StepVerifier.create(service.remove(five, ADMIN, "spam")).expectNextCount(1).verifyComplete();
        StepVerifier.create(service.remove(four, ADMIN, "spam")).expectNextCount(1).verifyComplete();
        assertThat(profile()).isEqualTo("null/0"); // no rating left: no average
    }

    @Test
    @DisplayName("a reason is mandatory and an unknown rating is 404")
    void validation() {
        StepVerifier.create(service.remove(UUID.randomUUID(), ADMIN, " "))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400))
                .verify();
        StepVerifier.create(service.get(UUID.randomUUID()))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(404))
                .verify();
    }
}
