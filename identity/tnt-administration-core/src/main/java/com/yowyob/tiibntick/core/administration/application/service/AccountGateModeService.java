package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.adapter.in.web.AccountGateWebFilter;
import com.yowyob.tiibntick.core.auth.application.port.out.IAccountGateMode;
import com.yowyob.tiibntick.core.auth.config.TntUserGateProperties;
import com.yowyob.tiibntick.core.auth.config.TntUserGateProperties.Mode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * The mode of the person gate (OFF, OBSERVE, ENFORCE) changeable by a platform administrator without a redeployment
 * (D-313 Q2). The mode is stored in {@code administration.tnt_account_gate_setting} (one row); without a row the
 * deployment property {@code tnt.user.gate.mode} applies. The gate filter asks {@link #current()} on every request:
 * the answer comes from memory and is refreshed from the database in the background at most every {@link #TTL}, so
 * another instance follows a change within that delay and an unreadable database keeps the last known mode.
 */
@Service
public class AccountGateModeService implements IAccountGateMode {

    public static final String ACTION = "PLATFORM_ACCOUNT_GATE_MODE_CHANGED";
    public static final String OBJECT_TYPE = "PLATFORM_OPTIONS";
    public static final String OBJECT_ID = "account-gate";
    static final Duration TTL = Duration.ofSeconds(15);

    private static final Logger log = LoggerFactory.getLogger(AccountGateModeService.class);

    public static class InvalidGateChangeException extends RuntimeException {
        public InvalidGateChangeException(String message) { super(message); }
    }

    /** What the administrator sees: the mode in force, where it comes from and the refusals counted by this instance. */
    public record GateView(Mode mode, Mode deploymentDefault, boolean chosenByAdministrator, Instant updatedAt,
                           UUID updatedBy, Long wouldBlock, Long blocked, Long registryFailures) { }

    private record Stored(Mode mode, Instant updatedAt, UUID updatedBy) { }

    private final DatabaseClient db;
    private final IAdminActionRecorder journal;
    private final TntUserGateProperties properties;
    private final ObjectProvider<AccountGateWebFilter> filter;
    private final Clock clock;
    private final AtomicBoolean refreshing = new AtomicBoolean();
    private volatile Mode mode;
    private volatile Instant refreshAfter = Instant.EPOCH;

    @Autowired
    public AccountGateModeService(DatabaseClient db, IAdminActionRecorder journal, TntUserGateProperties properties,
                                  ObjectProvider<AccountGateWebFilter> filter) {
        this(db, journal, properties, filter, Clock.systemUTC());
    }

    public AccountGateModeService(DatabaseClient db, IAdminActionRecorder journal, TntUserGateProperties properties,
                                  ObjectProvider<AccountGateWebFilter> filter, Clock clock) {
        this.db = db;
        this.journal = journal;
        this.properties = properties;
        this.filter = filter;
        this.clock = clock;
        this.mode = properties.getMode();
    }

    /** In memory; starts a background refresh when the cached value is older than the cache period. */
    @Override
    public Mode current() {
        if (clock.instant().isAfter(refreshAfter) && refreshing.compareAndSet(false, true)) {
            refresh().doFinally(s -> refreshing.set(false)).subscribe(
                    ok -> { }, e -> log.warn("Account gate mode unreadable, last known mode {} kept: {}", mode, e.toString()));
        }
        return mode;
    }

    /** Reads the stored mode now (used by the background refresh and by the tests). */
    Mono<Void> refresh() {
        return read().map(s -> s.mode()).defaultIfEmpty(properties.getMode())
                .doOnNext(m -> { mode = m; refreshAfter = clock.instant().plus(TTL); })
                .doOnError(e -> refreshAfter = clock.instant().plus(TTL))
                .then();
    }

    private Mono<Stored> read() {
        return db.sql("SELECT mode, updated_at, updated_by FROM administration.tnt_account_gate_setting WHERE id = 1")
                .map((r, m) -> new Stored(Mode.valueOf(r.get("mode", String.class)),
                        r.get("updated_at", OffsetDateTime.class).toInstant(), r.get("updated_by", UUID.class)))
                .one();
    }

    /** The mode stored in the database right now (not the cache), with the counters of this instance. */
    public Mono<GateView> view() {
        return read().map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()).map(stored -> {
            AccountGateWebFilter f = filter.getIfAvailable();
            Mode effective = stored.map(Stored::mode).orElse(properties.getMode());
            return new GateView(effective, properties.getMode(), stored.isPresent(),
                    stored.map(Stored::updatedAt).orElse(null), stored.map(Stored::updatedBy).orElse(null),
                    f == null ? null : f.wouldBlockCount(), f == null ? null : f.blockedCount(),
                    f == null ? null : f.registryFailureCount());
        });
    }

    /** Sets the mode. The reason (3 to 500 characters) is mandatory; a real change is journaled, a same-mode call is not. */
    public Mono<GateView> change(Mode newMode, String reason, UUID adminUserId) {
        String why = reason == null ? "" : reason.strip();
        if (newMode == null) {
            return Mono.error(new InvalidGateChangeException("The mode is mandatory (OFF, OBSERVE or ENFORCE)"));
        }
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new InvalidGateChangeException("A reason of 3 to 500 characters is mandatory"));
        }
        return read().map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()).flatMap(before -> {
            Mode previous = before.map(Stored::mode).orElse(properties.getMode());
            if (before.isPresent() && previous == newMode) {
                return view();
            }
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("before", previous.name());
            details.put("after", newMode.name());
            details.put("beforeChosenByAdministrator", before.isPresent());
            return db.sql("""
                    INSERT INTO administration.tnt_account_gate_setting (id, mode, updated_at, updated_by)
                    VALUES (1, :m, now(), :u)
                    ON CONFLICT (id) DO UPDATE SET mode = :m, updated_at = now(), updated_by = :u""")
                    .bind("m", newMode.name()).bind("u", adminUserId)
                    .fetch().rowsUpdated()
                    .then(Mono.fromRunnable(() -> {
                        mode = newMode;
                        refreshAfter = clock.instant().plus(TTL);
                    }))
                    .then(journal.record(new IAdminActionRecorder.AdminAction(adminUserId, ACTION, OBJECT_TYPE,
                            OBJECT_ID, null, why, details)))
                    .then(view());
        });
    }
}
