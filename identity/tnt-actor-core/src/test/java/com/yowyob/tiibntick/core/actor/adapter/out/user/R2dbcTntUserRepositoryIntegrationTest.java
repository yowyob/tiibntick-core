package com.yowyob.tiibntick.core.actor.adapter.out.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.actor.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Flux;

/** The person registry on a real PostGIS migrated by the real actor changelog. */
class R2dbcTntUserRepositoryIntegrationTest {

    private static PostgisTestDatabase database;
    private static DatabaseClient client;
    private static R2dbcTntUserRepository repository;

    @BeforeAll
    static void start() throws Exception {
        database = PostgisTestDatabase.start();
        database.migrate();
        client = DatabaseClient.create(database.connectionFactory());
        repository = new R2dbcTntUserRepository(client);
    }

    @AfterAll
    static void stop() throws Exception {
        database.close();
    }

    @Test
    void firstRequestCreatesTheRowAndLinksTheKernelActor() {
        UUID user = UUID.randomUUID(), tenant = UUID.randomUUID(), actor = UUID.randomUUID();

        TntUser created = repository.touch(user, tenant, actor, "GO").block(Duration.ofSeconds(10));

        assertThat(created.userId()).isEqualTo(user);
        assertThat(created.firstSeenTenantId()).isEqualTo(tenant);
        assertThat(created.firstSeenPlatform()).isEqualTo("GO");
        assertThat(created.kernelActorId()).isEqualTo(actor);
        assertThat(created.status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(created.identityKycStatus()).isEqualTo("PENDING");
        assertThat(created.identityVerified()).isFalse();
    }

    @Test
    void thePersonIsFoundByTheirKernelActorId() {
        UUID user = UUID.randomUUID(), tenant = UUID.randomUUID(), actor = UUID.randomUUID();
        repository.touch(user, tenant, actor, null).block(Duration.ofSeconds(10));

        assertThat(repository.findByKernelActorId(actor).block(Duration.ofSeconds(10)).userId()).isEqualTo(user);
        assertThat(repository.findByKernelActorId(UUID.randomUUID()).blockOptional(Duration.ofSeconds(10))).isEmpty();
        assertThat(repository.findByKernelActorId(null).blockOptional(Duration.ofSeconds(10))).isEmpty();
    }

    @Test
    void repeatedAndConcurrentRequestsMakeOneRow() {
        UUID user = UUID.randomUUID(), tenant = UUID.randomUUID(), actor = UUID.randomUUID();

        List<TntUser> results = Flux.fromStream(IntStream.range(0, 30).boxed())
                .flatMap(i -> repository.touch(user, tenant, actor, null), 30)
                .collectList().block(Duration.ofSeconds(20));

        assertThat(results).hasSize(30).allMatch(u -> u.userId().equals(user));
        Long rows = client.sql("SELECT count(*) AS n FROM tnt_actor.tnt_user WHERE user_id = :u").bind("u", user)
                .map((r, m) -> r.get("n", Long.class)).one().block();
        assertThat(rows).isEqualTo(1L);
    }

    @Test
    void exactlyOneOfManySimultaneousFirstRequestsCreatesTheRow() {
        // the welcome of a new person is sent by the request that creates the row, so there must be exactly one
        UUID user = UUID.randomUUID(), tenant = UUID.randomUUID(), actor = UUID.randomUUID();

        List<ITntUserRepository.Touched> results = Flux.fromStream(IntStream.range(0, 30).boxed())
                .flatMap(i -> repository.touchReporting(user, tenant, actor, null), 30)
                .collectList().block(Duration.ofSeconds(20));

        assertThat(results).hasSize(30);
        assertThat(results.stream().filter(ITntUserRepository.Touched::created).count()).isEqualTo(1L);
        assertThat(repository.touchReporting(user, tenant, actor, null).block(Duration.ofSeconds(10)).created()).isFalse();
    }

    @Test
    void theKernelActorIsRecordedOnceAndNeverOverwritten() {
        UUID user = UUID.randomUUID(), tenant = UUID.randomUUID();
        UUID first = UUID.randomUUID(), other = UUID.randomUUID();

        repository.touch(user, tenant, null, null).block();                       // connects without the claim
        assertThat(repository.findById(user).block().kernelActorId()).isNull();
        repository.touch(user, tenant, first, null).block();                      // the claim arrives: recorded
        TntUser again = repository.touch(user, tenant, other, null).block();      // a different value: ignored

        assertThat(again.kernelActorId()).isEqualTo(first);
    }

    @Test
    void aKernelActorAlreadyOwnedByAnotherPersonIsNotLinkedTwice() {
        UUID tenant = UUID.randomUUID(), actor = UUID.randomUUID();
        UUID owner = UUID.randomUUID(), intruder = UUID.randomUUID();

        repository.touch(owner, tenant, actor, null).block();
        TntUser refused = repository.touch(intruder, tenant, actor, null).block();

        assertThat(refused.kernelActorId()).isNull();                              // never merge two people
        assertThat(repository.findById(owner).block().kernelActorId()).isEqualTo(actor);
    }

    @Test
    void anElapsedSuspensionIsEffectivelyActive() {
        UUID user = UUID.randomUUID();
        repository.touch(user, UUID.randomUUID(), null, null).block();
        client.sql("UPDATE tnt_actor.tnt_user SET status = 'SUSPENDED', status_reason = 'test', "
                + "status_until = now() - interval '1 minute' WHERE user_id = :u").bind("u", user).fetch().rowsUpdated().block();

        TntUser stored = repository.findById(user).block();

        assertThat(stored.status()).isEqualTo(AccountStatus.SUSPENDED);
        assertThat(stored.effectiveStatus(java.time.Instant.now())).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void theMigrationCreatesOneRowPerPersonWithAProfileAndNoKernelLink() throws Exception {
        try (PostgisTestDatabase upgrade = PostgisTestDatabase.start()) {
            upgrade.migrateAllBut(3);                                              // everything but the registry changesets
            UUID person = UUID.randomUUID(), tenantA = UUID.randomUUID(), tenantB = UUID.randomUUID();
            insertClientProfile(upgrade, tenantA, person, "2026-01-10T10:00:00Z");
            insertClientProfile(upgrade, tenantB, person, "2026-03-01T10:00:00Z");  // same person, later, other tenant

            upgrade.migrate();                                                     // applies the registry changeset

            var db = DatabaseClient.create(upgrade.connectionFactory());
            TntUser row = new R2dbcTntUserRepository(db).findById(person).block();
            assertThat(row).isNotNull();
            assertThat(row.firstSeenTenantId()).isEqualTo(tenantA);                // the oldest profile gives the first presence
            assertThat(row.kernelActorId()).isNull();                              // filled at the next connection
            assertThat(row.status()).isEqualTo(AccountStatus.ACTIVE);
            Long rows = db.sql("SELECT count(*) AS n FROM tnt_actor.tnt_user").map((r, m) -> r.get("n", Long.class)).one().block();
            assertThat(rows).isEqualTo(1L);
        }
    }

    @Test
    void theMigrationCarriesExistingIdentityVerificationsOverToThePerson() throws Exception {
        try (PostgisTestDatabase upgrade = PostgisTestDatabase.start()) {
            upgrade.migrateAllBut(3);
            UUID verified = UUID.randomUUID(), reviewing = UUID.randomUUID(), pending = UUID.randomUUID(), rejected = UUID.randomUUID();
            UUID tenant = UUID.randomUUID();
            insertClientProfile(upgrade, tenant, verified, "2026-01-10T10:00:00Z", "VERIFIED");
            insertClientProfile(upgrade, tenant, reviewing, "2026-01-10T10:00:00Z", "UNDER_REVIEW");
            insertClientProfile(upgrade, tenant, pending, "2026-01-10T10:00:00Z", "PENDING");
            insertClientProfile(upgrade, tenant, rejected, "2026-01-10T10:00:00Z", "REJECTED");

            upgrade.migrate();

            var repo = new R2dbcTntUserRepository(DatabaseClient.create(upgrade.connectionFactory()));
            assertThat(repo.findById(verified).block().identityKycStatus()).isEqualTo("VERIFIED");
            assertThat(repo.findById(verified).block().identityVerifiedAt()).isNotNull();
            assertThat(repo.findById(reviewing).block().identityKycStatus()).isEqualTo("UNDER_REVIEW");
            assertThat(repo.findById(pending).block().identityKycStatus()).isEqualTo("PENDING");
            assertThat(repo.findById(rejected).block().identityKycStatus()).isEqualTo("PENDING");
        }
    }

    private static void insertClientProfile(PostgisTestDatabase db, UUID tenant, UUID actor, String createdAt, String kyc) throws Exception {
        db.execute("INSERT INTO tnt_actor.client_profiles (id, tenant_id, actor_id, kyc_status, created_at, updated_at) VALUES ('"
                + UUID.randomUUID() + "','" + tenant + "','" + actor + "','" + kyc + "','" + createdAt + "','" + createdAt + "')");
    }

    private static void insertClientProfile(PostgisTestDatabase db, UUID tenant, UUID actor, String createdAt) throws Exception {
        db.execute("INSERT INTO tnt_actor.client_profiles (id, tenant_id, actor_id, created_at, updated_at) VALUES ('"
                + UUID.randomUUID() + "','" + tenant + "','" + actor + "','" + createdAt + "','" + createdAt + "')");
    }
}
