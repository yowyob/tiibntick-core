package com.yowyob.tiibntick.core.incident.adapter.persistence;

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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@Tag("integration")
class IncidentAdminQueryAdapterIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_incident_admin_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    static IncidentAdminQueryAdapter adapter;

    @BeforeAll
    static void migrateAndSeed() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            new Liquibase("db/changelog/tnt-incident-master.xml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts(), new LabelExpression());
            conn.setAutoCommit(true);
            insert(conn, "tnt_incidents", Map.of("id", UUID.randomUUID(), "reference_code", "INC-2026-0001",
                    "tenant_id", TENANT_A, "status", "REPORTED", "severity", "HIGH", "tracking_code",
                    "TNT-20261216-AAAA2222", "description", "Colis mouillé", "reported_at", java.sql.Timestamp.from(java.time.Instant.parse("2026-12-01T10:00:00Z"))));
            insert(conn, "tnt_incidents", Map.of("id", UUID.randomUUID(), "reference_code", "INC-2026-0002",
                    "tenant_id", TENANT_B, "status", "CLOSED", "severity", "LOW", "tracking_code",
                    "TNT-20261216-BBBB3333", "description", "Retard de livraison", "reported_at", java.sql.Timestamp.from(java.time.Instant.parse("2026-12-02T10:00:00Z"))));
        }
        PostgresqlConnectionConfiguration config = PostgresqlConnectionConfiguration.builder()
                .host(POSTGRES.getHost()).port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                .database(POSTGRES.getDatabaseName()).username(POSTGRES.getUsername())
                .password(POSTGRES.getPassword()).build();
        adapter = new IncidentAdminQueryAdapter(DatabaseClient.create(new PostgresqlConnectionFactory(config)));
    }

    /** Inserts a row giving the listed columns and a dummy value to every other NOT NULL column without default. */
    private static void insert(Connection conn, String table, Map<String, Object> given) throws Exception {
        Map<String, Object> row = new LinkedHashMap<>(given);
        try (var ps = conn.prepareStatement("SELECT column_name, data_type FROM information_schema.columns "
                + "WHERE table_name = ? AND is_nullable = 'NO' AND column_default IS NULL")) {
            ps.setString(1, table);
            var rs = ps.executeQuery();
            while (rs.next()) {
                String c = rs.getString(1), t = rs.getString(2);
                if (row.containsKey(c)) {
                    continue;
                }
                row.put(c, switch (t) {
                    case "uuid" -> UUID.randomUUID();
                    case "timestamp without time zone", "timestamp with time zone" ->
                            java.sql.Timestamp.from(java.time.Instant.now());
                    case "integer", "bigint", "smallint", "numeric", "double precision" -> 0;
                    case "boolean" -> false;
                    default -> "x";
                });
            }
        }
        String cols = String.join(", ", row.keySet());
        String marks = String.join(", ", java.util.Collections.nCopies(row.size(), "?"));
        try (var ps = conn.prepareStatement("INSERT INTO " + table + " (" + cols + ") VALUES (" + marks + ")")) {
            int i = 1;
            for (Object v : row.values()) {
                ps.setObject(i++, v);
            }
            ps.executeUpdate();
        }
    }

    static final UUID TENANT_A = UUID.randomUUID();
    static final UUID TENANT_B = UUID.randomUUID();

    @Test
    @DisplayName("incidents of every tenant, newest first, with the total behind the filters")
    void everyTenant() {
        var page = adapter.list(null, null, null, null, null, 10, 0).block();
        assertThat(page.total()).isEqualTo(2L);
        assertThat(page.items()).extracting(r -> r.get("reference_code"))
                .containsExactly("INC-2026-0002", "INC-2026-0001");
    }

    @Test
    @DisplayName("filters narrow and the total follows")
    void filters() {
        assertThat(adapter.list("REPORTED", null, null, null, null, 10, 0).block().items()).hasSize(1);
        assertThat(adapter.list(null, "LOW", null, null, null, 10, 0).block().total()).isEqualTo(1L);
        assertThat(adapter.list(null, null, TENANT_B, null, null, 10, 0).block().items())
                .extracting(r -> r.get("reference_code")).containsExactly("INC-2026-0002");
        var cut = adapter.list(null, null, null, null, null, 1, 1).block();
        assertThat(cut.items()).hasSize(1);
        assertThat(cut.total()).isEqualTo(2L);
    }

    @Test
    @DisplayName("q searches the reference, the tracking code and the description, any case, partial")
    void search() {
        assertThat(adapter.list(null, null, null, null, "inc-2026-0001", 10, 0).block().items()).hasSize(1);
        assertThat(adapter.list(null, null, null, null, "bbbb33", 10, 0).block().items())
                .extracting(r -> r.get("reference_code")).containsExactly("INC-2026-0002");
        assertThat(adapter.list(null, null, null, null, "MOUILL", 10, 0).block().items())
                .extracting(r -> r.get("reference_code")).containsExactly("INC-2026-0001");
        assertThat(adapter.list(null, null, null, null, "%", 10, 0).block().total()).isZero();
    }
}
