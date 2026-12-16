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

import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort;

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
    @DisplayName("announcements of every tenant, newest first; filters narrow, paging cuts, q searches")
    void announcements() {
        assertThat(adapter.listAnnouncements(null, null, null, null, 10, 0).map(r -> r.get("id")).collectList().block())
                .containsExactly(ANN_B, ANN_A);
        assertThat(adapter.listAnnouncements("PUBLISHED", null, null, null, 10, 0).map(r -> r.get("id")).collectList()
                .block()).containsExactly(ANN_A);
        assertThat(adapter.listAnnouncements(null, TENANT_B, null, null, 10, 0).map(r -> r.get("id")).collectList()
                .block()).containsExactly(ANN_B);
        assertThat(adapter.listAnnouncements(null, null, null, null, 1, 1).map(r -> r.get("id")).collectList().block())
                .containsExactly(ANN_A);
        assertThat(adapter.countAnnouncements(null, null, null, null).block()).isEqualTo(2L);
        assertThat(adapter.countAnnouncements("PUBLISHED", null, null, null).block()).isEqualTo(1L);
        // q: the title and the cities, any case, partial
        assertThat(adapter.listAnnouncements(null, null, null, "douala", 10, 0).collectList().block()).hasSize(2);
        assertThat(adapter.listAnnouncements(null, null, null, "zzz", 10, 0).collectList().block()).isEmpty();
        assertThat(adapter.countAnnouncements(null, null, null, "YAOUN").block()).isEqualTo(2L);
        Map<String, Object> one = adapter.getAnnouncement(ANN_A).block();
        assertThat(one).containsEntry("tenant_id", TENANT_A).containsEntry("status", "PUBLISHED");
        assertThat(adapter.getAnnouncement(UUID.randomUUID()).block()).isNull();
    }

    @Test
    @DisplayName("deliveries of every tenant, filtered by status, tracking code and sender")
    void deliveries() {
        // other tests of the class add deliveries of their own: the two seeded ones are looked at by identity
        assertThat(adapter.listDeliveries(null, null, null, null, null, null, 100, 0).map(r -> r.get("id"))
                .filter(id -> id.equals(DEL_A) || id.equals(DEL_B)).collectList().block())
                .containsExactly(DEL_B, DEL_A);
        assertThat(adapter.listDeliveries("PICKED_UP", null, null, null, null, null, 10, 0).map(r -> r.get("id"))
                .collectList().block()).containsExactly(DEL_A);
        assertThat(adapter.listDeliveries(null, null, null, null, "TNT-B", null, 10, 0).map(r -> r.get("id"))
                .collectList().block()).containsExactly(DEL_B);
        assertThat(adapter.listDeliveries(null, TENANT_A, CLIENT, null, null, null, 100, 0).map(r -> r.get("id"))
                .collectList().block()).contains(DEL_A).doesNotContain(DEL_B);
        assertThat(adapter.countDeliveries("DELIVERED", null, CLIENT, null, null, null).block()).isEqualTo(1L);
        assertThat(adapter.getDelivery(DEL_A).block()).containsEntry("tracking_code", "TNT-A");
    }

    @Test
    @DisplayName("P0-1: a delivery with no code of its own shows and finds the code of its parcel")
    void theTrackingCodeIsTheParcels() throws Exception {
        UUID parcel = UUID.randomUUID(), delivery = UUID.randomUUID();
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            parcel(conn, parcel);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE tnt_parcels SET tracking_code = 'TNT-20261216-ABCD2345', designation = 'Sac de riz' "
                            + "WHERE id = ?")) {
                ps.setObject(1, parcel);
                ps.executeUpdate();
            }
            delivery(conn, delivery, TENANT_A, parcel, "ASSIGNED", null, Instant.parse("2026-12-16T08:00:00Z"));
        }
        // shown
        assertThat(adapter.getDelivery(delivery).block()).containsEntry("tracking_code", "TNT-20261216-ABCD2345");
        assertThat(adapter.listDeliveries(null, null, null, null, null, null, 10, 0)
                .filter(r -> delivery.equals(r.get("id"))).blockFirst())
                .containsEntry("tracking_code", "TNT-20261216-ABCD2345");
        // found, whatever the case and the blanks
        for (String typed : new String[] {"TNT-20261216-ABCD2345", "  tnt-20261216-abcd2345 "}) {
            assertThat(adapter.listDeliveries(null, null, null, null, typed, null, 10, 0).map(r -> r.get("id"))
                    .collectList().block()).containsExactly(delivery);
            assertThat(adapter.countDeliveries(null, null, null, null, typed, null).block()).isEqualTo(1L);
        }
        // partial search finds it too
        assertThat(adapter.listDeliveries(null, null, null, null, null, "abcd23", 10, 0).map(r -> r.get("id"))
                .collectList().block()).containsExactly(delivery);
        // a legacy code printed before D-136 still resolves, and the parcel's code wins when both exist
        assertThat(adapter.listDeliveries(null, null, null, null, "tnt-b", null, 10, 0).map(r -> r.get("id"))
                .collectList().block()).containsExactly(DEL_B);
        assertThat(adapter.listDeliveries(null, null, null, null, null, "sac", 10, 0).collectList().block()).isEmpty();
    }

    @Test
    @DisplayName("q treats % and _ as plain characters")
    void theSearchEscapesWildcards() {
        assertThat(adapter.listAnnouncements(null, null, null, "%", 10, 0).collectList().block()).isEmpty();
        assertThat(adapter.listAnnouncements(null, null, null, "D_uala", 10, 0).collectList().block()).isEmpty();
    }

    @Test
    @DisplayName("P0-2: parcels read through their current or latest delivery; filters, detail, deliveries")
    void parcels() throws Exception {
        UUID p = UUID.randomUUID(), older = UUID.randomUUID(), newer = UUID.randomUUID(), dispute = UUID.randomUUID();
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            parcel(conn, p);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE tnt_parcels SET tracking_code = "
                    + "'TNT-20261216-PARC0001', designation = 'Ordinateur', status = 'UNDER_DISPUTE', "
                    + "open_dispute_id = ?, failed_return_count = 2 WHERE id = ?")) {
                ps.setObject(1, dispute);
                ps.setObject(2, p);
                ps.executeUpdate();
            }
            delivery(conn, older, TENANT_A, p, "DELIVERY_ATTEMPT_FAILED", null, Instant.parse("2026-12-10T08:00:00Z"));
            delivery(conn, newer, TENANT_B, p, "ASSIGNED", null, Instant.parse("2026-12-12T08:00:00Z"));
        }
        MarketAdminQueryPort.ParcelFilter byCode = new MarketAdminQueryPort.ParcelFilter(null, " tnt-20261216-parc0001",
                null, null, null, null, null);
        Map<String, Object> row = adapter.listParcels(byCode, 10, 0).blockFirst();
        assertThat(row).containsEntry("id", p).containsEntry("designation", "Ordinateur")
                .containsEntry("status", "UNDER_DISPUTE").containsEntry("open_dispute_id", dispute)
                // no tenant column on the parcel: the latest delivery gives it, and the row is not duplicated
                .containsEntry("tenant_id", TENANT_B).containsEntry("delivery_status", "ASSIGNED");
        assertThat(adapter.countParcels(byCode).block()).isEqualTo(1L);
        assertThat(adapter.countParcels(new MarketAdminQueryPort.ParcelFilter(null, null, "ordi", TENANT_B, null,
                true, null)).block()).isEqualTo(1L);
        assertThat(adapter.countParcels(new MarketAdminQueryPort.ParcelFilter(null, null, "ordi", TENANT_A, null,
                null, null)).block()).isZero();
        assertThat(adapter.countParcels(new MarketAdminQueryPort.ParcelFilter(null, null, null, null, null, false,
                null)).block()).isGreaterThanOrEqualTo(2L);
        Map<String, Object> detail = adapter.getParcel(p).block();
        assertThat(detail).containsKeys("description", "photo_url", "return_cost_payer", "closed_reason", "width_cm");
        assertThat(adapter.deliveriesOfParcel(p).map(r -> r.get("id")).collectList().block())
                .containsExactly(newer, older);
        assertThat(adapter.countParcelsByStatus().block()).containsEntry("UNDER_DISPUTE", 1L);
        assertThat(adapter.getParcel(UUID.randomUUID()).block()).isNull();
    }

    @Test
    @DisplayName("support queue: a return blocked at the limit; guarantee not handled; unpublished return drafts")
    void supportQueue() throws Exception {
        UUID blocked = UUID.randomUUID(), fine = UUID.randomUUID(), withGuaranteeProblem = UUID.randomUUID();
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            parcel(conn, blocked);
            parcel(conn, fine);
            parcel(conn, withGuaranteeProblem);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE tnt_parcels SET status = 'RETURN_REQUESTED', "
                    + "failed_return_count = ? WHERE id = ?")) {
                ps.setInt(1, 3);
                ps.setObject(2, blocked);
                ps.executeUpdate();
                ps.setInt(1, 1);
                ps.setObject(2, fine);
                ps.executeUpdate();
            }
            UUID d = UUID.randomUUID();
            delivery(conn, d, TENANT_A, withGuaranteeProblem, "AT_RELAY_HUB", null, Instant.parse("2026-12-11T08:00:00Z"));
            try (PreparedStatement ps = conn.prepareStatement("UPDATE tnt_deliveries SET return_guarantee_status = "
                    + "'NOT_HANDLED', return_guarantee_reason = 'SENDER_NOT_PAYING_BY_WALLET' WHERE id = ?")) {
                ps.setObject(1, d);
                ps.executeUpdate();
            }
        }
        MarketAdminQueryPort.ParcelFilter limit3 = new MarketAdminQueryPort.ParcelFilter(null, null, null, null, null,
                null, 3);
        assertThat(adapter.listParcels(limit3, 10, 0).map(r -> r.get("id")).collectList().block())
                .containsExactly(blocked);
        assertThat(adapter.countBlockedReturns(3).block()).isEqualTo(1L);
        assertThat(adapter.countBlockedReturns(2).block()).isEqualTo(1L);
        assertThat(adapter.countBlockedReturns(1).block()).isEqualTo(2L);
        assertThat(adapter.returnGuaranteeQueue(10, 0).collectList().block()).hasSize(1).first()
                .satisfies(r -> assertThat(r).containsEntry("return_guarantee_status", "NOT_HANDLED")
                        .containsEntry("return_guarantee_reason", "SENDER_NOT_PAYING_BY_WALLET"));
        assertThat(adapter.unpublishedReturnDrafts(10, 0).collectList().block()).isEmpty();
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
