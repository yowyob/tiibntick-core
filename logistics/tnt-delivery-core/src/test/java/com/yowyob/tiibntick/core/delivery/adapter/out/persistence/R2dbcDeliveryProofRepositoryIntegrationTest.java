package com.yowyob.tiibntick.core.delivery.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.delivery.domain.model.entity.DeliveryProofRecord;
import io.r2dbc.spi.ConnectionFactories;
import io.r2dbc.spi.ConnectionFactory;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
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
import org.testcontainers.utility.DockerImageName;

/** D-371 on a real PostGIS migrated by the delivery changelog: one proof per delivery, freezing, media hold, purge. */
@Testcontainers
@Tag("integration")
@DisplayName("D-371 — proofs of delivery kept by the Core on PostGIS")
class R2dbcDeliveryProofRepositoryIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:18-3.6").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_delivery_proof_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    static final Duration WAIT = Duration.ofSeconds(15);
    static R2dbcDeliveryProofRepository repository;

    @BeforeAll
    static void migrate() throws Exception {
        try (Connection conn = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            new Liquibase("db/changelog/tnt-delivery-master.yaml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts(), new LabelExpression());
        }
        ConnectionFactory cf = ConnectionFactories.get("r2dbc:postgresql://" + POSTGRES.getUsername() + ":"
                + POSTGRES.getPassword() + "@" + POSTGRES.getHost() + ":"
                + POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT) + "/" + POSTGRES.getDatabaseName());
        repository = new R2dbcDeliveryProofRepository(DatabaseClient.create(cf));
    }

    private static DeliveryProofRecord proof(UUID delivery, UUID parcel, UUID photoFile, Instant at, String photoUrl) {
        return new DeliveryProofRecord(UUID.randomUUID(), UUID.randomUUID(), delivery, parcel, photoUrl, photoFile,
                "a".repeat(64), "https://media/sig.png", UUID.randomUUID(), "b".repeat(64), 3.848, 11.502,
                UUID.randomUUID(), "GO", at, false, null, null);
    }

    @Test
    void theFirstClosureWinsAndEveryFieldIsReadBack() {
        UUID delivery = UUID.randomUUID();
        UUID photoFile = UUID.randomUUID();
        DeliveryProofRecord first = proof(delivery, UUID.randomUUID(), photoFile, Instant.parse("2026-12-25T10:00:00Z"),
                "https://media/first.jpg");
        repository.saveOnce(first).block(WAIT);
        DeliveryProofRecord kept = repository.saveOnce(proof(delivery, null, null, Instant.now(), "https://media/second.jpg"))
                .block(WAIT);
        assertThat(kept.photoUrl()).isEqualTo("https://media/first.jpg");
        DeliveryProofRecord read = repository.findByDeliveryId(delivery).block(WAIT);
        assertThat(read.id()).isEqualTo(first.id());
        assertThat(read.photoFileId()).isEqualTo(photoFile);
        assertThat(read.gpsLat()).isEqualTo(3.848);
        assertThat(read.gpsLng()).isEqualTo(11.502);
        assertThat(read.source()).isEqualTo("GO");
        assertThat(read.capturedAt()).isEqualTo(Instant.parse("2026-12-25T10:00:00Z"));
        assertThat(read.frozen()).isFalse();
    }

    @Test
    void aDisputeFreezesHoldsTheFilesAndTheOutcomeReleases() {
        UUID parcel = UUID.randomUUID();
        UUID delivery = UUID.randomUUID();
        UUID photoFile = UUID.randomUUID();
        UUID dispute = UUID.randomUUID();
        repository.saveOnce(proof(delivery, parcel, photoFile, Instant.parse("2020-01-01T00:00:00Z"), "https://m/p.jpg"))
                .block(WAIT);

        assertThat(repository.isFileHeld(photoFile).block(WAIT)).isFalse();
        assertThat(repository.freezeByParcel(parcel, dispute, Instant.now()).block(WAIT)).isEqualTo(1L);
        assertThat(repository.isFileHeld(photoFile).block(WAIT)).isTrue();
        DeliveryProofRecord frozen = repository.findByDeliveryId(delivery).block(WAIT);
        assertThat(frozen.frozen()).isTrue();
        assertThat(frozen.frozenDisputeId()).isEqualTo(dispute);

        // an old proof that is frozen is never purged
        assertThat(repository.deleteCapturedBefore(Instant.parse("2025-01-01T00:00:00Z")).block(WAIT)).isZero();
        assertThat(repository.findByDeliveryId(delivery).block(WAIT)).isNotNull();

        assertThat(repository.unfreezeByDispute(dispute).block(WAIT)).isEqualTo(1L);
        assertThat(repository.isFileHeld(photoFile).block(WAIT)).isFalse();
        assertThat(repository.deleteCapturedBefore(Instant.parse("2025-01-01T00:00:00Z")).block(WAIT)).isGreaterThanOrEqualTo(1L);
        assertThat(repository.findByDeliveryId(delivery).block(WAIT)).isNull();
    }

    @Test
    void aRecentProofSurvivesThePurge() {
        UUID delivery = UUID.randomUUID();
        repository.saveOnce(proof(delivery, null, null, Instant.now(), "https://m/recent.jpg")).block(WAIT);
        repository.deleteCapturedBefore(Instant.now().minusSeconds(3600)).block(WAIT);
        assertThat(repository.findByDeliveryId(delivery).block(WAIT)).isNotNull();
    }
}
