package com.yowyob.tiibntick.core.billing.wallet.adapter.out.persistence;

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
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** D-421 on a real Postgres with the real wallet changelog: the chosen platform wallet is stored once and replaced. */
@Testcontainers
@Tag("integration")
class PlatformWalletStoreIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_wallet_store").withUsername("tnt_test").withPassword("tnt_test_secret");

    private static PlatformWalletStoreAdapter store;

    @BeforeAll
    static void migrateAndWire() throws Exception {
        try (Connection conn = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            new Liquibase("db/changelog/tnt-billing-wallet-master.yaml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts(), new LabelExpression());
        }
        store = new PlatformWalletStoreAdapter(DatabaseClient.create(new PostgresqlConnectionFactory(
                PostgresqlConnectionConfiguration.builder().host(POSTGRES.getHost())
                        .port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT)).database(POSTGRES.getDatabaseName())
                        .username(POSTGRES.getUsername()).password(POSTGRES.getPassword()).build())));
    }

    @Test
    @DisplayName("nothing chosen at first; a choice is stored, then replaced: never more than one row")
    void storedThenReplaced() throws Exception {
        assertThat(store.find().block()).isNull();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID admin = UUID.randomUUID();
        store.save(first, admin).block();
        assertThat(store.find().block()).isEqualTo(first);
        store.save(second, null).block();
        assertThat(store.find().block()).isEqualTo(second);
        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             var rs = c.createStatement().executeQuery("SELECT COUNT(*) FROM tnt_platform_wallet_setting")) {
            rs.next();
            assertThat(rs.getInt(1)).isEqualTo(1);
        }
    }
}
