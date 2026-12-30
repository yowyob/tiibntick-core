package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.GofpUserR2dbcRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.r2dbc.autoconfigure.DataR2dbcAutoConfiguration;
import org.springframework.boot.r2dbc.autoconfigure.R2dbcAutoConfiguration;
import org.springframework.boot.r2dbc.autoconfigure.R2dbcTransactionManagerAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * The SQL of "the parcels sent to me" (LA-1ter, D-310) on a real Postgres: the changeset's own SQL file is applied on
 * the tables as they were before it, then the lookup of needs by recipient e-mail (case, spaces, order, window, only
 * needs that already have a delivery) and the case-insensitive lookup of an account by e-mail are run for real.
 */
@SpringBootTest(classes = IncomingParcelsSqlIntegrationTest.TestConfig.class)
@Testcontainers
@Tag("integration")
@DisplayName("Parcels sent to me — SQL on a real Postgres")
class IncomingParcelsSqlIntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(20);
    private static final String MIGRATION =
            "src/main/resources/db/changelog/20261224_la1ter_need_recipient_email_and_incoming_indexes.sql";

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_gofp_incoming_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    @BeforeAll
    static void schema() throws Exception {
        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement st = c.createStatement()) {
            // the tables as they are before the changeset (only the columns this lookup touches)
            st.execute("CREATE TABLE delivery_needs (id UUID PRIMARY KEY, user_id UUID NOT NULL, title VARCHAR(255) NOT NULL, "
                    + "delivery_address_id UUID, target_relay_point_id UUID, sender_first_name VARCHAR(120), "
                    + "sender_last_name VARCHAR(120), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            st.execute("CREATE TABLE deliveries (id UUID PRIMARY KEY, delivery_need_id UUID)");
            st.execute("CREATE TABLE gofp_users (id UUID PRIMARY KEY, core_user_id UUID NOT NULL UNIQUE, "
                    + "first_name VARCHAR(100) NOT NULL, last_name VARCHAR(100) NOT NULL, email VARCHAR(255) NOT NULL UNIQUE, "
                    + "phone VARCHAR(30), cni_number VARCHAR(50), nui VARCHAR(50), profile_photo_url VARCHAR(500), "
                    + "status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE', is_active BOOLEAN NOT NULL DEFAULT TRUE, role VARCHAR(50), "
                    + "address_id UUID, created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW())");
            String migration = Files.readString(Path.of(MIGRATION));
            st.execute(migration);
            st.execute(migration);   // idempotent: a second run changes nothing and fails nothing
        }
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.r2dbc.url", () -> "r2dbc:postgresql://" + POSTGRES.getHost() + ":"
                + POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT) + "/" + POSTGRES.getDatabaseName());
        r.add("spring.r2dbc.username", POSTGRES::getUsername);
        r.add("spring.r2dbc.password", POSTGRES::getPassword);
    }

    @Autowired DatabaseClient db;
    @Autowired GofpUserR2dbcRepository userRepository;

    private UUID need(String recipientEmail, String title, String createdAt, boolean withDelivery) {
        UUID need = UUID.randomUUID();
        var insert = db.sql("INSERT INTO delivery_needs (id, user_id, title, recipient_email, created_at) "
                        + "VALUES (:id, :u, :t, CAST(:e AS VARCHAR), CAST(:c AS TIMESTAMP))")
                .bind("id", need).bind("u", UUID.randomUUID()).bind("t", title).bind("c", createdAt);
        (recipientEmail == null ? insert.bindNull("e", String.class) : insert.bind("e", recipientEmail))
                .fetch().rowsUpdated().block(WAIT);
        if (withDelivery) {
            db.sql("INSERT INTO deliveries (id, delivery_need_id) VALUES (:d, :n)")
                    .bind("d", UUID.randomUUID()).bind("n", need).fetch().rowsUpdated().block(WAIT);
        }
        return need;
    }

    private List<String> titlesFor(String email, int limit, long offset) {
        return new R2dbcIncomingParcelQuery(db).findSentTo(email, limit, offset)
                .map(r -> r.title()).collectList().block(WAIT);
    }

    @Test
    @DisplayName("the e-mail matches without case nor spaces; newest first; other addresses, no e-mail and no delivery are left out")
    void findsTheNeedsSentToAnEmail() {
        need("marie@example.org", "mine-old", "2026-12-01 10:00:00", true);
        need("  MARIE@Example.ORG ", "mine-new", "2026-12-20 10:00:00", true);
        need("Marie@example.org", "mine-mid", "2026-12-10 10:00:00", true);
        need("marie@example.org", "mine-but-no-courier-yet", "2026-12-22 10:00:00", false);
        need("marie.dupont@example.org", "someone-else", "2026-12-21 10:00:00", true);
        need(null, "no-email", "2026-12-21 11:00:00", true);

        assertThat(titlesFor("Marie@Example.org", 10, 0)).containsExactly("mine-new", "mine-mid", "mine-old");
        assertThat(titlesFor("marie@example.org", 10, 0)).containsExactly("mine-new", "mine-mid", "mine-old");
        assertThat(titlesFor("nobody@example.org", 10, 0)).isEmpty();
        assertThat(titlesFor("  ", 10, 0)).isEmpty();
    }

    @Test
    @DisplayName("limit and offset cut the list in stable pages")
    void windowing() {
        for (int i = 1; i <= 5; i++) {
            need("paged@example.org", "p" + i, "2026-11-0" + i + " 08:00:00", true);
        }

        assertThat(titlesFor("paged@example.org", 3, 0)).containsExactly("p5", "p4", "p3");
        assertThat(titlesFor("paged@example.org", 3, 3)).containsExactly("p2", "p1");
        assertThat(titlesFor("paged@example.org", 3, 6)).isEmpty();
    }

    @Test
    @DisplayName("a row carries the ids of the need and of its delivery")
    void rowsCarryTheIdsOfTheNeedAndTheDelivery() {
        UUID n = need("ids@example.org", "ids", "2026-12-02 10:00:00", true);

        var rows = new R2dbcIncomingParcelQuery(db).findSentTo("ids@example.org", 10, 0).collectList().block(WAIT);

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).needId()).isEqualTo(n);
        assertThat(rows.get(0).deliveryId()).isNotNull();
        assertThat(rows.get(0).createdAt()).isNotNull();
    }

    @Test
    @DisplayName("an account is found by e-mail whatever the case or spaces, and an unknown one is not found")
    void accountByEmailIgnoringCase() {
        UUID core = UUID.randomUUID();
        db.sql("INSERT INTO gofp_users (id, core_user_id, first_name, last_name, email) VALUES (:i, :c, 'Marie', 'Dupont', 'Marie.Dupont@Example.org')")
                .bind("i", core).bind("c", core).fetch().rowsUpdated().block(WAIT);

        assertThat(userRepository.findByEmailIgnoreCase("marie.dupont@example.org").block(WAIT).getCoreUserId()).isEqualTo(core);
        assertThat(userRepository.findByEmailIgnoreCase("  MARIE.DUPONT@EXAMPLE.ORG ").block(WAIT).getCoreUserId()).isEqualTo(core);
        assertThat(userRepository.findByEmailIgnoreCase("someone@example.org").block(WAIT)).isNull();
    }

    @Test
    @DisplayName("the changeset created the column and the three indexes")
    void theChangesetLeftWhatItPromised() throws Exception {
        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement st = c.createStatement()) {
            ResultSet rs = st.executeQuery("SELECT indexname FROM pg_indexes WHERE indexname IN "
                    + "('idx_delivery_needs_recipient_email','idx_deliveries_delivery_need_id','idx_gofp_users_email_lower')");
            int found = 0;
            while (rs.next()) found++;
            assertThat(found).isEqualTo(3);
            ResultSet col = st.executeQuery("SELECT 1 FROM information_schema.columns WHERE table_name = 'delivery_needs' AND column_name = 'recipient_email'");
            assertThat(col.next()).isTrue();
            // the recipient lookup is served by its index once the table is big enough for the planner to prefer it
            st.execute("INSERT INTO delivery_needs (id, user_id, title, recipient_email) "
                    + "SELECT gen_random_uuid(), gen_random_uuid(), 't', 'bulk' || g || '@example.org' FROM generate_series(1, 20000) g");
            st.execute("ANALYZE delivery_needs");
            ResultSet plan = st.executeQuery("EXPLAIN SELECT id FROM delivery_needs WHERE recipient_email IS NOT NULL "
                    + "AND lower(btrim(recipient_email)) = lower(btrim('bulk77@example.org'))");
            StringBuilder text = new StringBuilder();
            while (plan.next()) text.append(plan.getString(1)).append('\n');
            assertThat(text.toString()).contains("idx_delivery_needs_recipient_email");
        }
    }

    @Configuration
    @Import({R2dbcAutoConfiguration.class, R2dbcTransactionManagerAutoConfiguration.class, DataR2dbcAutoConfiguration.class})
    @EnableR2dbcRepositories(basePackageClasses = GofpUserR2dbcRepository.class,
            includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = GofpUserR2dbcRepository.class))
    static class TestConfig {
    }
}
