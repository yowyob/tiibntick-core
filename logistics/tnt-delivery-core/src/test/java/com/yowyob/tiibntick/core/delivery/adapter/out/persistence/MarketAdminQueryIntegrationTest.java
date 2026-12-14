package com.yowyob.tiibntick.core.delivery.adapter.out.persistence;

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
import java.sql.PreparedStatement;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-204: the platform administrators read the announcements and the deliveries of every tenant. Real Postgres, real
 * module changelog: proves the SQL (columns, filters, order, paging, counts) rather than a mock of it.
 */
@Testcontainers
@Tag("integration")
class MarketAdminQueryIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_market_admin_test")
            .withUsername("tnt_test")
            .withPassword("tnt_test_secret");

    static final UUID TENANT_A = UUID.randomUUID();
    static final UUID TENANT_B = UUID.randomUUID();
    static final UUID CLIENT = UUID.randomUUID();
    static final UUID ANN_A = UUID.randomUUID();
    static final UUID ANN_B = UUID.randomUUID();
    static final UUID DEL_A = UUID.randomUUID();
    static final UUID DEL_B = UUID.randomUUID();

    static MarketAdminQueryAdapter adapter;

    @BeforeAll
    static void migrateAndSeed() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            new Liquibase("db/changelog/tnt-delivery-master.yaml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts(), new LabelExpression());
            conn.setAutoCommit(true);
            UUID p1 = UUID.randomUUID(), p2 = UUID.randomUUID();
            parcel(conn, p1);
            parcel(conn, p2);
            announcement(conn, ANN_A, TENANT_A, p1, "PUBLISHED", Instant.parse("2026-12-01T10:00:00Z"));
            announcement(conn, ANN_B, TENANT_B, p2, "CANCELLED", Instant.parse("2026-12-02T10:00:00Z"));
            delivery(conn, DEL_A, TENANT_A, p1, "PICKED_UP", "TNT-A", Instant.parse("2026-12-01T11:00:00Z"));
            delivery(conn, DEL_B, TENANT_B, p2, "DELIVERED", "TNT-B", Instant.parse("2026-12-02T11:00:00Z"));
        }
        PostgresqlConnectionConfiguration config = PostgresqlConnectionConfiguration.builder()
                .host(POSTGRES.getHost())
                .port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                .database(POSTGRES.getDatabaseName())
                .username(POSTGRES.getUsername())
                .password(POSTGRES.getPassword())
                .build();
        adapter = new MarketAdminQueryAdapter(DatabaseClient.create(new PostgresqlConnectionFactory(config)));
    }

    private static void parcel(Connection conn, UUID id) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO tnt_parcels (id, weight_kg, width_cm, height_cm, length_cm, created_at, updated_at)
                VALUES (?, 1, 10, 10, 10, now(), now())""")) {
            ps.setObject(1, id);
            ps.executeUpdate();
        }
    }

    private static void announcement(Connection conn, UUID id, UUID tenant, UUID parcel, String status,
                                     Instant at) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO tnt_delivery_announcements (id, tenant_id, client_id, title, offered_amount, currency,
                    parcel_id, status, urgency, pickup_city, delivery_city, created_at, updated_at)
                VALUES (?, ?, ?, 'Colis', 1500, 'XAF', ?, ?, 'STANDARD', 'Douala', 'Yaounde', ?, ?)""")) {
            ps.setObject(1, id);
            ps.setObject(2, tenant);
            ps.setObject(3, CLIENT);
            ps.setObject(4, parcel);
            ps.setString(5, status);
            ps.setObject(6, java.sql.Timestamp.from(at));
            ps.setObject(7, java.sql.Timestamp.from(at));
            ps.executeUpdate();
        }
    }

    private static void delivery(Connection conn, UUID id, UUID tenant, UUID parcel, String status, String code,
                                 Instant at) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO tnt_deliveries (id, tenant_id, parcel_id, sender_id, tracking_code, status, urgency,
                    pickup_city, delivery_city, recipient_name, recipient_phone, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, 'STANDARD', 'Douala', 'Yaounde', 'R', '+237600000000', ?, ?)""")) {
            ps.setObject(1, id);
            ps.setObject(2, tenant);
            ps.setObject(3, parcel);
            ps.setObject(4, CLIENT);
            ps.setString(5, code);
            ps.setString(6, status);
            ps.setObject(7, java.sql.Timestamp.from(at));
            ps.setObject(8, java.sql.Timestamp.from(at));
            ps.executeUpdate();
        }
    }

    @Test
    @DisplayName("announcements of every tenant, newest first; filters narrow, paging cuts")
    void announcements() {
        assertThat(adapter.listAnnouncements(null, null, null, 10, 0).map(r -> r.get("id")).collectList().block())
                .containsExactly(ANN_B, ANN_A);
        assertThat(adapter.listAnnouncements("PUBLISHED", null, null, 10, 0).map(r -> r.get("id")).collectList()
                .block()).containsExactly(ANN_A);
        assertThat(adapter.listAnnouncements(null, TENANT_B, null, 10, 0).map(r -> r.get("id")).collectList().block())
                .containsExactly(ANN_B);
        assertThat(adapter.listAnnouncements(null, null, null, 1, 1).map(r -> r.get("id")).collectList().block())
                .containsExactly(ANN_A);
        Map<String, Object> one = adapter.getAnnouncement(ANN_A).block();
        assertThat(one).containsEntry("tenant_id", TENANT_A).containsEntry("status", "PUBLISHED");
        assertThat(adapter.getAnnouncement(UUID.randomUUID()).block()).isNull();
    }

    @Test
    @DisplayName("deliveries of every tenant, filtered by status, tracking code and sender")
    void deliveries() {
        assertThat(adapter.listDeliveries(null, null, null, null, null, 10, 0).map(r -> r.get("id")).collectList()
                .block()).containsExactly(DEL_B, DEL_A);
        assertThat(adapter.listDeliveries("PICKED_UP", null, null, null, null, 10, 0).map(r -> r.get("id"))
                .collectList().block()).containsExactly(DEL_A);
        assertThat(adapter.listDeliveries(null, null, null, null, "TNT-B", 10, 0).map(r -> r.get("id")).collectList()
                .block()).containsExactly(DEL_B);
        assertThat(adapter.listDeliveries(null, null, CLIENT, null, null, 10, 0).collectList().block()).hasSize(2);
        assertThat(adapter.getDelivery(DEL_A).block()).containsEntry("tracking_code", "TNT-A");
    }

    @Test
    @DisplayName("counts by status over every tenant")
    void counts() {
        assertThat(adapter.countAnnouncementsByStatus().block())
                .containsEntry("PUBLISHED", 1L).containsEntry("CANCELLED", 1L);
        assertThat(adapter.countDeliveriesByStatus().block())
                .containsEntry("PICKED_UP", 1L).containsEntry("DELIVERED", 1L);
    }
}
