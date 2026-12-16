package com.yowyob.tiibntick.core.delivery.adapter.out.persistence;

import com.yowyob.tiibntick.core.delivery.adapter.out.persistence.repository.R2dbcAnnouncementRepository;
import com.yowyob.tiibntick.core.delivery.adapter.out.persistence.repository.R2dbcDeliveryRepository;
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
import org.springframework.data.r2dbc.repository.support.R2dbcRepositoryFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Go-Freelancer is tenant-free (D-208): a delivery or an announcement is looked up by its own id, whatever tenant its
 * row carries, so the Go adapters can drive a row left in another tenant. The tenant-scoped lookup, by contrast,
 * misses it — the very « not found » the id lookup removes. Real Postgres, real module changelog.
 */
@Testcontainers
@Tag("integration")
class RowsAreFoundByIdWhateverTheTenantIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_by_id_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    static final UUID MARKET = UUID.fromString("00000000-0000-0000-0000-000000000001");
    static final UUID OTHER_TENANT = UUID.randomUUID();
    static final UUID PARCEL = UUID.randomUUID();
    static final UUID DELIVERY = UUID.randomUUID();
    static final UUID ANNOUNCEMENT = UUID.randomUUID();

    static R2dbcDeliveryRepository deliveries;
    static R2dbcAnnouncementRepository announcements;

    @BeforeAll
    static void migrateAndSeed() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            new Liquibase("db/changelog/tnt-delivery-master.yaml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts(), new LabelExpression());
            conn.setAutoCommit(true);
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO tnt_parcels (id, weight_kg, width_cm, "
                    + "height_cm, length_cm, created_at, updated_at) VALUES (?, 1, 10, 10, 10, now(), now())")) {
                ps.setObject(1, PARCEL);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO tnt_deliveries (id, tenant_id, parcel_id, "
                    + "sender_id, status, urgency, pickup_city, delivery_city, recipient_name, recipient_phone, "
                    + "created_at, updated_at) VALUES (?, ?, ?, ?, 'ASSIGNED', 'STANDARD', 'Douala', 'Douala', 'R', "
                    + "'+237600000000', now(), now())")) {
                ps.setObject(1, DELIVERY);
                ps.setObject(2, OTHER_TENANT);
                ps.setObject(3, PARCEL);
                ps.setObject(4, UUID.randomUUID());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO tnt_delivery_announcements (id, tenant_id, "
                    + "client_id, title, offered_amount, currency, parcel_id, status, urgency, pickup_city, "
                    + "delivery_city, created_at, updated_at) VALUES (?, ?, ?, 'Colis', 1500, 'XAF', ?, 'PUBLISHED', "
                    + "'STANDARD', 'Douala', 'Yaounde', now(), now())")) {
                ps.setObject(1, ANNOUNCEMENT);
                ps.setObject(2, OTHER_TENANT);
                ps.setObject(3, UUID.randomUUID());
                ps.setObject(4, PARCEL);
                ps.executeUpdate();
            }
        }
        R2dbcEntityTemplate template = new R2dbcEntityTemplate(new PostgresqlConnectionFactory(
                PostgresqlConnectionConfiguration.builder().host(POSTGRES.getHost())
                        .port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                        .database(POSTGRES.getDatabaseName()).username(POSTGRES.getUsername())
                        .password(POSTGRES.getPassword()).build()));
        R2dbcRepositoryFactory factory = new R2dbcRepositoryFactory(template);
        deliveries = factory.getRepository(R2dbcDeliveryRepository.class);
        announcements = factory.getRepository(R2dbcAnnouncementRepository.class);
    }

    @Test
    @DisplayName("a delivery left in another tenant is found by id, and its real tenant is read from the row")
    void deliveryById() {
        assertThat(deliveries.findByIdNoTenant(DELIVERY).map(e -> e.getTenantId()).block()).isEqualTo(OTHER_TENANT);
        // the tenant-scoped lookup with the market tenant is the « not found » the id lookup avoids
        assertThat(deliveries.findById(DELIVERY).map(e -> e.getTenantId()).block()).isEqualTo(OTHER_TENANT);
        assertThat(deliveries.findByIdNoTenant(UUID.randomUUID()).block()).isNull();
    }

    @Test
    @DisplayName("an announcement left in another tenant is found by id; the market-tenant lookup misses it")
    void announcementById() {
        assertThat(announcements.findById(ANNOUNCEMENT).map(e -> e.getTenantId()).block()).isEqualTo(OTHER_TENANT);
        assertThat(announcements.findByTenantIdAndId(MARKET, ANNOUNCEMENT).block()).isNull();
        assertThat(announcements.findByTenantIdAndId(OTHER_TENANT, ANNOUNCEMENT).block()).isNotNull();
    }
}
