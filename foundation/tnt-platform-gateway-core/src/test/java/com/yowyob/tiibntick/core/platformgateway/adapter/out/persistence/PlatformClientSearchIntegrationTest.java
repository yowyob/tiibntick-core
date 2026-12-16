package com.yowyob.tiibntick.core.platformgateway.adapter.out.persistence;

import com.yowyob.tiibntick.core.platformgateway.domain.model.ClientStatus;
import io.r2dbc.postgresql.PostgresqlConnectionConfiguration;
import io.r2dbc.postgresql.PostgresqlConnectionFactory;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real Postgres, real module changelog: the administrators' list of platform clients is searched by free text in the
 * name, the platform code and the client id; the total follows the same filters.
 */
@Testcontainers
@Tag("integration")
class PlatformClientSearchIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_platform_clients_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    static PlatformClientRepositoryAdapter adapter;

    @BeforeAll
    static void migrateAndSeed() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            new Liquibase("db/changelog/tnt-platform-gateway-master.yaml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts(), new LabelExpression());
            conn.setAutoCommit(true);
            client(conn, "agency-dev-8fac85b2", "TiiBnTick Agency [DEV]", "agency", "DEV");
            client(conn, "market-prod-33d0592c", "TiiBnTick Market [PROD]", "market", "PROD");
            client(conn, "go_freelancer-dev-2aed3532", "TiiBnTick Go & Freelancer [DEV]", "go_freelancer", "DEV");
        }
        PostgresqlConnectionConfiguration config = PostgresqlConnectionConfiguration.builder()
                .host(POSTGRES.getHost()).port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                .database(POSTGRES.getDatabaseName()).username(POSTGRES.getUsername())
                .password(POSTGRES.getPassword()).build();
        adapter = new PlatformClientRepositoryAdapter(null,
                new R2dbcEntityTemplate(DatabaseClient.create(new PostgresqlConnectionFactory(config)),
                        new org.springframework.data.r2dbc.dialect.PostgresDialect()));
    }

    private static void client(Connection conn, String clientId, String name, String platform, String env)
            throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO tnt_platform_clients (id, client_id, name, "
                + "platform_code, environment, status, created_at, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, 'ACTIVE', now(), now())")) {
            ps.setString(1, UUID.randomUUID().toString());
            ps.setString(2, clientId);
            ps.setString(3, name);
            ps.setString(4, platform);
            ps.setString(5, env);
            ps.executeUpdate();
        }
    }

    @Test
    @DisplayName("q finds a client by name, platform code or client id, any case, partial; the total follows")
    void search() {
        assertThat(adapter.findPage(null, null, null, "AGENCY", 0, 20).map(c -> c.clientId()).collectList().block())
                .containsExactly("agency-dev-8fac85b2");
        assertThat(adapter.findPage(null, null, null, "33d0592c", 0, 20).map(c -> c.clientId()).collectList()
                .block()).containsExactly("market-prod-33d0592c");
        assertThat(adapter.findPage(null, null, null, "go_free", 0, 20).collectList().block()).hasSize(1);
        assertThat(adapter.count(null, null, null, "tiibntick").block()).isEqualTo(3L);
        assertThat(adapter.count(null, null, ClientStatus.ACTIVE, "[dev]").block()).isEqualTo(2L);
        assertThat(adapter.count(null, null, null, "nothing like this").block()).isZero();
    }

    @Test
    @DisplayName("% and _ are looked for as characters, not as wildcards")
    void wildcardsAreEscaped() {
        assertThat(adapter.count(null, null, null, "%").block()).isZero();
        assertThat(adapter.count(null, null, null, "go_f").block()).isEqualTo(1L);
        assertThat(adapter.count(null, null, null, "go%f").block()).isZero();
        assertThat(adapter.count(null, null, null, "g_ freelancer").block()).isZero();
    }

    @Test
    @DisplayName("without text the list is unchanged")
    void noText() {
        assertThat(adapter.count(null, null, null).block()).isEqualTo(3L);
        assertThat(adapter.findPage(null, null, null, 0, 20).collectList().block()).hasSize(3);
    }
}
