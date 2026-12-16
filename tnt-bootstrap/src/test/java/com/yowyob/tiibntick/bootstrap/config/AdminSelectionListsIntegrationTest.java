package com.yowyob.tiibntick.bootstrap.config;

import com.yowyob.tiibntick.core.administration.adapter.in.web.AdminSelectionListsController;
import com.yowyob.tiibntick.core.agency.org.adapter.in.web.AgencyAdminListController;
import com.yowyob.tiibntick.core.delivery.adapter.out.persistence.MarketAdminQueryAdapter;
import com.yowyob.tiibntick.core.geo.adapter.in.web.GeoAdminListController;
import com.yowyob.tiibntick.core.marketback.adapter.in.web.AdminMarketProviderListController;
import com.yowyob.tiibntick.core.tp.adapter.in.web.TpAdminListsController;
import io.r2dbc.postgresql.PostgresqlConnectionConfiguration;
import io.r2dbc.postgresql.PostgresqlConnectionFactory;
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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The administrators' selection lists (P1-4 / P1-5 of the 2026-12-16 request) run against the real aggregated schema
 * ({@code tnt-core-master.yaml}): every column and join they read exists, the filters and the free-text search
 * narrow the page, and the total header follows the same filters.
 */
@Testcontainers
@Tag("integration")
class AdminSelectionListsIntegrationTest {

    private static final String MASTER = "db/changelog/tnt-core-master.yaml";

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:18-3.6").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("postgres").withUsername("tnt_test").withPassword("tnt_test_secret");

    static final UUID TENANT_A = UUID.randomUUID();
    static final UUID TENANT_B = UUID.randomUUID();
    static final UUID USER_GO = UUID.randomUUID();
    static final UUID USER_GRANTED = UUID.randomUUID();
    static final UUID ROLE = UUID.randomUUID();
    static final UUID PARCEL = UUID.randomUUID();

    static DatabaseClient db;

    @BeforeAll
    static void migrateAndSeed() throws Exception {
        String name = "tnt_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword()); Statement s = c.createStatement()) {
            s.execute("CREATE DATABASE " + name);
        }
        String url = POSTGRES.getJdbcUrl().replaceFirst("/[^/?]+(\\?|$)", "/" + name + "$1");
        try (Connection conn = DriverManager.getConnection(url, POSTGRES.getUsername(), POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            boolean onClasspath = AdminSelectionListsIntegrationTest.class.getClassLoader().getResource(MASTER) != null;
            ResourceAccessor accessor = onClasspath ? new ClassLoaderResourceAccessor()
                    : new CompositeResourceAccessor(new DirectoryResourceAccessor(Path.of("src/main/resources")),
                            new ClassLoaderResourceAccessor());
            new Liquibase(MASTER, accessor, database).update(new Contexts(), new LabelExpression());
            conn.setAutoCommit(true);
            seed(conn);
        }
        db = DatabaseClient.create(new PostgresqlConnectionFactory(PostgresqlConnectionConfiguration.builder()
                .host(POSTGRES.getHost()).port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                .database(name).username(POSTGRES.getUsername()).password(POSTGRES.getPassword()).build()));
    }

    private static void exec(Connection conn, String sql) throws Exception {
        try (Statement s = conn.createStatement()) {
            s.execute(sql);
        }
    }

    private static void seed(Connection c) throws Exception {
        exec(c, "INSERT INTO agency_org.agencies (tenant_id, name, agency_code, type, status, registration_number, "
                + "addr_city, addr_country, contact_email, contact_phone) VALUES ('" + TENANT_A + "', 'Agence Akwa', 'AG-AKWA', "
                + "'CITY_AGENCY', 'ACTIVE', 'RC-1', 'Douala', 'CM', 'akwa@example.org', '+237600000001'), ('" + TENANT_B
                + "', 'Agence Bastos', 'AG-BASTOS', 'CITY_AGENCY', 'PENDING_VALIDATION', 'RC-2', 'Yaoundé', 'CM', "
                + "'bastos@example.org', '+237600000002')");
        exec(c, "INSERT INTO tnt_roles (id, tenant_id, code, name, scope_type) VALUES ('" + ROLE + "', '" + TENANT_A
                + "', 'TNT_CLIENT', 'Client', 'TENANT')");
        exec(c, "INSERT INTO tnt_user_role_assignments (id, tenant_id, user_id, role_id, scope_type, scope_id) "
                + "VALUES ('" + UUID.randomUUID() + "', '" + TENANT_A + "', '" + USER_GRANTED + "', '" + ROLE
                + "', 'TENANT', '" + TENANT_A + "')");
        exec(c, "INSERT INTO tnt_freelancer_organization (id, organization_id, tenant_id, trade_name, owner_actor_id, "
                + "registration_status, kyc_level) VALUES ('" + UUID.randomUUID() + "', '" + UUID.randomUUID() + "', '"
                + TENANT_A + "', 'Moto Express Ndjock', '" + UUID.randomUUID() + "', 'ACTIVE', 'BASIC')");
        exec(c, "INSERT INTO tnt_kyc_records (id, tenant_id, third_party_id, document_type, document_storage_key, "
                + "status, document_number) VALUES ('" + UUID.randomUUID() + "', '" + TENANT_A + "', '"
                + UUID.randomUUID() + "', 'CNI', 'secret/key', 'PENDING', 'CNI-0042')");
        exec(c, "INSERT INTO tnt_tp_ratings (id, tenant_id, rated_third_party_id, rater_actor_id, score, comment) "
                + "VALUES ('" + UUID.randomUUID() + "', '" + TENANT_B + "', '" + UUID.randomUUID() + "', '"
                + UUID.randomUUID() + "', 4.5, 'Très ponctuel')");
        exec(c, "INSERT INTO tnt_geography.points_of_interest (id, tenant_id, name, type, latitude, longitude, "
                + "city_code, is_verified) VALUES ('" + UUID.randomUUID() + "', '" + TENANT_A + "', 'Marché Mokolo', "
                + "'MARKET', 3.87, 11.5, 'YAO', true), ('" + UUID.randomUUID() + "', '" + TENANT_B
                + "', 'Gare de Bonabéri', 'STATION', 4.07, 9.7, 'DLA', false)");
        exec(c, "INSERT INTO tnt_market.market_listings (id, tenant_id, provider_id, provider_type, status, "
                + "visibility, display_name, contact_email, created_at, updated_at) VALUES ('" + UUID.randomUUID() + "', '" + TENANT_A
                + "', '" + UUID.randomUUID() + "', 'RELAY_POINT', 'PENDING_MODERATION', 'PUBLIC', "
                + "'Relais du Carrefour', 'relais@example.org', now(), now())");
        exec(c, "INSERT INTO tnt_parcels (id, weight_kg, width_cm, height_cm, length_cm, created_at, updated_at) "
                + "VALUES ('" + PARCEL + "', 1, 10, 10, 10, now(), now())");
        exec(c, "INSERT INTO tnt_disputes (id, tenant_id, reference, cause, category, priority, status, claimant_id, "
                + "claimant_type, respondent_id, respondent_type, description, filed_at, package_id) VALUES ('" + UUID.randomUUID() + "', '"
                + TENANT_A + "', 'DSP-2026-0001', 'DAMAGE', 'DAMAGED_PARCEL', 'HIGH', 'OPEN', 'c1', 'CLIENT', 'r1', "
                + "'DELIVERER', 'Colis abîmé', now(), '" + PARCEL + "')");
        exec(c, "INSERT INTO gofp_users (id, core_user_id, first_name, last_name, email) VALUES ('"
                + UUID.randomUUID() + "', '" + USER_GO + "', 'Awa', 'Ndiaye', 'awa@example.org')");
    }

    private static List<Map<String, Object>> rows(ResponseEntity<List<Map<String, Object>>> r) {
        return r.getBody();
    }

    private static long total(ResponseEntity<?> r) {
        return Long.parseLong(r.getHeaders().getFirst("X-Total-Count"));
    }

    @Test
    @DisplayName("agencies of every tenant, filtered, searched by name or city, with the total")
    void agencies() {
        var c = new AgencyAdminListController(db);
        var all = c.list(null, null, null, null, 0, 20).block();
        assertThat(total(all)).isGreaterThanOrEqualTo(2);
        assertThat(rows(all)).extracting(m -> m.get("tenant_id")).contains(TENANT_A, TENANT_B);
        assertThat(rows(c.list("bastos", null, null, null, 0, 20).block())).hasSize(1);
        assertThat(rows(c.list("YAOUNDÉ", null, null, null, 0, 20).block())).hasSize(1);
        assertThat(rows(c.list(null, "active", null, TENANT_A, 0, 20).block())).hasSize(1);
        assertThat(total(c.list("agence", null, null, null, 0, 1).block())).isEqualTo(2);
        assertThat(rows(c.list("agence", null, null, null, 0, 1).block())).hasSize(1);
    }

    @Test
    @DisplayName("role grants, freelancer organisations, tenants and users")
    void administrationLists() {
        var c = new AdminSelectionListsController(db);
        var grants = c.assignments(USER_GRANTED, null, null, 0, 20).block();
        assertThat(rows(grants)).hasSize(1);
        assertThat(rows(grants).get(0)).containsEntry("role_code", "TNT_CLIENT");
        assertThat(rows(c.assignments(USER_GRANTED, null, "OTHER", 0, 20).block())).isEmpty();

        assertThat(rows(c.freelancerOrgs("ndjock", "active", "basic", null, 0, 20).block())).hasSize(1);
        assertThat(rows(c.freelancerOrgs("nothing", null, null, null, 0, 20).block())).isEmpty();

        var tenants = c.tenants(null, 0, 100).block();
        assertThat(rows(tenants)).extracting(m -> m.get("id")).contains(TENANT_A.toString(), TENANT_B.toString());
        assertThat(rows(c.tenants("bastos", 0, 20).block())).extracting(m -> m.get("id"))
                .containsExactly(TENANT_B.toString());

        assertThat(rows(c.users("awa", 0, 20).block())).hasSize(1);
        assertThat(rows(c.users("AWA@EXAMPLE", 0, 20).block()).get(0)).containsEntry("name", "Awa Ndiaye");
        assertThat(rows(c.users(USER_GRANTED.toString().substring(0, 8), 0, 20).block())).hasSize(1);
        assertThat(rows(c.users(null, 0, 100).block())).extracting(m -> m.get("id")).contains(USER_GO, USER_GRANTED);
    }

    @Test
    @DisplayName("KYC records without the document keys, and ratings of every tenant")
    void tpLists() {
        var c = new TpAdminListsController(db);
        var kyc = c.kyc("pending", null, null, null, 0, 20).block();
        assertThat(rows(kyc)).hasSize(1);
        assertThat(rows(kyc).get(0)).doesNotContainKeys("document_storage_key", "selfie_storage_key");
        assertThat(rows(c.kyc("APPROVED", null, null, null, 0, 20).block())).isEmpty();
        assertThat(rows(c.kyc(null, null, null, "0042", 0, 20).block())).hasSize(1);
        assertThat(rows(c.ratings("ponctuel", null, null, null, 0, 20).block())).hasSize(1);
        assertThat(rows(c.ratings(null, TENANT_A, null, null, 0, 20).block())).isEmpty();
    }

    @Test
    @DisplayName("points of interest and relay hubs of every tenant")
    void geoLists() {
        var c = new GeoAdminListController(db);
        assertThat(rows(c.pois("mokolo", null, null, 0, 20).block())).hasSize(1);
        assertThat(rows(c.pois(null, null, false, 0, 20).block())).extracting(m -> m.get("name"))
                .contains("Gare de Bonabéri").doesNotContain("Marché Mokolo");
        assertThat(rows(c.pois("DLA", TENANT_B, null, 0, 20).block())).hasSize(1);
        assertThat(c.hubs(null, null, null, 0, 20).block().getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Test
    @DisplayName("marketplace providers list answers on the real schema")
    void providers() {
        var c = new AdminMarketProviderListController(db);
        assertThat(c.list(null, null, null, null, 0, 20).block().getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(total(c.list("zzz", "published", "AGENCY", TENANT_A.toString(), 0, 20).block())).isZero();
        assertThat(rows(c.list("relais", null, null, null, 0, 20).block())).extracting(m -> m.get("display_name"))
                .containsExactly("Relais du Carrefour");
        assertThat(rows(c.list(null, "PENDING_MODERATION", "relay_point", TENANT_A.toString(), 0, 20).block()))
                .hasSize(1);
        assertThat(rows(c.list(null, "published", null, null, 0, 20).block())).isEmpty();
    }

    @Test
    @DisplayName("a parcel's detail carries its disputes; its incidents list answers on the real schema")
    void parcelDetailCarriesDisputesAndIncidents() {
        var q = new MarketAdminQueryAdapter(db);
        assertThat(q.disputesOfParcel(PARCEL).collectList().block()).hasSize(1)
                .first().satisfies(m -> assertThat(m).containsEntry("reference", "DSP-2026-0001"));
        assertThat(q.disputesOfParcel(UUID.randomUUID()).collectList().block()).isEmpty();
        assertThat(q.incidentsOfParcel(PARCEL).collectList().block()).isEmpty();
    }
}
