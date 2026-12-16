package com.yowyob.tiibntick.core.gofreelancer.adapter.out.directory;

import io.r2dbc.postgresql.PostgresqlConnectionConfiguration;
import io.r2dbc.postgresql.PostgresqlConnectionFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real Postgres: the administrators' lists get a readable name whichever identifier a row carries (the Go user, the
 * core user, the courier profile, the client profile, the relay point or its core hub). Only the columns the lookup
 * reads are created, with the names and types of the module's changelog.
 */
@Testcontainers
@Tag("integration")
class GofpAdminNameDirectoryAdapterIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_gofp_names_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    static final UUID USER = UUID.randomUUID(), CORE_USER = UUID.randomUUID();
    static final UUID FREELANCER = UUID.randomUUID(), CORE_FREELANCER = UUID.randomUUID();
    static final UUID CLIENT = UUID.randomUUID(), CORE_CLIENT = UUID.randomUUID(), CLIENT_USER = UUID.randomUUID();
    static final UUID RELAY = UUID.randomUUID(), CORE_RELAY = UUID.randomUUID();
    static final UUID NO_PERSON_FREELANCER = UUID.randomUUID();

    static GofpAdminNameDirectoryAdapter adapter;

    @BeforeAll
    static void seed() throws Exception {
        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword()); Statement st = c.createStatement()) {
            st.execute("CREATE TABLE gofp_users (id UUID PRIMARY KEY, core_user_id UUID NOT NULL UNIQUE, "
                    + "first_name VARCHAR(100) NOT NULL, last_name VARCHAR(100) NOT NULL)");
            st.execute("CREATE TABLE gofp_freelancers (id UUID PRIMARY KEY, core_freelancer_id UUID NOT NULL UNIQUE, "
                    + "core_user_id UUID NOT NULL, commercial_name VARCHAR(255))");
            st.execute("CREATE TABLE gofp_clients (id UUID PRIMARY KEY, core_client_id UUID NOT NULL UNIQUE, "
                    + "core_user_id UUID NOT NULL)");
            st.execute("CREATE TABLE gofp_relay_points (id UUID PRIMARY KEY, core_relay_point_id UUID NOT NULL UNIQUE, "
                    + "name VARCHAR(255) NOT NULL)");
            st.execute("INSERT INTO gofp_users VALUES ('" + USER + "', '" + CORE_USER + "', 'Awa', 'Nji'), ('"
                    + UUID.randomUUID() + "', '" + CLIENT_USER + "', 'Paul', 'Ebogo')");
            st.execute("INSERT INTO gofp_freelancers VALUES ('" + FREELANCER + "', '" + CORE_FREELANCER + "', '"
                    + CORE_USER + "', 'Express Awa')");
            st.execute("INSERT INTO gofp_freelancers VALUES ('" + NO_PERSON_FREELANCER + "', '" + UUID.randomUUID()
                    + "', '" + UUID.randomUUID() + "', 'Colis Rapide')");
            st.execute("INSERT INTO gofp_clients VALUES ('" + CLIENT + "', '" + CORE_CLIENT + "', '" + CLIENT_USER
                    + "')");
            st.execute("INSERT INTO gofp_relay_points VALUES ('" + RELAY + "', '" + CORE_RELAY + "', 'Chez Tantine')");
        }
        PostgresqlConnectionConfiguration config = PostgresqlConnectionConfiguration.builder()
                .host(POSTGRES.getHost()).port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                .database(POSTGRES.getDatabaseName()).username(POSTGRES.getUsername())
                .password(POSTGRES.getPassword()).build();
        adapter = new GofpAdminNameDirectoryAdapter(DatabaseClient.create(new PostgresqlConnectionFactory(config)));
    }

    @Test
    @DisplayName("a name for every identifier a row can carry; a person's name beats a business name")
    void namesWhicheverIdentifier() {
        var names = adapter.names(List.of(USER, CORE_USER, FREELANCER, CORE_FREELANCER, CLIENT, CORE_CLIENT, RELAY,
                CORE_RELAY, NO_PERSON_FREELANCER, UUID.randomUUID())).block();
        assertThat(names).containsEntry(USER, "Awa Nji").containsEntry(CORE_USER, "Awa Nji")
                // a courier profile reads as its person, not as its commercial name
                .containsEntry(FREELANCER, "Awa Nji").containsEntry(CORE_FREELANCER, "Awa Nji")
                .containsEntry(CLIENT, "Paul Ebogo").containsEntry(CORE_CLIENT, "Paul Ebogo")
                .containsEntry(RELAY, "Chez Tantine").containsEntry(CORE_RELAY, "Chez Tantine")
                // a profile whose person is unknown falls back on the commercial name
                .containsEntry(NO_PERSON_FREELANCER, "Colis Rapide")
                .hasSize(9);
    }

    @Test
    @DisplayName("no identifier, no query")
    void emptyInput() {
        assertThat(adapter.names(List.of()).block()).isEmpty();
    }
}
