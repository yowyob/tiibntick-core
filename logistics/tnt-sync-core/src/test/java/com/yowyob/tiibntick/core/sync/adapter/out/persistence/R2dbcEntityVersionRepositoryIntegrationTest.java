package com.yowyob.tiibntick.core.sync.adapter.out.persistence;

import com.yowyob.tiibntick.core.sync.domain.model.EntityVersionRecord;
import com.yowyob.tiibntick.core.sync.domain.model.SyncViewer;
import com.yowyob.tiibntick.core.sync.domain.model.enums.DeltaOperation;
import io.r2dbc.spi.ConnectionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for R2dbcEntityVersionRepository using Testcontainers PostgreSQL.
 * Verifies upsert, findCurrent, findChangedSince, and countChangedSince.
 *
 * Tagged @Tag("integration") — runs separately via Failsafe plugin.
 *
 * Author: MANFOUO Braun
 */
@Testcontainers
@Tag("integration")
class R2dbcEntityVersionRepositoryIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_sync_test")
            .withUsername("tnt_test")
            .withPassword("tnt_test_secret");

    private R2dbcEntityVersionRepository repository;
    private DatabaseClient databaseClient;

    private static final String TENANT_ID = "tenant-integration-test";

    @BeforeEach
    void setUp() {
        io.r2dbc.postgresql.PostgresqlConnectionConfiguration config =
                io.r2dbc.postgresql.PostgresqlConnectionConfiguration.builder()
                        .host(POSTGRES.getHost())
                        .port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                        .database(POSTGRES.getDatabaseName())
                        .username(POSTGRES.getUsername())
                        .password(POSTGRES.getPassword())
                        .build();

        ConnectionFactory connectionFactory = new io.r2dbc.postgresql.PostgresqlConnectionFactory(config);
        R2dbcEntityTemplate template = new R2dbcEntityTemplate(connectionFactory);
        databaseClient = DatabaseClient.create(connectionFactory);

        repository = new R2dbcEntityVersionRepository(template, databaseClient);

        // the real migrations: table, version trigger, scope keys, trigger that keeps the date of a scope update
        applyMigration("001_create_sync_tables.sql");
        applyMigration("002_create_entity_version_trigger.sql");
        applyMigration("004_entity_version_scope_keys.sql");
        applyMigration("005_entity_version_keep_date_on_scope_update.sql");

        // Clean test data
        databaseClient.sql("DELETE FROM tnt_entity_version WHERE tenant_id = :tenantId")
                .bind("tenantId", TENANT_ID)
                .then()
                .block();
    }

    private EntityVersionRecord buildRecord(String aggregateType, String aggregateId, DeltaOperation op) {
        return new EntityVersionRecord(
                TENANT_ID, aggregateType, aggregateId,
                System.currentTimeMillis(), op,
                "{\"id\":\"" + aggregateId + "\"}",
                LocalDateTime.now(), "test-user");
    }

    @Test
    @DisplayName("upsert() inserts a new record successfully")
    void upsertInsertsRecord() {
        EntityVersionRecord record = buildRecord("MISSION", "M-001", DeltaOperation.CREATED);

        StepVerifier.create(
                repository.upsert(record)
                        .then(repository.findCurrent(TENANT_ID, "MISSION", "M-001"))
        )
        .assertNext(found -> {
            assertThat(found.aggregateType()).isEqualTo("MISSION");
            assertThat(found.aggregateId()).isEqualTo("M-001");
            assertThat(found.tenantId()).isEqualTo(TENANT_ID);
        })
        .verifyComplete();
    }

    @Test
    @DisplayName("upsert() updates existing record on conflict (ON CONFLICT DO UPDATE)")
    void upsertUpdatesExistingRecord() {
        EntityVersionRecord initial = buildRecord("MISSION", "M-002", DeltaOperation.CREATED);
        EntityVersionRecord updated = new EntityVersionRecord(
                TENANT_ID, "MISSION", "M-002",
                System.currentTimeMillis() + 1000,
                DeltaOperation.STATUS_CHANGED, "{\"status\":\"PICKED_UP\"}",
                LocalDateTime.now(), "dispatcher");

        StepVerifier.create(
                repository.upsert(initial)
                        .then(repository.upsert(updated))
                        .then(repository.findCurrent(TENANT_ID, "MISSION", "M-002"))
        )
        .assertNext(found -> {
            assertThat(found.operation()).isEqualTo(DeltaOperation.STATUS_CHANGED);
            assertThat(found.payloadJson()).contains("PICKED_UP");
        })
        .verifyComplete();
    }

    @Test
    @DisplayName("findCurrent() returns empty Mono for non-existent aggregate")
    void findCurrentReturnsEmptyForMissing() {
        StepVerifier.create(repository.findCurrent(TENANT_ID, "PACKAGE", "PKG-GHOST"))
                .verifyComplete();
    }

    @Test
    @DisplayName("findChangedSince() returns only records after the cutoff time")
    void findChangedSinceReturnsCorrectSubset() {
        LocalDateTime beforeInsert = LocalDateTime.now().minusSeconds(1);

        EntityVersionRecord r1 = buildRecord("MISSION", "M-010", DeltaOperation.CREATED);
        EntityVersionRecord r2 = buildRecord("PACKAGE", "PKG-010", DeltaOperation.UPDATED);

        StepVerifier.create(
                repository.upsert(r1)
                        .then(repository.upsert(r2))
                        .thenMany(repository.findChangedSince(TENANT_ID, beforeInsert, null, 100, SyncViewer.everything()))
        )
        .expectNextCount(2)
        .verifyComplete();
    }

    @Test
    @DisplayName("findChangedSince() filters by aggregate type when filter is provided")
    void findChangedSinceFiltersAggregateTypes() {
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);

        StepVerifier.create(
                repository.upsert(buildRecord("MISSION", "M-020", DeltaOperation.CREATED))
                        .then(repository.upsert(buildRecord("PACKAGE", "PKG-020", DeltaOperation.CREATED)))
                        .then(repository.upsert(buildRecord("RELAY_HUB", "HUB-020", DeltaOperation.UPDATED)))
                        .thenMany(repository.findChangedSince(TENANT_ID, before, Set.of("MISSION", "PACKAGE"), 100, SyncViewer.everything()))
        )
        .expectNextCount(2)
        .verifyComplete();
    }

    @Test
    @DisplayName("countChangedSince() returns correct count")
    void countChangedSinceReturnsCorrectCount() {
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);

        StepVerifier.create(
                repository.upsert(buildRecord("MISSION", "M-030", DeltaOperation.CREATED))
                        .then(repository.upsert(buildRecord("MISSION", "M-031", DeltaOperation.UPDATED)))
                        .then(repository.countChangedSince(TENANT_ID, before, SyncViewer.everything()))
        )
        .assertNext(count -> assertThat(count).isGreaterThanOrEqualTo(2))
        .verifyComplete();
    }

    private static void applyMigration(String file) {
        try (var in = R2dbcEntityVersionRepositoryIntegrationTest.class.getResourceAsStream("/db/changelog/changes/" + file);
             var connection = POSTGRES.createConnection("");
             var statement = connection.createStatement()) {
            statement.execute(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Migration " + file + " failed", e);
        }
    }

    private EntityVersionRecord scoped(String type, String id, java.util.List<String> keys) {
        return buildRecord(type, id, DeltaOperation.CREATED).withScope(keys, false);
    }

    private java.util.List<String> idsFor(SyncViewer viewer) {
        return repository.findChangedSince(TENANT_ID, LocalDateTime.now().minusDays(1), null, 100, viewer)
                .map(EntityVersionRecord::aggregateId).collectList().block();
    }

    @Test
    @DisplayName("D-362: a caller reads its own rows, its agency's and the public ones; never another person's")
    void viewerReadsOnlyItsScope() {
        repository.upsert(scoped("DELIVERY", "mine", java.util.List.of("u:alice", "o:org-1"))).block();
        repository.upsert(scoped("DELIVERY", "agency", java.util.List.of("u:bob", "a:agency-1"))).block();
        repository.upsert(scoped("DELIVERY", "other", java.util.List.of("u:carol", "a:agency-2"))).block();
        repository.upsert(scoped("RELAY_HUB", "hub", java.util.List.of("*"))).block();
        repository.upsert(buildRecord("DELIVERY", "unkeyed", DeltaOperation.CREATED)).block();   // keys never computed

        assertThat(idsFor(new SyncViewer(Set.of("*", "u:alice"), Set.of(), false)))
                .containsExactlyInAnyOrder("mine", "hub");
        assertThat(idsFor(new SyncViewer(Set.of("*", "u:dave", "a:agency-1"), Set.of(), false)))
                .containsExactlyInAnyOrder("agency", "hub");
        assertThat(idsFor(SyncViewer.nobody())).containsExactly("hub");
    }

    @Test
    @DisplayName("D-362: tenant-wide staff of a type reads every row of that type, including the rows with no key")
    void tenantWideStaffReadsItsTypes() {
        repository.upsert(scoped("DISPUTE", "d1", java.util.List.of("u:x"))).block();
        repository.upsert(buildRecord("DISPUTE", "d2", DeltaOperation.CREATED)).block();
        repository.upsert(scoped("INCIDENT", "i1", java.util.List.of("u:x"))).block();

        assertThat(idsFor(new SyncViewer(Set.of("*"), Set.of("DISPUTE"), false)))
                .containsExactlyInAnyOrder("d1", "d2");
        assertThat(idsFor(SyncViewer.everything())).containsExactlyInAnyOrder("d1", "d2", "i1");
    }

    @Test
    @DisplayName("D-362: the page is a page of what the caller reads (the filter is in the query)")
    void limitAppliesToTheVisibleRows() {
        for (int i = 0; i < 5; i++) {
            repository.upsert(scoped("DELIVERY", "foreign-" + i, java.util.List.of("u:other"))).block();
        }
        repository.upsert(scoped("DELIVERY", "mine", java.util.List.of("u:alice"))).block();

        var viewer = new SyncViewer(Set.of("u:alice"), Set.of(), false);
        StepVerifier.create(repository.findChangedSince(TENANT_ID, LocalDateTime.now().minusDays(1), null, 2, viewer)
                        .map(EntityVersionRecord::aggregateId))
                .expectNext("mine")
                .verifyComplete();
        StepVerifier.create(repository.countChangedSince(TENANT_ID, LocalDateTime.now().minusDays(1), viewer))
                .expectNext(1L)
                .verifyComplete();
    }

    @Test
    @DisplayName("D-362: keys are replaced on a new change, added to on a merge, kept when the change states none")
    void keysReplacedMergedOrKept() {
        repository.upsert(scoped("DELIVERY", "d", java.util.List.of("u:a", "u:b"))).block();
        repository.upsert(scoped("DELIVERY", "d", java.util.List.of("u:c"))).block();
        assertThat(repository.findCurrent(TENANT_ID, "DELIVERY", "d").block().scopeKeys()).containsExactly("u:c");

        repository.upsert(buildRecord("DELIVERY", "d", DeltaOperation.UPDATED).withScope(java.util.List.of("u:d", "u:c"), true))
                .block();
        assertThat(repository.findCurrent(TENANT_ID, "DELIVERY", "d").block().scopeKeys())
                .containsExactlyInAnyOrder("u:c", "u:d");

        repository.upsert(buildRecord("DELIVERY", "d", DeltaOperation.UPDATED)).block();
        assertThat(repository.findCurrent(TENANT_ID, "DELIVERY", "d").block().scopeKeys())
                .containsExactlyInAnyOrder("u:c", "u:d");
    }

    @Test
    @DisplayName("D-362: the backfill finds the rows without keys and gives them keys without moving their date or version")
    void backfillKeepsDateAndVersion() {
        repository.upsert(buildRecord("DELIVERY", "old", DeltaOperation.CREATED)).block();
        var before = repository.findCurrent(TENANT_ID, "DELIVERY", "old").block();

        assertThat(repository.findWithoutScope(100).filter(r -> r.tenantId().equals(TENANT_ID)).collectList().block())
                .extracting(EntityVersionRecord::aggregateId).contains("old");
        repository.updateScope(TENANT_ID, "DELIVERY", "old", java.util.List.of("u:alice")).block();

        var after = repository.findCurrent(TENANT_ID, "DELIVERY", "old").block();
        assertThat(after.scopeKeys()).containsExactly("u:alice");
        assertThat(after.updatedAt()).isEqualTo(before.updatedAt());
        assertThat(after.version()).isEqualTo(before.version());
        assertThat(repository.findWithoutScope(100).filter(r -> r.tenantId().equals(TENANT_ID)).collectList().block())
                .extracting(EntityVersionRecord::aggregateId).doesNotContain("old");
    }
}
