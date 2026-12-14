package com.yowyob.tiibntick.bootstrap.config;

import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.MarketPerimeterMigration;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.R2dbcStartupJobLock;
import io.r2dbc.spi.ConnectionFactories;
import io.r2dbc.spi.ConnectionFactory;
import io.r2dbc.spi.ConnectionFactoryOptions;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import liquibase.resource.CompositeResourceAccessor;
import liquibase.resource.DirectoryResourceAccessor;
import liquibase.resource.ResourceAccessor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-208 on the real schema (the whole master changelog on PostGIS): the Core rows owned by Go users, clients and
 * couriers move to the market tenant, the rows of other tenants stay, a move that would collide is skipped, and a
 * second run (or a second instance) does nothing.
 */
@Testcontainers
@Tag("integration")
@DisplayName("Market perimeter data migration (D-208) — real schema")
class MarketPerimeterMigrationIntegrationTest {

    private static final String MASTER = "db/changelog/tnt-core-master.yaml";

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:18-3.6").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("postgres").withUsername("tnt_test").withPassword("tnt_test_secret");

    private static final java.util.concurrent.atomic.AtomicLong COUNTER = new java.util.concurrent.atomic.AtomicLong();

    private final UUID market = UUID.randomUUID();
    private final UUID t1 = UUID.randomUUID();
    private final UUID t2 = UUID.randomUUID();

    private static Liquibase liquibase(Connection conn) throws Exception {
        Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
        boolean onClasspath = MarketPerimeterMigrationIntegrationTest.class.getClassLoader().getResource(MASTER) != null;
        ResourceAccessor accessor = onClasspath ? new ClassLoaderResourceAccessor()
                : new CompositeResourceAccessor(new DirectoryResourceAccessor(Path.of("src/main/resources")),
                new ClassLoaderResourceAccessor());
        return new Liquibase(MASTER, accessor, database);
    }

    /** Inserts a row, filling every NOT NULL column without default with a neutral value unless overridden. */
    private static void insert(Connection c, String schemaAndTable, Map<String, Object> values) throws Exception {
        String schema = schemaAndTable.contains(".") ? schemaAndTable.split("\\.")[0] : "public";
        String table = schemaAndTable.contains(".") ? schemaAndTable.split("\\.")[1] : schemaAndTable;
        Map<String, Object> row = new LinkedHashMap<>(values);
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(
                "SELECT column_name, data_type FROM information_schema.columns WHERE table_schema = '" + schema
                        + "' AND table_name = '" + table + "' AND is_nullable = 'NO' AND column_default IS NULL "
                        + "AND is_generated = 'NEVER' AND identity_generation IS NULL")) {
            while (rs.next()) {
                row.computeIfAbsent(rs.getString(1), k -> neutral(rs, k));
            }
        }
        StringBuilder cols = new StringBuilder();
        StringBuilder vals = new StringBuilder();
        for (var e : row.entrySet()) {
            cols.append(cols.length() == 0 ? "" : ", ").append('"').append(e.getKey()).append('"');
            vals.append(vals.length() == 0 ? "" : ", ").append(literal(e.getValue()));
        }
        try (Statement s = c.createStatement()) {
            s.execute("INSERT INTO " + schema + "." + table + " (" + cols + ") VALUES (" + vals + ")");
        }
    }

    private static Object neutral(ResultSet rs, String column) {
        try {
            return switch (rs.getString(2)) {
                case "uuid" -> UUID.randomUUID();
                case "boolean" -> false;
                case "integer", "bigint", "smallint", "numeric", "double precision", "real" -> 0;
                case "jsonb", "json" -> Raw.of("'{}'");
                case "ARRAY" -> Raw.of("'{}'");
                case "timestamp with time zone", "timestamp without time zone" -> Raw.of("now()");
                case "date" -> Raw.of("current_date");
                default -> "x" + COUNTER.incrementAndGet();
            };
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private record Raw(String sql) {
        static Raw of(String s) {
            return new Raw(s);
        }
    }

    private static String literal(Object v) {
        if (v instanceof Raw r) {
            return r.sql();
        }
        if (v instanceof Number || v instanceof Boolean) {
            return v.toString();
        }
        return "'" + v.toString().replace("'", "''") + "'";
    }

    private static String one(Connection c, String sql) throws Exception {
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }

    @Test
    @DisplayName("Go-owned rows move to the market tenant; others stay; a profile that would collide is skipped; a rerun is a no-op")
    void movesGoRowsOnly() throws Exception {
        String name = "tnt_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection admin = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword()); Statement s = admin.createStatement()) {
            s.execute("CREATE DATABASE " + name);
        }
        String url = POSTGRES.getJdbcUrl().replaceFirst("/[^/?]+(\\?|$)", "/" + name + "$1");
        UUID goUser = UUID.randomUUID();
        UUID goClientProfile = UUID.randomUUID();
        UUID goCourierUser = UUID.randomUUID();
        UUID goCourierProfile = UUID.randomUUID();
        UUID collidingUser = UUID.randomUUID();
        UUID otherUser = UUID.randomUUID();
        UUID deliveryPerson = UUID.randomUUID();
        UUID aGo = UUID.randomUUID();
        UUID aOther = UUID.randomUUID();
        UUID dViaAnnouncement = UUID.randomUUID();
        UUID dViaCourier = UUID.randomUUID();
        UUID dOther = UUID.randomUUID();
        UUID dBySender = UUID.randomUUID();

        try (Connection c = DriverManager.getConnection(url, POSTGRES.getUsername(), POSTGRES.getPassword())) {
            Liquibase lb = liquibase(c);
            lb.update(new Contexts(), new LabelExpression());
            c.setAutoCommit(true); // Liquibase turned it off: the fixtures must be visible to the R2DBC connection
            try (Statement s = c.createStatement()) {
                s.execute("SET session_replication_role = replica"); // fixtures need not satisfy foreign keys
            }
            insert(c, "gofp_users", Map.of("core_user_id", goUser, "id", UUID.randomUUID()));
            insert(c, "gofp_users", Map.of("core_user_id", goCourierUser, "id", UUID.randomUUID()));
            insert(c, "gofp_users", Map.of("core_user_id", collidingUser, "id", UUID.randomUUID()));
            insert(c, "gofp_clients", Map.of("core_client_id", goClientProfile, "core_user_id", goUser));
            insert(c, "gofp_freelancers", Map.of("core_freelancer_id", goCourierProfile, "core_user_id", goCourierUser));

            insert(c, "tnt_actor.client_profiles", Map.of("id", goClientProfile, "actor_id", goUser, "tenant_id", t1));
            insert(c, "tnt_actor.client_profiles", Map.of("id", UUID.randomUUID(), "actor_id", otherUser, "tenant_id", t1));
            insert(c, "tnt_actor.client_profiles", Map.of("id", UUID.randomUUID(), "actor_id", collidingUser, "tenant_id", t2));
            insert(c, "tnt_actor.client_profiles", Map.of("id", UUID.randomUUID(), "actor_id", collidingUser, "tenant_id", market));
            insert(c, "tnt_actor.freelancer_profiles", Map.of("id", goCourierProfile, "actor_id", goCourierUser, "tenant_id", t2));
            insert(c, "tnt_delivery_persons", Map.of("id", deliveryPerson, "actor_id", goCourierUser, "tenant_id", t2));
            insert(c, "tnt_delivery_announcements", Map.of("id", aGo, "client_id", goUser, "tenant_id", t1));
            insert(c, "tnt_delivery_announcements", Map.of("id", aOther, "client_id", otherUser, "tenant_id", t1));
            insert(c, "tnt_deliveries", Map.of("id", dViaAnnouncement, "announcement_id", aGo, "tenant_id", t1,
                    "tracking_code", "TRK-1"));
            insert(c, "tnt_deliveries", Map.of("id", dViaCourier, "delivery_person_id", deliveryPerson, "tenant_id", t2,
                    "tracking_code", "TRK-2"));
            insert(c, "tnt_deliveries", Map.of("id", dOther, "announcement_id", aOther, "tenant_id", t1,
                    "tracking_code", "TRK-3"));
            insert(c, "tnt_deliveries", Map.of("id", dBySender, "sender_id", goUser, "tenant_id", t1,
                    "tracking_code", "TRK-4"));
            insert(c, "billing.wallet_escrows", Map.of("id", UUID.randomUUID(), "delivery_id", dViaAnnouncement,
                    "tenant_id", t1, "purpose", "DELIVERY"));
            insert(c, "billing.wallet_escrows", Map.of("id", UUID.randomUUID(), "delivery_id", dOther,
                    "tenant_id", t1, "purpose", "DELIVERY"));

            ConnectionFactory cf = ConnectionFactories.get(ConnectionFactoryOptions.builder()
                    .option(ConnectionFactoryOptions.DRIVER, "postgresql")
                    .option(ConnectionFactoryOptions.HOST, POSTGRES.getHost())
                    .option(ConnectionFactoryOptions.PORT, POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                    .option(ConnectionFactoryOptions.DATABASE, name)
                    .option(ConnectionFactoryOptions.USER, POSTGRES.getUsername())
                    .option(ConnectionFactoryOptions.PASSWORD, POSTGRES.getPassword()).build());
            DatabaseClient db = DatabaseClient.create(cf);
            MarketPerimeterMigration migration = new MarketPerimeterMigration(db, new R2dbcStartupJobLock(db), true, true);

            Map<String, Long> moved = migration.run(market).block();

            assertThat(moved).doesNotContainValue(-1L); // no step failed
            assertThat(one(c, "SELECT tenant_id FROM tnt_actor.client_profiles WHERE id = '" + goClientProfile + "'"))
                    .isEqualTo(market.toString());
            assertThat(one(c, "SELECT tenant_id FROM tnt_actor.client_profiles WHERE actor_id = '" + otherUser + "'"))
                    .as("a non-Go profile stays in its tenant").isEqualTo(t1.toString());
            assertThat(one(c, "SELECT count(*) FROM tnt_actor.client_profiles WHERE actor_id = '" + collidingUser
                    + "' AND tenant_id = '" + t2 + "'")).as("a colliding profile is skipped, not merged").isEqualTo("1");
            assertThat(one(c, "SELECT tenant_id FROM tnt_actor.freelancer_profiles WHERE id = '" + goCourierProfile + "'"))
                    .isEqualTo(market.toString());
            assertThat(one(c, "SELECT tenant_id FROM tnt_delivery_persons WHERE id = '" + deliveryPerson + "'"))
                    .isEqualTo(market.toString());
            assertThat(one(c, "SELECT tenant_id FROM tnt_delivery_announcements WHERE id = '" + aGo + "'"))
                    .isEqualTo(market.toString());
            assertThat(one(c, "SELECT tenant_id FROM tnt_delivery_announcements WHERE id = '" + aOther + "'"))
                    .isEqualTo(t1.toString());
            assertThat(one(c, "SELECT tenant_id FROM tnt_deliveries WHERE id = '" + dViaAnnouncement + "'"))
                    .as("delivery of a market announcement").isEqualTo(market.toString());
            assertThat(one(c, "SELECT tenant_id FROM tnt_deliveries WHERE id = '" + dViaCourier + "'"))
                    .as("delivery of a Go courier").isEqualTo(market.toString());
            assertThat(one(c, "SELECT tenant_id FROM tnt_deliveries WHERE id = '" + dOther + "'"))
                    .as("delivery of someone else").isEqualTo(t1.toString());
            assertThat(one(c, "SELECT tenant_id FROM tnt_deliveries WHERE id = '" + dBySender + "'"))
                    .as("delivery sent by a Go user").isEqualTo(market.toString());
            assertThat(one(c, "SELECT tenant_id FROM billing.wallet_escrows WHERE delivery_id = '" + dViaAnnouncement + "'"))
                    .as("the escrow follows its delivery").isEqualTo(market.toString());
            assertThat(one(c, "SELECT tenant_id FROM billing.wallet_escrows WHERE delivery_id = '" + dOther + "'"))
                    .isEqualTo(t1.toString());
            assertThat(one(c, "SELECT status FROM gofp_startup_jobs WHERE name = '" + MarketPerimeterMigration.JOB + "'"))
                    .isEqualTo("DONE");

            // a second instance or a restart: the job is already done, nothing runs
            assertThat(migration.run(market).block()).isNull();
        }
    }
}
