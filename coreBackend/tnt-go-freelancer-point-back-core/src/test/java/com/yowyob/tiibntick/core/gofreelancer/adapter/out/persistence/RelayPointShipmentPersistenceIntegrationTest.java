package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.GofpRelayPointShipmentR2dbcRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointShipment;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.r2dbc.autoconfigure.DataR2dbcAutoConfiguration;
import org.springframework.boot.r2dbc.autoconfigure.R2dbcAutoConfiguration;
import org.springframework.boot.r2dbc.autoconfigure.R2dbcTransactionManagerAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.test.StepVerifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** D-415 — the counter shipments of a relay point, on a real Postgres built from the module's changelog SQL. */
@SpringBootTest(classes = RelayPointShipmentPersistenceIntegrationTest.TestConfig.class)
@Testcontainers
@Tag("integration")
class RelayPointShipmentPersistenceIntegrationTest {

    static final UUID POINT_A = UUID.randomUUID();
    static final UUID POINT_B = UUID.randomUUID();

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_gofp_shipment_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    @BeforeAll
    static void createSchema() throws Exception {
        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement st = c.createStatement()) {
            st.execute("CREATE EXTENSION IF NOT EXISTS pgcrypto");
            st.execute("CREATE TABLE gofp_relay_points (id UUID PRIMARY KEY)");
            st.execute("INSERT INTO gofp_relay_points (id) VALUES ('" + POINT_A + "'), ('" + POINT_B + "')");
            st.execute(Files.readString(Path.of("src/main/resources/db/changelog/20270101_relay_point_shipments.sql")));
        }
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.r2dbc.url", () -> "r2dbc:postgresql://" + POSTGRES.getHost() + ":"
                + POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT) + "/" + POSTGRES.getDatabaseName());
        r.add("spring.r2dbc.username", POSTGRES::getUsername);
        r.add("spring.r2dbc.password", POSTGRES::getPassword);
    }

    @Autowired GofpRelayPointShipmentR2dbcRepository repository;

    private static GofpRelayPointShipment link(UUID point, UUID announcement, Instant at) {
        return GofpRelayPointShipment.builder().relayPointId(point).announcementId(announcement)
                .createdBy(UUID.randomUUID()).createdAt(at).build();
    }

    @Test
    @DisplayName("a point lists only its own shipments, most recent first; another point's are not there")
    void listedPerPoint() {
        UUID a1 = UUID.randomUUID();
        UUID a2 = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        Instant early = Instant.now().minus(2, ChronoUnit.HOURS).truncatedTo(ChronoUnit.MICROS);
        Instant late = Instant.now().truncatedTo(ChronoUnit.MICROS);
        repository.save(link(POINT_A, a1, early)).block();
        repository.save(link(POINT_A, a2, late)).block();
        repository.save(link(POINT_B, other, late)).block();

        StepVerifier.create(repository.findByRelayPointIdOrderByCreatedAtDesc(POINT_A).collectList()).assertNext(l -> {
            assertThat(l).extracting(GofpRelayPointShipment::getAnnouncementId).filteredOn(id -> id.equals(a1) || id.equals(a2) || id.equals(other))
                    .containsExactly(a2, a1);
            assertThat(l.get(0).getId()).isNotNull();
        }).verifyComplete();
        StepVerifier.create(repository.existsByRelayPointIdAndAnnouncementId(POINT_A, a1)).expectNext(true).verifyComplete();
        StepVerifier.create(repository.existsByRelayPointIdAndAnnouncementId(POINT_B, a1)).expectNext(false).verifyComplete();
        StepVerifier.create(repository.existsByRelayPointIdAndAnnouncementId(POINT_B, other)).expectNext(true).verifyComplete();
    }

    @Test
    @DisplayName("D-422: among a list of announcements and needs, the ones taken at a counter are found; the others are not")
    void counterOnesAreFoundAmongALargerList() {
        UUID atCounter = UUID.randomUUID();
        UUID needAtCounter = UUID.randomUUID();
        UUID plain = UUID.randomUUID();
        UUID plainNeed = UUID.randomUUID();
        GofpRelayPointShipment withNeed = link(POINT_A, atCounter, Instant.now());
        withNeed.setNeedId(needAtCounter);
        repository.save(withNeed).block();
        StepVerifier.create(repository.findByAnnouncementIdIn(java.util.List.of(atCounter, plain))
                .map(GofpRelayPointShipment::getAnnouncementId).collectList())
                .assertNext(ids -> assertThat(ids).containsExactly(atCounter)).verifyComplete();
        StepVerifier.create(repository.findByNeedIdIn(java.util.List.of(needAtCounter, plainNeed))
                .map(GofpRelayPointShipment::getNeedId).collectList())
                .assertNext(ids -> assertThat(ids).containsExactly(needAtCounter)).verifyComplete();
    }

    @Test
    @DisplayName("the database refuses to link one announcement to two points")
    void oneAnnouncementOnePoint() {
        UUID announcement = UUID.randomUUID();
        repository.save(link(POINT_A, announcement, Instant.now())).block();
        StepVerifier.create(repository.save(link(POINT_B, announcement, Instant.now())))
                .expectError(org.springframework.dao.DataIntegrityViolationException.class).verify();
    }

    @Configuration
    @Import({R2dbcAutoConfiguration.class, R2dbcTransactionManagerAutoConfiguration.class, DataR2dbcAutoConfiguration.class})
    @EnableR2dbcRepositories(basePackageClasses = GofpRelayPointShipmentR2dbcRepository.class,
            includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = GofpRelayPointShipmentR2dbcRepository.class))
    static class TestConfig {
        @Bean GofpRelayPointShipmentRepositoryAdapter adapter(GofpRelayPointShipmentR2dbcRepository repo) {
            return new GofpRelayPointShipmentRepositoryAdapter(repo);
        }
    }
}
