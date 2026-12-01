package com.yowyob.tiibntick.core.geo.adapter.out.persistence;

import com.yowyob.tiibntick.core.geo.application.service.RelayHubApprovalService;
import com.yowyob.tiibntick.core.geo.domain.model.HubStatus;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import com.yowyob.tiibntick.core.geo.domain.model.RoadNodeId;
import io.r2dbc.spi.ConnectionFactories;
import io.r2dbc.spi.ConnectionFactory;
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
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-189 on a real PostGIS database migrated by the geo-core changelog: the reservation of a place is one conditional
 * statement — never above the capacity, even under concurrent deposits — and the release mirrors it.
 */
@Testcontainers
@Tag("integration")
@DisplayName("D-189 — atomic relay hub place reservation on PostGIS")
class R2dbcRelayHubSlotReservationIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:18-3.6").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_geo_slot_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    static R2dbcRelayHubRepository repository;
    static final UUID TENANT = UUID.randomUUID();
    static final UUID ADMIN = UUID.randomUUID();

    @BeforeAll
    static void migrateAndWire() throws Exception {
        try (Connection conn = jdbc()) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            new Liquibase("db/changelog/tnt-geo-master.yaml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts(), new LabelExpression());
        }
        ConnectionFactory cf = ConnectionFactories.get("r2dbc:postgresql://" + POSTGRES.getUsername() + ":"
                + POSTGRES.getPassword() + "@" + POSTGRES.getHost() + ":"
                + POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT) + "/" + POSTGRES.getDatabaseName());
        repository = new R2dbcRelayHubRepository(new R2dbcEntityTemplate(cf), DatabaseClient.create(cf));
    }

    private static Connection jdbc() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private static RelayHub approvedHub(int capacity) throws Exception {
        RoadNodeId node = RoadNodeId.generate();
        try (Connection c = jdbc(); var s = c.createStatement()) {
            s.execute("INSERT INTO tnt_geography.road_nodes (id, tenant_id, type, latitude, longitude, name, city_code) "
                    + "VALUES ('" + node.value() + "', '" + TENANT + "', 'RELAY_HUB', 3.8, 11.5, 'Relais', 'YDE')");
        }
        RelayHub hub = repository.save(RelayHub.create(TENANT, null, node, capacity, "op")).block();
        return new RelayHubApprovalService(repository, new StaticListableBeanFactory().getBeanProvider(
                com.yowyob.tiibntick.core.geo.application.port.out.IRelayHubApprovalListener.class))
                .approve(TENANT, hub.id(), ADMIN).block();
    }

    @Test
    @DisplayName("capacity 1: the reservation fills the hub (FULL); a second one is refused; the release reopens it")
    void reserveFillsThenRefusesThenReleaseReopens() throws Exception {
        RelayHub hub = approvedHub(1);
        RelayHub after = repository.reserveSlot(hub.id(), TENANT).block();
        assertThat(after.currentOccupancy()).isEqualTo(1);
        assertThat(after.status()).isEqualTo(HubStatus.FULL);

        assertThat(repository.reserveSlot(hub.id(), TENANT).blockOptional()).isEmpty();
        assertThat(repository.findById(hub.id(), TENANT).block().currentOccupancy()).isEqualTo(1);

        RelayHub released = repository.releaseSlot(hub.id(), TENANT).block();
        assertThat(released.currentOccupancy()).isZero();
        assertThat(released.status()).isEqualTo(HubStatus.ACTIVE);
        assertThat(repository.releaseSlot(hub.id(), TENANT).blockOptional()).as("never below 0").isEmpty();
        assertThat(repository.findById(hub.id(), TENANT).block().currentOccupancy()).isZero();
    }

    @Test
    @DisplayName("a hub not approved takes no reservation; the tenant must match")
    void notApprovedOrOtherTenant_refused() throws Exception {
        RoadNodeId node = RoadNodeId.generate();
        try (Connection c = jdbc(); var s = c.createStatement()) {
            s.execute("INSERT INTO tnt_geography.road_nodes (id, tenant_id, type, latitude, longitude, name, city_code) "
                    + "VALUES ('" + node.value() + "', '" + TENANT + "', 'RELAY_HUB', 3.8, 11.5, 'Relais', 'YDE')");
        }
        RelayHub pending = repository.save(RelayHub.create(TENANT, null, node, 3, "op")).block();
        assertThat(repository.reserveSlot(pending.id(), TENANT).blockOptional()).isEmpty();
        RelayHub approved = approvedHub(3);
        assertThat(repository.reserveSlot(approved.id(), UUID.randomUUID()).blockOptional()).isEmpty();
    }

    @Test
    @DisplayName("20 concurrent deposits on a hub of capacity 3: exactly 3 places taken, never above the capacity")
    void concurrentReservationsNeverExceedTheCapacity() throws Exception {
        RelayHub hub = approvedHub(3);
        List<RelayHub> won = Flux.range(0, 20)
                .flatMap(i -> repository.reserveSlot(hub.id(), TENANT).subscribeOn(Schedulers.parallel()), 20)
                .collectList().block();
        assertThat(won).hasSize(3);
        RelayHub read = repository.findById(hub.id(), TENANT).block();
        assertThat(read.currentOccupancy()).isEqualTo(3);
        assertThat(read.status()).isEqualTo(HubStatus.FULL);
    }

    @Test
    @DisplayName("two concurrent deposits on the last place: one wins")
    void lastPlace_oneWins() throws Exception {
        RelayHub hub = approvedHub(1);
        List<Boolean> results = Flux.merge(
                        repository.reserveSlot(hub.id(), TENANT).map(h -> true).defaultIfEmpty(false)
                                .subscribeOn(Schedulers.parallel()),
                        repository.reserveSlot(hub.id(), TENANT).map(h -> true).defaultIfEmpty(false)
                                .subscribeOn(Schedulers.parallel()))
                .collectList().block();
        assertThat(results).containsExactlyInAnyOrder(true, false);
        assertThat(repository.findById(hub.id(), TENANT).block().currentOccupancy()).isEqualTo(1);
    }
}
