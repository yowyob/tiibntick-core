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

/** D-427 on a real Postgres with the real wallet changelog: a wallet is remembered per owner and replaced. */
@Testcontainers
@Tag("integration")
class WalletDirectoryIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_wallet_directory").withUsername("tnt_test").withPassword("tnt_test_secret");

    private static WalletDirectoryAdapter directory;

    @BeforeAll
    static void migrateAndWire() throws Exception {
        try (Connection conn = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            new Liquibase("db/changelog/tnt-billing-wallet-master.yaml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts(), new LabelExpression());
        }
        directory = new WalletDirectoryAdapter(DatabaseClient.create(new PostgresqlConnectionFactory(
                PostgresqlConnectionConfiguration.builder().host(POSTGRES.getHost())
                        .port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT)).database(POSTGRES.getDatabaseName())
                        .username(POSTGRES.getUsername()).password(POSTGRES.getPassword()).build())));
    }

    @Test
    @DisplayName("unknown owner is empty; a wallet is remembered, replaced, and owners do not mix")
    void rememberedThenReplaced() {
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        assertThat(directory.find(owner).block()).isNull();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        directory.remember(owner, first).block();
        assertThat(directory.find(owner).block()).isEqualTo(first);
        directory.remember(owner, second).block();
        directory.remember(other, first).block();
        assertThat(directory.find(owner).block()).isEqualTo(second);
        assertThat(directory.find(other).block()).isEqualTo(first);
    }
}
