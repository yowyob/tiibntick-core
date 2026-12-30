package com.yowyob.tiibntick.core.geo.application.service;

import com.yowyob.tiibntick.core.geo.domain.exception.RelayClosedException;
import com.yowyob.tiibntick.core.geo.domain.model.RelayCalendar;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Opening hours, closures and holidays of the relays (D-374), and the log of the overrides by counter staff.
 * The relay is identified by one UUID, whichever product holds it (relay hub of the Core, point relais of Go, relay hub
 * of an Agency): no foreign key, the identifier is the one the product uses at its counter.
 */
@Service
public class RelayScheduleService {

    private static final Logger log = LoggerFactory.getLogger(RelayScheduleService.class);

    /** Kinds of override logged. */
    public static final String OVERRIDE_CLOSED = "CLOSED";
    public static final String OVERRIDE_FULL = "FULL";

    public static final int MIN_REASON_LENGTH = 3;

    private final DatabaseClient db;
    private final Clock clock;

    @Autowired
    public RelayScheduleService(DatabaseClient db) {
        this(db, Clock.systemUTC());
    }

    RelayScheduleService(DatabaseClient db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    public static boolean validReason(String reason) {
        return reason != null && reason.trim().length() >= MIN_REASON_LENGTH && reason.trim().length() <= 500;
    }

    // ── reading ────────────────────────────────────────────────────────────────────────────────────────────

    /** The weekly hours declared for the relay, empty when it never declared any (always open). */
    public Mono<RelayCalendar.Schedule> schedule(UUID relayId) {
        return db.sql("SELECT timezone FROM tnt_relay_schedule WHERE relay_id = :id").bind("id", relayId)
                .map(row -> row.get("timezone", String.class)).one()
                .flatMap(zone -> db.sql("SELECT day_of_week, opens_at, closes_at FROM tnt_relay_opening_hours "
                                + "WHERE relay_id = :id ORDER BY day_of_week, opens_at").bind("id", relayId)
                        .map(row -> new RelayCalendar.Interval(row.get("day_of_week", Integer.class),
                                row.get("opens_at", Integer.class), row.get("closes_at", Integer.class)))
                        .all().collectList()
                        .map(intervals -> new RelayCalendar.Schedule(relayId, zone, intervals)));
    }

    /** Closures of the relay and platform-wide holidays that are not over. */
    public Flux<RelayCalendar.Closure> closures(UUID relayId) {
        LocalDate since = LocalDate.ofInstant(clock.instant(), ZoneId.of("UTC")).minusDays(1);
        return db.sql("SELECT id, relay_id, starts_on, ends_on, label, reason FROM tnt_relay_closures "
                        + "WHERE (relay_id = :id OR relay_id IS NULL) AND ends_on >= :since ORDER BY starts_on")
                .bind("id", relayId).bind("since", since).map(RelayScheduleService::closure).all();
    }

    /** Every closure and holiday not over, for the administration (relay-specific ones included). */
    public Flux<RelayCalendar.Closure> allClosures(UUID relayIdOrNull) {
        LocalDate since = LocalDate.ofInstant(clock.instant(), ZoneId.of("UTC")).minusDays(1);
        DatabaseClient.GenericExecuteSpec spec = relayIdOrNull == null
                ? db.sql("SELECT id, relay_id, starts_on, ends_on, label, reason FROM tnt_relay_closures "
                        + "WHERE ends_on >= :since ORDER BY starts_on")
                : db.sql("SELECT id, relay_id, starts_on, ends_on, label, reason FROM tnt_relay_closures "
                        + "WHERE ends_on >= :since AND relay_id = :id ORDER BY starts_on").bind("id", relayIdOrNull);
        return spec.bind("since", since).map(RelayScheduleService::closure).all();
    }

    /** A decision of the counter staff that went against a rule (closed or full relay), as logged. */
    public record Override(UUID id, UUID relayId, String kind, String operation, UUID actorId, String reason,
                           java.time.Instant createdAt) { }

    /** The latest overrides, newest first; {@code relayIdOrNull} keeps one relay, {@code limit} is capped at 200. */
    public Flux<Override> overrides(UUID relayIdOrNull, int limit) {
        int capped = Math.max(1, Math.min(limit, 200));
        String columns = "SELECT id, relay_id, kind, operation, actor_id, reason, created_at FROM tnt_relay_overrides ";
        DatabaseClient.GenericExecuteSpec spec = relayIdOrNull == null
                ? db.sql(columns + "ORDER BY created_at DESC LIMIT " + capped)
                : db.sql(columns + "WHERE relay_id = :id ORDER BY created_at DESC LIMIT " + capped)
                        .bind("id", relayIdOrNull);
        return spec.map(r -> new Override(r.get("id", UUID.class), r.get("relay_id", UUID.class),
                r.get("kind", String.class), r.get("operation", String.class), r.get("actor_id", UUID.class),
                r.get("reason", String.class), r.get("created_at", java.time.OffsetDateTime.class).toInstant())).all();
    }

    private static RelayCalendar.Closure closure(io.r2dbc.spi.Readable row) {
        return new RelayCalendar.Closure(row.get("id", UUID.class), row.get("relay_id", UUID.class),
                row.get("starts_on", LocalDate.class), row.get("ends_on", LocalDate.class),
                row.get("label", String.class), row.get("reason", String.class));
    }

    /** Whether the relay is open at the instant, and when it opens next otherwise. */
    public Mono<RelayCalendar.Check> check(UUID relayId, Instant at) {
        return Mono.zip(schedule(relayId).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()),
                        closures(relayId).collectList())
                .map(t -> RelayCalendar.check(t.getT1().orElse(null), t.getT2(), at));
    }

    // ── enforcing ──────────────────────────────────────────────────────────────────────────────────────────

    /**
     * Refuses with {@link RelayClosedException} (409 {@code RELAY_CLOSED}, with the next opening) when the relay is
     * closed now. Counter staff can pass with an {@code overrideReason}; the override is logged with its author. A
     * calendar that cannot be read never blocks the counter (logged).
     *
     * @param operation {@code DEPOSIT} or {@code WITHDRAWAL}
     */
    public Mono<Void> requireOpen(UUID relayId, String operation, String overrideReason, UUID actorId) {
        if (relayId == null) {
            return Mono.empty();
        }
        return check(relayId, clock.instant())
                .onErrorResume(e -> {
                    log.error("Opening hours of relay {} could not be read ({}): the counter stays open", relayId,
                            e.toString());
                    return Mono.just(RelayCalendar.Check.opened());
                })
                .flatMap(c -> {
                    if (c.open()) {
                        return Mono.<Void>empty();
                    }
                    if (validReason(overrideReason)) {
                        return logOverride(relayId, OVERRIDE_CLOSED, operation, actorId, overrideReason.trim());
                    }
                    return Mono.<Void>error(new RelayClosedException(relayId, c.nextOpening(), c.closedBecause()));
                });
    }

    /** Logs a decision of the counter staff that goes against a rule (closed relay, full relay). */
    public Mono<Void> logOverride(UUID relayId, String kind, String operation, UUID actorId, String reason) {
        log.warn("RELAY OVERRIDE kind={} operation={} relay={} actor={} reason={}", kind, operation, relayId, actorId,
                reason);
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO tnt_relay_overrides "
                        + "(id, relay_id, kind, operation, actor_id, reason, created_at) "
                        + "VALUES (:id, :relay, :kind, :op, :actor, :reason, :at)")
                .bind("id", UUID.randomUUID()).bind("relay", relayId).bind("kind", kind).bind("op", operation)
                .bind("reason", reason).bind("at", clock.instant().atZone(java.time.ZoneOffset.UTC).toOffsetDateTime());
        spec = actorId != null ? spec.bind("actor", actorId) : spec.bindNull("actor", UUID.class);
        return spec.then().onErrorResume(e -> {
            log.error("Override of relay {} NOT logged in the database ({}); see the warning above", relayId,
                    e.toString());
            return Mono.empty();
        });
    }

    // ── managing ───────────────────────────────────────────────────────────────────────────────────────────

    /** Replaces the weekly hours; an empty list removes them (the relay is then always open). */
    @Transactional
    public Mono<RelayCalendar.Schedule> saveSchedule(UUID relayId, String timezone, List<RelayCalendar.Interval> hours,
                                                     UUID actorId) {
        Mono<Void> clear = db.sql("DELETE FROM tnt_relay_opening_hours WHERE relay_id = :id").bind("id", relayId)
                .then();
        if (hours == null || hours.isEmpty()) {
            // no hours at all: the relay is always open again (nothing to validate, the timezone is not needed)
            return clear.then(db.sql("DELETE FROM tnt_relay_schedule WHERE relay_id = :id").bind("id", relayId).then())
                    .thenReturn(new RelayCalendar.Schedule(relayId, "UTC", List.of()));
        }
        final RelayCalendar.Schedule schedule;
        try {
            schedule = new RelayCalendar.Schedule(relayId, timezone, hours);
        } catch (RuntimeException e) {
            return Mono.error(new IllegalArgumentException("Invalid schedule: " + e.getMessage(), e));
        }
        DatabaseClient.GenericExecuteSpec headerSpec = db.sql("INSERT INTO tnt_relay_schedule (relay_id, timezone, updated_at, updated_by) "
                        + "VALUES (:id, :tz, now(), :by) ON CONFLICT (relay_id) DO UPDATE SET timezone = :tz, "
                        + "updated_at = now(), updated_by = :by")
                .bind("id", relayId).bind("tz", timezone);
        Mono<Void> header = (actorId != null ? headerSpec.bind("by", actorId) : headerSpec.bindNull("by", UUID.class))
                .then();
        Mono<Void> rows = Flux.fromIterable(schedule.intervals()).concatMap(i -> db.sql(
                        "INSERT INTO tnt_relay_opening_hours (id, relay_id, day_of_week, opens_at, closes_at) "
                                + "VALUES (:id, :relay, :dow, :o, :c)")
                .bind("id", UUID.randomUUID()).bind("relay", relayId).bind("dow", i.dayOfWeek())
                .bind("o", i.opensAt()).bind("c", i.closesAt()).then()).then();
        return clear.then(header).then(rows).thenReturn(schedule);
    }

    /** Adds a closure of whole days; {@code relayId == null} is a holiday of the whole platform. */
    public Mono<RelayCalendar.Closure> addClosure(UUID relayIdOrNull, LocalDate startsOn, LocalDate endsOn,
                                                  String label, String reason, UUID actorId) {
        if (startsOn == null || endsOn == null || endsOn.isBefore(startsOn)) {
            return Mono.error(new IllegalArgumentException("A closure needs startsOn <= endsOn"));
        }
        if (endsOn.isAfter(startsOn.plusYears(1))) {
            return Mono.error(new IllegalArgumentException("A closure lasts at most one year"));
        }
        UUID id = UUID.randomUUID();
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO tnt_relay_closures "
                        + "(id, relay_id, starts_on, ends_on, label, reason, created_by, created_at) "
                        + "VALUES (:id, :relay, :s, :e, :label, :reason, :by, now())")
                .bind("id", id).bind("s", startsOn).bind("e", endsOn);
        spec = relayIdOrNull != null ? spec.bind("relay", relayIdOrNull) : spec.bindNull("relay", UUID.class);
        spec = label != null && !label.isBlank() ? spec.bind("label", label.trim()) : spec.bindNull("label", String.class);
        spec = reason != null && !reason.isBlank() ? spec.bind("reason", reason.trim()) : spec.bindNull("reason", String.class);
        spec = actorId != null ? spec.bind("by", actorId) : spec.bindNull("by", UUID.class);
        return spec.then().thenReturn(new RelayCalendar.Closure(id, relayIdOrNull, startsOn, endsOn, label, reason));
    }

    /** @return true when a closure was removed */
    public Mono<Boolean> deleteClosure(UUID closureId) {
        return db.sql("DELETE FROM tnt_relay_closures WHERE id = :id").bind("id", closureId).fetch().rowsUpdated()
                .map(n -> n > 0);
    }
}
