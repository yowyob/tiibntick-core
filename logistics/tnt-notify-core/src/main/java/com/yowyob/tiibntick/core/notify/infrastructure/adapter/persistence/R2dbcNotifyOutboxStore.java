package com.yowyob.tiibntick.core.notify.infrastructure.adapter.persistence;

import com.yowyob.tiibntick.core.notify.application.port.out.INotifyOutboxStore;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import io.r2dbc.spi.Readable;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** PostgreSQL outbox. Claiming uses {@code FOR UPDATE SKIP LOCKED}, so several instances can drain it together. */
public class R2dbcNotifyOutboxStore implements INotifyOutboxStore {

    private static final String COLUMNS = "id, audience, user_id, template_key, notify_kind, payload, status, attempts, "
            + "available_at, created_at, updated_at, sent_at, sent_channels, last_error, hold_reason, dedupe_key, "
            + "group_key, schedule_key, tracked";

    private static final String NOT_CRITICAL = "notify_kind NOT IN ('CRITICAL', 'SECRET')";

    private final DatabaseClient db;

    public R2dbcNotifyOutboxStore(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<OutboxEntry> insert(OutboxEntry e) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO notify_outbox (" + COLUMNS + ") VALUES (:id, :audience, "
                + ":user, :tpl, :kind, :payload, :status, :attempts, :available, :created, :updated, :sent, :channels, "
                + ":error, :hold, :dedupe, :grp, :sched, :tracked)")
                .bind("id", e.id()).bind("audience", e.audience().name()).bind("tpl", e.templateKey())
                .bind("kind", e.notifyKind()).bind("status", e.status().name()).bind("attempts", e.attempts())
                .bind("available", at(e.availableAt())).bind("created", at(e.createdAt())).bind("updated", at(e.updatedAt()))
                .bind("tracked", e.tracked());
        spec = nullable(spec, "user", e.userId(), UUID.class);
        spec = nullable(spec, "payload", e.payload(), String.class);
        spec = nullable(spec, "sent", e.sentAt() == null ? null : at(e.sentAt()), OffsetDateTime.class);
        spec = nullable(spec, "channels", e.sentChannels(), String.class);
        spec = nullable(spec, "error", e.lastError(), String.class);
        spec = nullable(spec, "hold", e.holdReason(), String.class);
        spec = nullable(spec, "dedupe", e.dedupeKey(), String.class);
        spec = nullable(spec, "grp", e.groupKey(), String.class);
        spec = nullable(spec, "sched", e.scheduleKey(), String.class);
        return spec.fetch().rowsUpdated().thenReturn(e);
    }

    @Override
    public Flux<OutboxEntry> claimDue(int limit, Duration abandonedAfter) {
        return db.sql("UPDATE notify_outbox SET status = 'SENDING', updated_at = now() WHERE id IN ("
                        + "SELECT id FROM notify_outbox WHERE ((status IN ('PENDING', 'RETRY', 'HELD', 'SCHEDULED') AND available_at <= now()) "
                        + "OR (status = 'SENDING' AND updated_at < now() - make_interval(secs => :abandoned))) "
                        + "ORDER BY available_at LIMIT :n FOR UPDATE SKIP LOCKED) RETURNING " + COLUMNS)
                .bind("abandoned", (double) abandonedAfter.toSeconds()).bind("n", limit)
                .map(R2dbcNotifyOutboxStore::row).all();
    }

    @Override
    public Flux<OutboxEntry> claimGroupsDue(int limit) {
        return db.sql("UPDATE notify_outbox SET status = 'SENDING', updated_at = now() WHERE id IN ("
                        + "SELECT id FROM notify_outbox WHERE status = 'GROUPED' AND available_at <= now() "
                        + "ORDER BY available_at LIMIT :n FOR UPDATE SKIP LOCKED) RETURNING " + COLUMNS)
                .bind("n", limit).map(R2dbcNotifyOutboxStore::row).all();
    }

    @Override
    public Mono<Void> markSent(UUID id, List<String> channels) {
        return db.sql("UPDATE notify_outbox SET status = 'SENT', sent_at = now(), updated_at = now(), "
                        + "attempts = attempts + 1, sent_channels = :c, last_error = NULL WHERE id = :id")
                .bind("c", String.join(",", channels)).bind("id", id).fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Void> markRetry(UUID id, int attempts, Instant nextAt, String error) {
        return db.sql("UPDATE notify_outbox SET status = 'RETRY', updated_at = now(), attempts = :a, available_at = :at, "
                        + "last_error = :e WHERE id = :id")
                .bind("a", attempts).bind("at", at(nextAt)).bind("e", cut(error)).bind("id", id).fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Void> markDead(UUID id, int attempts, String error) {
        return db.sql("UPDATE notify_outbox SET status = 'DEAD', updated_at = now(), attempts = :a, last_error = :e WHERE id = :id")
                .bind("a", attempts).bind("e", cut(error)).bind("id", id).fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Void> markHeld(UUID id, Instant until, String reason) {
        return db.sql("UPDATE notify_outbox SET status = 'HELD', updated_at = now(), available_at = :at, hold_reason = :r WHERE id = :id")
                .bind("at", at(until)).bind("r", reason).bind("id", id).fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Void> markMerged(List<UUID> ids) {
        if (ids.isEmpty()) {
            return Mono.empty();
        }
        return db.sql("UPDATE notify_outbox SET status = 'MERGED', updated_at = now() WHERE id = ANY(:ids)")
                .bind("ids", ids.toArray(new UUID[0])).fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Void> markTracked(UUID id) {
        return db.sql("UPDATE notify_outbox SET tracked = TRUE, updated_at = now() WHERE id = :id").bind("id", id)
                .fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Long> countSentSince(UUID userId, Instant since) {
        return db.sql("SELECT count(*) AS n FROM notify_outbox WHERE user_id = :u AND " + NOT_CRITICAL
                        + " AND status IN ('SENT', 'SENDING', 'RETRY') AND created_at >= :since")
                .bind("u", userId).bind("since", at(since)).map(r -> number(r, "n")).one().defaultIfEmpty(0L);
    }

    @Override
    public Mono<Long> countSameSince(UUID userId, String templateKey, Instant since) {
        return db.sql("SELECT count(*) AS n FROM notify_outbox WHERE user_id = :u AND template_key = :t AND " + NOT_CRITICAL
                        + " AND status IN ('SENT', 'SENDING', 'RETRY', 'GROUPED') AND created_at >= :since")
                .bind("u", userId).bind("t", templateKey).bind("since", at(since)).map(r -> number(r, "n")).one()
                .defaultIfEmpty(0L);
    }

    @Override
    public Mono<Boolean> seenSince(String dedupeKey, Instant since) {
        return db.sql("SELECT count(*) AS n FROM notify_outbox WHERE dedupe_key = :k AND created_at >= :since "
                        + "AND status NOT IN ('DEAD', 'CANCELLED', 'SUPPRESSED')")
                .bind("k", dedupeKey).bind("since", at(since)).map(r -> number(r, "n") > 0).one().defaultIfEmpty(false);
    }

    @Override
    public Mono<Boolean> cancelScheduled(String scheduleKey) {
        return db.sql("UPDATE notify_outbox SET status = 'CANCELLED', updated_at = now() WHERE schedule_key = :k AND status = 'SCHEDULED'")
                .bind("k", scheduleKey).fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Mono<OutboxEntry> findById(UUID id) {
        return db.sql("SELECT " + COLUMNS + " FROM notify_outbox WHERE id = :id").bind("id", id)
                .map(R2dbcNotifyOutboxStore::row).one();
    }

    @Override
    public Flux<OutboxEntry> list(OutboxEntry.Status status, int limit, int offset) {
        String where = status == null ? "" : "WHERE status = :s ";
        DatabaseClient.GenericExecuteSpec spec = db.sql("SELECT " + COLUMNS + " FROM notify_outbox " + where
                + "ORDER BY created_at DESC LIMIT :n OFFSET :o").bind("n", limit).bind("o", offset);
        if (status != null) {
            spec = spec.bind("s", status.name());
        }
        return spec.map(R2dbcNotifyOutboxStore::row).all();
    }

    @Override
    public Mono<Boolean> replay(UUID id) {
        return db.sql("UPDATE notify_outbox SET status = 'PENDING', attempts = 0, available_at = now(), updated_at = now(), "
                        + "last_error = NULL WHERE id = :id AND status IN ('DEAD', 'CANCELLED') AND payload IS NOT NULL")
                .bind("id", id).fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Mono<Boolean> cancel(UUID id) {
        return db.sql("UPDATE notify_outbox SET status = 'CANCELLED', updated_at = now() WHERE id = :id "
                        + "AND status IN ('PENDING', 'RETRY', 'HELD', 'GROUPED', 'SCHEDULED')")
                .bind("id", id).fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Flux<OutboxEntry> sentToTrack(Instant olderThan, Instant newerThan, int limit) {
        return db.sql("SELECT " + COLUMNS + " FROM notify_outbox WHERE status = 'SENT' AND tracked = FALSE "
                        + "AND notify_kind IN ('CRITICAL', 'SECRET') AND user_id IS NOT NULL AND sent_at <= :older "
                        + "AND sent_at >= :newer ORDER BY sent_at LIMIT :n")
                .bind("older", at(olderThan)).bind("newer", at(newerThan)).bind("n", limit)
                .map(R2dbcNotifyOutboxStore::row).all();
    }

    @Override
    public Mono<Map<String, Long>> countByStatusSince(Instant since) {
        return db.sql("SELECT status AS k, count(*) AS n FROM notify_outbox WHERE created_at >= :since GROUP BY status")
                .bind("since", at(since)).map(r -> Map.entry(r.get("k", String.class), number(r, "n"))).all()
                .collectMap(Map.Entry::getKey, Map.Entry::getValue, LinkedHashMap::new);
    }

    @Override
    public Mono<Map<String, Long>> countByTemplateSince(Instant since, int limit) {
        return db.sql("SELECT template_key AS k, count(*) AS n FROM notify_outbox WHERE created_at >= :since "
                        + "GROUP BY template_key ORDER BY n DESC LIMIT :n")
                .bind("since", at(since)).bind("n", limit).map(r -> Map.entry(r.get("k", String.class), number(r, "n"))).all()
                .collectMap(Map.Entry::getKey, Map.Entry::getValue, LinkedHashMap::new);
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    private static OutboxEntry row(Readable r) {
        return new OutboxEntry(r.get("id", UUID.class), OutboxEntry.Audience.valueOf(r.get("audience", String.class)),
                r.get("user_id", UUID.class), r.get("template_key", String.class), r.get("notify_kind", String.class),
                r.get("payload", String.class), OutboxEntry.Status.valueOf(r.get("status", String.class)),
                r.get("attempts", Integer.class), instant(r, "available_at"), instant(r, "created_at"),
                instant(r, "updated_at"), instant(r, "sent_at"), r.get("sent_channels", String.class),
                r.get("last_error", String.class), r.get("hold_reason", String.class), r.get("dedupe_key", String.class),
                r.get("group_key", String.class), r.get("schedule_key", String.class),
                Boolean.TRUE.equals(r.get("tracked", Boolean.class)));
    }

    private static Instant instant(Readable r, String column) {
        OffsetDateTime v = r.get(column, OffsetDateTime.class);
        return v == null ? null : v.toInstant();
    }

    private static long number(Readable r, String column) {
        Number n = r.get(column, Number.class);
        return n == null ? 0L : n.longValue();
    }

    private static OffsetDateTime at(Instant i) {
        return i.atOffset(ZoneOffset.UTC);
    }

    private static String cut(String error) {
        if (error == null) {
            return null;
        }
        return error.length() > OutboxEntry.MAX_ERROR ? error.substring(0, OutboxEntry.MAX_ERROR) : error;
    }

    private static <T> DatabaseClient.GenericExecuteSpec nullable(DatabaseClient.GenericExecuteSpec spec, String name,
                                                                  Object value, Class<T> type) {
        return value == null ? spec.bindNull(name, type) : spec.bind(name, value);
    }
}
