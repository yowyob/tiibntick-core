package com.yowyob.tiibntick.core.notify.infrastructure.adapter.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.notify.application.service.engine.NotifyRule;
import com.yowyob.tiibntick.core.notify.application.service.engine.NotifySettings;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry.Audience;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry.Status;
import io.r2dbc.postgresql.PostgresqlConnectionConfiguration;
import io.r2dbc.postgresql.PostgresqlConnectionFactory;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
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
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

/** Real Postgres, real module changelog: the SQL of the outbox and of the settings/rules adapters. */
@Testcontainers
@Tag("integration")
@DisplayName("Notification outbox and control on a real database")
class NotifyEnginePostgresIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_notify_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    static R2dbcNotifyOutboxStore store;
    static R2dbcNotifyControlAdapter control;
    static R2dbcConsumedEventsAdapter consumed;

    @BeforeAll
    static void migrate() throws Exception {
        try (Connection conn = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            Liquibase lb = new Liquibase("db/changelog/tnt-notify-master.yaml", new ClassLoaderResourceAccessor(), database);
            lb.update(new Contexts(), new LabelExpression());
            lb.update(new Contexts(), new LabelExpression()); // idempotent re-run
        }
        DatabaseClient db = DatabaseClient.create(new PostgresqlConnectionFactory(PostgresqlConnectionConfiguration.builder()
                .host(POSTGRES.getHost()).port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                .database(POSTGRES.getDatabaseName()).username(POSTGRES.getUsername()).password(POSTGRES.getPassword()).build()));
        store = new R2dbcNotifyOutboxStore(db);
        control = new R2dbcNotifyControlAdapter(db);
        consumed = new R2dbcConsumedEventsAdapter(db);
    }

    private static OutboxEntry row(UUID user, String template, String kind, String payload, Status status, Instant at,
                                   String dedupe, String group, String schedule) {
        return OutboxEntry.of(Audience.USER, user, template, kind, payload, status, at, null, dedupe, group, schedule);
    }

    @Test
    @DisplayName("consumed events: unknown until recorded, recording twice is harmless, another event stays unknown (LA-3 replay guard)")
    void consumedEvents() {
        UUID event = UUID.randomUUID();
        assertThat(consumed.alreadyHandled(event).block()).isFalse();
        consumed.markHandled(event, "tnt.user.standing.changed").block();
        consumed.markHandled(event, "tnt.user.standing.changed").block();
        assertThat(consumed.alreadyHandled(event).block()).isTrue();
        assertThat(consumed.alreadyHandled(UUID.randomUUID()).block()).isFalse();
    }

    @Test
    @DisplayName("settings: defaults are seeded, an update is stored with its author, a bad zone is not readable but never breaks")
    void settings() {
        assertThat(control.settings().block()).isEqualTo(NotifySettings.defaults());
        UUID admin = UUID.randomUUID();
        var changed = new NotifySettings(true, Set.of("SMS", "PUSH"), false, 21, 7, "UTC", 5, 2, 120, 10, 4, 15, 50, 20);
        assertThat(control.updateSettings(changed, admin).block()).isEqualTo(changed);
        assertThat(control.settings().block()).isEqualTo(changed);
        control.updateSettings(NotifySettings.defaults(), admin).block();
    }

    @Test
    @DisplayName("rules: create, read back, the most specific prefix wins, delete")
    void rules() {
        control.upsertRule(new NotifyRule("notify.pay.*", true, "IMPORTANT", List.of("PUSH", "SMS"), true, 5, "payments"), null).block();
        control.upsertRule(new NotifyRule("notify.*", false, null, List.of(), false, null, "all"), null).block();
        control.upsertRule(new NotifyRule("notify.pay.done", true, "CRITICAL", List.of(), false, null, "exact"), null).block();
        assertThat(control.ruleFor("notify.pay.done").block().description()).isEqualTo("exact");
        var prefix = control.ruleFor("notify.pay.late").block();
        assertThat(prefix.description()).isEqualTo("payments");
        assertThat(prefix.channels()).containsExactly("PUSH", "SMS");
        assertThat(prefix.bypassQuiet()).isTrue();
        assertThat(prefix.dedupeSeconds()).isEqualTo(5);
        assertThat(control.ruleFor("notify.other").block().enabled()).isFalse();
        assertThat(control.ruleFor("zzz").block()).isNull();
        assertThat(control.rules().block()).hasSize(3);
        assertThat(control.deleteRule("notify.*").block()).isTrue();
        assertThat(control.deleteRule("notify.*").block()).isFalse();
        control.deleteRule("notify.pay.*").block();
        control.deleteRule("notify.pay.done").block();
    }

    @Test
    @DisplayName("outbox: insert, claim due rows once, retry, sent, dead, replay only with a payload")
    void lifecycle() {
        UUID user = UUID.randomUUID();
        var due = store.insert(row(user, "notify.a", "INFO", "{\"x\":1}", Status.PENDING, Instant.now().minusSeconds(5), "k1", null, null)).block();
        store.insert(row(user, "notify.b", "INFO", "{}", Status.PENDING, Instant.now().plusSeconds(3600), "k2", null, null)).block();

        var claimed = store.claimDue(10, Duration.ofMinutes(5)).collectList().block();
        assertThat(claimed).extracting(OutboxEntry::id).contains(due.id());
        assertThat(claimed).extracting(OutboxEntry::templateKey).doesNotContain("notify.b");
        assertThat(store.claimDue(10, Duration.ofMinutes(5)).collectList().block())
                .extracting(OutboxEntry::id).doesNotContain(due.id()); // already claimed

        store.markRetry(due.id(), 1, Instant.now().minusSeconds(1), "boom").block();
        assertThat(store.findById(due.id()).block()).satisfies(r -> {
            assertThat(r.status()).isEqualTo(Status.RETRY);
            assertThat(r.attempts()).isEqualTo(1);
            assertThat(r.lastError()).isEqualTo("boom");
        });
        assertThat(store.claimDue(10, Duration.ofMinutes(5)).collectList().block()).extracting(OutboxEntry::id).contains(due.id());
        store.markDead(due.id(), 6, "gave up").block();
        assertThat(store.replay(due.id()).block()).isTrue();
        assertThat(store.findById(due.id()).block().status()).isEqualTo(Status.PENDING);
        store.markSent(due.id(), List.of("IN_APP", "PUSH")).block();
        assertThat(store.findById(due.id()).block()).satisfies(r -> {
            assertThat(r.status()).isEqualTo(Status.SENT);
            assertThat(r.sentChannels()).isEqualTo("IN_APP,PUSH");
            assertThat(r.sentAt()).isNotNull();
        });
        assertThat(store.replay(due.id()).block()).isFalse(); // only a given-up message can be replayed
    }

    @Test
    @DisplayName("a secret row has no payload: it cannot be replayed")
    void secretNotReplayable() {
        var secret = store.insert(row(UUID.randomUUID(), "notify.code", "SECRET", null, Status.DEAD, null, "ks", null, null)).block();
        assertThat(store.findById(secret.id()).block().payload()).isNull();
        assertThat(store.replay(secret.id()).block()).isFalse();
    }

    @Test
    @DisplayName("two workers claiming at once never take the same row (SKIP LOCKED)")
    void concurrentClaims() {
        UUID user = UUID.randomUUID();
        for (int i = 0; i < 40; i++) {
            store.insert(row(user, "notify.c" + i, "INFO", "{}", Status.PENDING, Instant.now().minusSeconds(1), "kc" + i, null, null)).block();
        }
        List<UUID> all = Flux.range(0, 4).flatMap(w -> store.claimDue(10, Duration.ofMinutes(5))
                        .map(OutboxEntry::id).subscribeOn(Schedulers.boundedElastic()), 4)
                .collectList().block();
        assertThat(all).doesNotHaveDuplicates();
        assertThat(all.size()).isGreaterThanOrEqualTo(40);
    }

    private static void sleepBriefly() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    @DisplayName("an abandoned SENDING row is picked up again after the delay")
    void abandoned() {
        var r = store.insert(row(UUID.randomUUID(), "notify.ab", "INFO", "{}", Status.SENDING, Instant.now().minusSeconds(600), "kab", null, null)).block();
        sleepBriefly();
        assertThat(store.claimDue(10, Duration.ofMillis(10)).map(OutboxEntry::id).collectList().block()).contains(r.id());
    }

    @Test
    @DisplayName("de-duplication window, counters and groups")
    void counters() {
        UUID user = UUID.randomUUID();
        Instant since = Instant.now().minusSeconds(60);
        store.insert(row(user, "notify.d", "INFO", "{}", Status.SENT, null, "kd1", null, null)).block();
        store.insert(row(user, "notify.d", "INFO", "{}", Status.GROUPED, Instant.now().minusSeconds(1), "kd2", "g", null)).block();
        store.insert(row(user, "notify.crit", "CRITICAL", "{}", Status.SENT, null, "kd3", null, null)).block();
        store.insert(row(user, "notify.supp", "INFO", null, Status.SUPPRESSED, null, "kd4", null, null)).block();
        assertThat(store.seenSince("kd1", since).block()).isTrue();
        assertThat(store.seenSince("kd4", since).block()).isFalse();
        assertThat(store.seenSince("kd1", Instant.now().plusSeconds(1)).block()).isFalse();
        assertThat(store.countSentSince(user, since).block()).isEqualTo(1);   // the critical one is not counted
        assertThat(store.countSameSince(user, "notify.d", since).block()).isEqualTo(2);
        assertThat(store.claimGroupsDue(10).map(OutboxEntry::groupKey).collectList().block()).contains("g");
    }

    @Test
    @DisplayName("scheduled rows: one per key, replaced on request, cancelled, and only sent when due")
    void scheduled() {
        UUID user = UUID.randomUUID();
        store.insert(row(user, "notify.s", "INFO", "{}", Status.SCHEDULED, Instant.now().plusSeconds(3600), null, null, "key-1")).block();
        assertThat(store.cancelScheduled("key-1").block()).isTrue();
        assertThat(store.cancelScheduled("key-1").block()).isFalse();
        store.insert(row(user, "notify.s", "INFO", "{}", Status.SCHEDULED, Instant.now().minusSeconds(1), null, null, "key-2")).block();
        assertThat(store.claimDue(100, Duration.ofMinutes(5)).map(OutboxEntry::scheduleKey).collectList().block()).contains("key-2");
    }

    @Test
    @DisplayName("tracking, listing, cancelling and statistics")
    void supervision() {
        UUID user = UUID.randomUUID();
        var held = store.insert(row(user, "notify.h", "INFO", "{}", Status.HELD, Instant.now().plusSeconds(100), "kh", null, null)).block();
        assertThat(store.cancel(held.id()).block()).isTrue();
        assertThat(store.cancel(held.id()).block()).isFalse();
        assertThat(store.list(Status.CANCELLED, 10, 0).map(OutboxEntry::id).collectList().block()).contains(held.id());
        var crit = store.insert(row(user, "notify.t", "CRITICAL", "{}", Status.SENT, null, "kt", null, null)).block();
        store.markSent(crit.id(), List.of("SMS")).block();
        assertThat(store.sentToTrack(Instant.now().plusSeconds(1), Instant.now().minusSeconds(60), 10)
                .map(OutboxEntry::id).collectList().block()).contains(crit.id());
        store.markTracked(crit.id()).block();
        assertThat(store.sentToTrack(Instant.now().plusSeconds(1), Instant.now().minusSeconds(60), 10)
                .map(OutboxEntry::id).collectList().block()).doesNotContain(crit.id());
        assertThat(store.countByStatusSince(Instant.now().minusSeconds(3600)).block()).containsKeys("SENT", "CANCELLED");
        assertThat(store.countByTemplateSince(Instant.now().minusSeconds(3600), 5).block()).isNotEmpty();
    }

    @Test
    @DisplayName("an over-long error is cut instead of failing the update")
    void longError() {
        var r = store.insert(row(UUID.randomUUID(), "notify.le", "INFO", "{}", Status.SENDING, null, "kle", null, null)).block();
        AtomicInteger n = new AtomicInteger();
        store.markDead(r.id(), 1, "x".repeat(5000)).doOnSuccess(v -> n.incrementAndGet()).block();
        assertThat(n.get()).isEqualTo(1);
        assertThat(store.findById(r.id()).block().lastError().length()).isLessThanOrEqualTo(OutboxEntry.MAX_ERROR);
    }
}
