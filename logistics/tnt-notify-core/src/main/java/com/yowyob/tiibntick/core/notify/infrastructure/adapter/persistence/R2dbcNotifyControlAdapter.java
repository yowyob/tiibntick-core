package com.yowyob.tiibntick.core.notify.infrastructure.adapter.persistence;

import com.yowyob.tiibntick.core.notify.application.port.out.INotifyControlPort;
import com.yowyob.tiibntick.core.notify.application.service.engine.NotifyRule;
import com.yowyob.tiibntick.core.notify.application.service.engine.NotifySettings;
import io.r2dbc.spi.Readable;
import java.time.Duration;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

/** Settings and rules catalogue in PostgreSQL, read through a short cache (changes apply within seconds). */
public class R2dbcNotifyControlAdapter implements INotifyControlPort {

    private static final Logger log = LoggerFactory.getLogger(R2dbcNotifyControlAdapter.class);
    private static final Duration TTL = Duration.ofSeconds(20);

    private record Cached<T>(T value, long loadedAt) {
        boolean fresh() {
            return System.nanoTime() - loadedAt < TTL.toNanos();
        }
    }

    private final DatabaseClient db;
    private final AtomicReference<Cached<NotifySettings>> settings = new AtomicReference<>();
    private final AtomicReference<Cached<List<NotifyRule>>> rules = new AtomicReference<>();

    public R2dbcNotifyControlAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<NotifySettings> settings() {
        Cached<NotifySettings> c = settings.get();
        if (c != null && c.fresh()) {
            return Mono.just(c.value());
        }
        return db.sql("SELECT enabled, channels_off, quiet_enabled, quiet_start_hour, quiet_end_hour, zone, hourly_cap, "
                        + "burst_threshold, burst_window_seconds, dedupe_seconds, max_attempts, backoff_seconds, "
                        + "failure_alert_percent, failure_alert_min_volume FROM notify_settings WHERE id = 1")
                .map(R2dbcNotifyControlAdapter::settingsRow).one()
                .doOnNext(s -> settings.set(new Cached<>(s, System.nanoTime())))
                .onErrorResume(e -> {
                    log.warn("Notification settings unreadable, defaults used: {}", e.toString());
                    return Mono.empty();
                })
                .defaultIfEmpty(NotifySettings.defaults());
    }

    @Override
    public Mono<NotifySettings> updateSettings(NotifySettings s, UUID by) {
        return db.sql("UPDATE notify_settings SET enabled = :en, channels_off = :off, quiet_enabled = :qe, quiet_start_hour = :qs, "
                        + "quiet_end_hour = :qd, zone = :z, hourly_cap = :cap, burst_threshold = :bt, burst_window_seconds = :bw, "
                        + "dedupe_seconds = :dd, max_attempts = :ma, backoff_seconds = :bo, failure_alert_percent = :fp, "
                        + "failure_alert_min_volume = :fv, updated_at = now(), updated_by = :by WHERE id = 1")
                .bind("en", s.enabled()).bind("off", String.join(",", new TreeSet<>(s.channelsOff())))
                .bind("qe", s.quietEnabled()).bind("qs", (short) s.quietStartHour()).bind("qd", (short) s.quietEndHour())
                .bind("z", s.zone()).bind("cap", s.hourlyCap()).bind("bt", s.burstThreshold())
                .bind("bw", s.burstWindowSeconds()).bind("dd", s.dedupeSeconds()).bind("ma", s.maxAttempts())
                .bind("bo", s.backoffSeconds()).bind("fp", s.failureAlertPercent()).bind("fv", s.failureAlertMinVolume())
                .bind("by", by).fetch().rowsUpdated()
                .doOnNext(n -> settings.set(null))
                .then(Mono.defer(this::settings));
    }

    @Override
    public Mono<NotifyRule> ruleFor(String templateKey) {
        return rules().flatMap(all -> all.stream().filter(r -> r.matches(templateKey))
                .max(Comparator.comparingInt(NotifyRule::specificity)).map(Mono::just).orElse(Mono.empty()));
    }

    @Override
    public Mono<List<NotifyRule>> rules() {
        Cached<List<NotifyRule>> c = rules.get();
        if (c != null && c.fresh()) {
            return Mono.just(c.value());
        }
        return db.sql("SELECT event_key, enabled, kind, channels_csv, bypass_quiet, dedupe_seconds, description "
                        + "FROM notify_rules ORDER BY event_key")
                .map(R2dbcNotifyControlAdapter::ruleRow).all().collectList()
                .doOnNext(l -> rules.set(new Cached<>(l, System.nanoTime())))
                .onErrorResume(e -> {
                    log.warn("Notification rules unreadable, none applied: {}", e.toString());
                    return Mono.just(List.of());
                });
    }

    @Override
    public Mono<NotifyRule> upsertRule(NotifyRule r, UUID by) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO notify_rules (event_key, enabled, kind, channels_csv, bypass_quiet, "
                        + "dedupe_seconds, description, updated_by) VALUES (:k, :en, :kind, :ch, :bq, :dd, :d, :by) "
                        + "ON CONFLICT (event_key) DO UPDATE SET enabled = :en, kind = :kind, channels_csv = :ch, bypass_quiet = :bq, "
                        + "dedupe_seconds = :dd, description = :d, updated_by = :by, updated_at = now()")
                .bind("k", r.eventKey()).bind("en", r.enabled()).bind("bq", r.bypassQuiet());
        spec = r.kind() == null ? spec.bindNull("kind", String.class) : spec.bind("kind", r.kind());
        spec = r.channels() == null || r.channels().isEmpty() ? spec.bindNull("ch", String.class)
                : spec.bind("ch", String.join(",", r.channels()));
        spec = r.dedupeSeconds() == null ? spec.bindNull("dd", Integer.class) : spec.bind("dd", r.dedupeSeconds());
        spec = r.description() == null ? spec.bindNull("d", String.class) : spec.bind("d", r.description());
        spec = by == null ? spec.bindNull("by", UUID.class) : spec.bind("by", by);
        return spec.fetch().rowsUpdated().doOnNext(n -> rules.set(null)).thenReturn(r);
    }

    @Override
    public Mono<Boolean> deleteRule(String eventKey) {
        return db.sql("DELETE FROM notify_rules WHERE event_key = :k").bind("k", eventKey).fetch().rowsUpdated()
                .doOnNext(n -> rules.set(null)).map(n -> n > 0);
    }

    private static NotifySettings settingsRow(Readable r) {
        String off = r.get("channels_off", String.class);
        Set<String> channelsOff = off == null || off.isBlank() ? Set.of()
                : new TreeSet<>(Arrays.stream(off.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        return new NotifySettings(Boolean.TRUE.equals(r.get("enabled", Boolean.class)), channelsOff,
                Boolean.TRUE.equals(r.get("quiet_enabled", Boolean.class)), r.get("quiet_start_hour", Short.class),
                r.get("quiet_end_hour", Short.class), r.get("zone", String.class), r.get("hourly_cap", Integer.class),
                r.get("burst_threshold", Integer.class), r.get("burst_window_seconds", Integer.class),
                r.get("dedupe_seconds", Integer.class), r.get("max_attempts", Integer.class),
                r.get("backoff_seconds", Integer.class), r.get("failure_alert_percent", Integer.class),
                r.get("failure_alert_min_volume", Integer.class));
    }

    private static NotifyRule ruleRow(Readable r) {
        String csv = r.get("channels_csv", String.class);
        List<String> channels = csv == null || csv.isBlank() ? List.of()
                : Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return new NotifyRule(r.get("event_key", String.class), Boolean.TRUE.equals(r.get("enabled", Boolean.class)),
                r.get("kind", String.class), channels, Boolean.TRUE.equals(r.get("bypass_quiet", Boolean.class)),
                r.get("dedupe_seconds", Integer.class), r.get("description", String.class));
    }
}
