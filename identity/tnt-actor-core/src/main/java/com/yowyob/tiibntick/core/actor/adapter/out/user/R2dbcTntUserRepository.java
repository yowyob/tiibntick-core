package com.yowyob.tiibntick.core.actor.adapter.out.user;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.model.SupportMessage;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.actor.domain.model.TntUserHistoryEntry;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import io.r2dbc.spi.Row;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * R2DBC storage of the person registry. All writes are single statements that tolerate concurrency (several instances,
 * several simultaneous first requests): no read-then-write.
 */
@Repository
public class R2dbcTntUserRepository implements ITntUserRepository {

    private static final Logger log = LoggerFactory.getLogger(R2dbcTntUserRepository.class);
    private static final Duration LAST_SEEN_REFRESH = Duration.ofHours(1);
    private static final String SELECT = "SELECT * FROM tnt_actor.tnt_user WHERE user_id = :u";

    private final DatabaseClient db;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public R2dbcTntUserRepository(DatabaseClient db) {
        this(db, Clock.systemUTC());
    }

    R2dbcTntUserRepository(DatabaseClient db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    @Override
    public Mono<TntUser> touch(UUID userId, UUID tenantId, UUID kernelActorId, String platform) {
        return touchReporting(userId, tenantId, kernelActorId, platform).map(Touched::user);
    }

    @Override
    public Mono<Touched> touchReporting(UUID userId, UUID tenantId, UUID kernelActorId, String platform) {
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        Mono<Long> insert = bindPlatform(db.sql("""
                INSERT INTO tnt_actor.tnt_user (user_id, first_seen_at, first_seen_tenant_id, first_seen_platform,
                    last_seen_at, status_since, created_at, updated_at)
                VALUES (:u, :now, :t, :p, :now, :now, :now, :now)
                ON CONFLICT (user_id) DO NOTHING"""), platform)
                .bind("u", userId).bind("t", tenantId).bind("now", now)
                .fetch().rowsUpdated();
        Mono<Long> link = kernelActorId == null ? Mono.just(0L) : db.sql("""
                UPDATE tnt_actor.tnt_user SET kernel_actor_id = :k, updated_at = :now
                WHERE user_id = :u AND kernel_actor_id IS NULL""")
                .bind("k", kernelActorId).bind("u", userId).bind("now", now)
                .fetch().rowsUpdated()
                .onErrorResume(DataIntegrityViolationException.class, e -> {
                    // The same Kernel actor id already belongs to another person: refuse the link, never merge people.
                    log.error("Kernel actor id {} is already linked to another person; user {} left unlinked", kernelActorId, userId);
                    return Mono.just(0L);
                });
        Mono<Long> seen = db.sql("""
                UPDATE tnt_actor.tnt_user SET last_seen_at = :now, updated_at = :now
                WHERE user_id = :u AND last_seen_at < :limit""")
                .bind("now", now).bind("u", userId).bind("limit", now.minus(LAST_SEEN_REFRESH))
                .fetch().rowsUpdated();
        // ON CONFLICT DO NOTHING: exactly one of several simultaneous first requests sees one row inserted
        return insert.flatMap(inserted -> link.then(seen).then(Mono.defer(() -> findById(userId)))
                .doOnNext(u -> {
                    if (kernelActorId != null && u.kernelActorId() != null && !kernelActorId.equals(u.kernelActorId())) {
                        log.warn("Person {} presents Kernel actor id {} but {} is recorded; the recorded one is kept",
                                userId, kernelActorId, u.kernelActorId());
                    }
                })
                .map(u -> new Touched(u, inserted > 0)));
    }

    @Override
    public Mono<TntUser> findById(UUID userId) {
        return db.sql(SELECT).bind("u", userId).map((row, meta) -> map(row)).one();
    }

    @Override
    public Mono<TntUser> findByKernelActorId(UUID kernelActorId) {
        if (kernelActorId == null) {
            return Mono.empty();
        }
        return db.sql("SELECT * FROM tnt_actor.tnt_user WHERE kernel_actor_id = :a ORDER BY first_seen_at LIMIT 1")
                .bind("a", kernelActorId).map((row, meta) -> map(row)).one();
    }

    @Override
    public Mono<TntUser> changeStatus(UUID userId, AccountStatus to, String reason, Instant until, UUID decidedBy,
                                      long expectedVersion) {
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        // One statement: the row is updated only if nobody changed it since it was read, and the history line is
        // written from the very row that was replaced (its previous status).
        var spec = db.sql("""
                WITH before AS (SELECT status FROM tnt_actor.tnt_user WHERE user_id = :u AND version = :v),
                     upd AS (UPDATE tnt_actor.tnt_user
                             SET status = :to, status_reason = :reason, status_since = :now, status_until = :until,
                                 status_decided_by = :by, version = version + 1, updated_at = :now
                             WHERE user_id = :u AND version = :v RETURNING user_id)
                INSERT INTO tnt_actor.tnt_user_history (id, user_id, kind, from_value, to_value, reason, decided_by, at)
                SELECT :hid, upd.user_id, 'STATUS', before.status, :to, :reason, :by, :now FROM upd, before""")
                .bind("u", userId).bind("v", expectedVersion).bind("to", to.name()).bind("now", now)
                .bind("hid", UUID.randomUUID());
        spec = reason == null ? spec.bindNull("reason", String.class) : spec.bind("reason", reason);
        spec = until == null ? spec.bindNull("until", OffsetDateTime.class)
                : spec.bind("until", OffsetDateTime.ofInstant(until, ZoneOffset.UTC));
        spec = decidedBy == null ? spec.bindNull("by", UUID.class) : spec.bind("by", decidedBy);
        return spec.fetch().rowsUpdated()
                .filter(n -> n > 0)
                .flatMap(n -> findById(userId));
    }

    @Override
    public Mono<TntUser> acceptTerms(UUID userId, String version) {
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        // One statement: the row is updated only when the version differs, and the history line is written from the
        // very row that was replaced (its previous version).
        var spec = db.sql("""
                WITH before AS (SELECT terms_version AS v FROM tnt_actor.tnt_user
                                WHERE user_id = :u AND terms_version IS DISTINCT FROM :ver),
                     upd AS (UPDATE tnt_actor.tnt_user
                             SET terms_version = :ver, terms_accepted_at = :now, version = version + 1, updated_at = :now
                             WHERE user_id = :u AND terms_version IS DISTINCT FROM :ver RETURNING user_id)
                INSERT INTO tnt_actor.tnt_user_history (id, user_id, kind, from_value, to_value, reason, decided_by, at)
                SELECT :hid, upd.user_id, 'TERMS', before.v, :ver, NULL, upd.user_id, :now FROM upd, before""")
                .bind("u", userId).bind("ver", version).bind("now", now).bind("hid", UUID.randomUUID());
        return spec.fetch().rowsUpdated().then(Mono.defer(() -> findById(userId)));
    }

    @Override
    public Mono<TntUser> changeIdentity(UUID userId, String to, java.util.Set<String> allowedFrom, UUID reviewer,
                                        String rejection) {
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        var spec = db.sql("""
                WITH before AS (SELECT identity_kyc_status AS s FROM tnt_actor.tnt_user
                                WHERE user_id = :u AND identity_kyc_status IN (:from)),
                     upd AS (UPDATE tnt_actor.tnt_user
                             SET identity_kyc_status = :to,
                                 identity_verified_at = CASE WHEN :to = 'VERIFIED' THEN :now ELSE NULL END,
                                 identity_reviewed_by = :by, identity_rejection = :rej,
                                 version = version + 1, updated_at = :now
                             WHERE user_id = :u AND identity_kyc_status IN (:from) RETURNING user_id)
                INSERT INTO tnt_actor.tnt_user_history (id, user_id, kind, from_value, to_value, reason, decided_by, at)
                SELECT :hid, upd.user_id, 'IDENTITY_KYC', before.s, :to, :rej, :by, :now FROM upd, before""")
                .bind("u", userId).bind("from", allowedFrom).bind("to", to).bind("now", now)
                .bind("hid", UUID.randomUUID());
        spec = reviewer == null ? spec.bindNull("by", UUID.class) : spec.bind("by", reviewer);
        spec = rejection == null ? spec.bindNull("rej", String.class) : spec.bind("rej", rejection);
        return spec.fetch().rowsUpdated().filter(n -> n > 0).flatMap(n -> findById(userId));
    }

    @Override
    public Mono<Long> countDeliverersWithoutVerifiedIdentity(UUID tenantId) {
        return countUnverified(tenantId, "SELECT actor_id FROM tnt_actor.deliverer_profiles WHERE tenant_id = :t "
                + "UNION SELECT actor_id FROM tnt_actor.freelancer_profiles WHERE tenant_id = :t");
    }

    @Override
    public Mono<Long> countRelayOperatorsWithoutVerifiedIdentity(UUID tenantId) {
        return countUnverified(tenantId, "SELECT actor_id FROM tnt_actor.relay_operator_profiles WHERE tenant_id = :t");
    }

    private Mono<Long> countUnverified(UUID tenantId, String persons) {
        return db.sql("SELECT COUNT(*) AS n FROM (" + persons + ") p LEFT JOIN tnt_actor.tnt_user u ON u.user_id = p.actor_id "
                        + "WHERE u.user_id IS NULL OR u.identity_kyc_status <> 'VERIFIED'")
                .bind("t", tenantId).map((r, m) -> r.get("n", Long.class)).one();
    }

    @Override
    public Flux<TntUser> findElapsedSuspensions(Instant now, int limit) {
        return db.sql("""
                SELECT * FROM tnt_actor.tnt_user
                WHERE status = 'SUSPENDED' AND status_until IS NOT NULL AND status_until <= :now
                ORDER BY status_until LIMIT :l""")
                .bind("now", OffsetDateTime.ofInstant(now, ZoneOffset.UTC)).bind("l", limit)
                .map((row, meta) -> map(row)).all();
    }

    @Override
    public Flux<TntUser> search(Search q) {
        StringBuilder sql = new StringBuilder("SELECT * FROM tnt_actor.tnt_user WHERE 1 = 1");
        if (q.status() != null) sql.append(" AND status = :status");
        if (q.identityKycStatus() != null) sql.append(" AND identity_kyc_status = :kyc");
        if (q.userId() != null) sql.append(" AND user_id = :uid");
        sql.append(" ORDER BY first_seen_at DESC, user_id LIMIT :l OFFSET :o");
        var spec = db.sql(sql.toString()).bind("l", q.limit()).bind("o", q.offset());
        if (q.status() != null) spec = spec.bind("status", q.status().name());
        if (q.identityKycStatus() != null) spec = spec.bind("kyc", q.identityKycStatus());
        if (q.userId() != null) spec = spec.bind("uid", q.userId());
        return spec.map((row, meta) -> map(row)).all();
    }

    @Override
    public Flux<TntUserHistoryEntry> history(UUID userId, int limit) {
        return db.sql("SELECT * FROM tnt_actor.tnt_user_history WHERE user_id = :u ORDER BY at DESC, id LIMIT :l")
                .bind("u", userId).bind("l", limit)
                .map((r, m) -> new TntUserHistoryEntry(r.get("id", UUID.class), r.get("user_id", UUID.class),
                        r.get("kind", String.class), r.get("from_value", String.class), r.get("to_value", String.class),
                        r.get("reason", String.class), r.get("decided_by", UUID.class),
                        r.get("correlation_id", UUID.class), instant(r, "at")))
                .all();
    }

    @Override
    public Mono<SupportMessage> addSupportMessage(UUID userId, String body) {
        UUID id = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        return db.sql("""
                INSERT INTO tnt_actor.tnt_user_support_message (id, user_id, body, created_at)
                VALUES (:id, :u, :b, :now)""")
                .bind("id", id).bind("u", userId).bind("b", body).bind("now", now)
                .fetch().rowsUpdated()
                .thenReturn(new SupportMessage(id, userId, body, now.toInstant(), null, null));
    }

    @Override
    public Mono<Long> countRecentSupportMessages(UUID userId, Duration window) {
        return db.sql("SELECT COUNT(*) AS n FROM tnt_actor.tnt_user_support_message WHERE user_id = :u AND created_at > :since")
                .bind("u", userId)
                .bind("since", OffsetDateTime.ofInstant(clock.instant().minus(window), ZoneOffset.UTC))
                .map((r, m) -> r.get("n", Long.class)).one();
    }

    @Override
    public Flux<SupportMessage> supportMessages(boolean onlyOpen, int limit, int offset) {
        return db.sql("SELECT * FROM tnt_actor.tnt_user_support_message"
                        + (onlyOpen ? " WHERE handled_at IS NULL" : "") + " ORDER BY created_at LIMIT :l OFFSET :o")
                .bind("l", limit).bind("o", offset)
                .map((r, m) -> supportMessage(r)).all();
    }

    @Override
    public Mono<SupportMessage> markSupportMessageHandled(UUID messageId, UUID handledBy) {
        var spec = db.sql("""
                UPDATE tnt_actor.tnt_user_support_message SET handled_at = :now, handled_by = :by
                WHERE id = :id AND handled_at IS NULL""")
                .bind("now", OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC)).bind("id", messageId);
        spec = handledBy == null ? spec.bindNull("by", UUID.class) : spec.bind("by", handledBy);
        return spec.fetch().rowsUpdated().filter(n -> n > 0)
                .flatMap(n -> db.sql("SELECT * FROM tnt_actor.tnt_user_support_message WHERE id = :id")
                        .bind("id", messageId).map((r, m) -> supportMessage(r)).one());
    }

    private static SupportMessage supportMessage(Row r) {
        return new SupportMessage(r.get("id", UUID.class), r.get("user_id", UUID.class), r.get("body", String.class),
                instant(r, "created_at"), instant(r, "handled_at"), r.get("handled_by", UUID.class));
    }

    private static DatabaseClient.GenericExecuteSpec bindPlatform(DatabaseClient.GenericExecuteSpec spec, String platform) {
        return platform == null || platform.isBlank() ? spec.bindNull("p", String.class) : spec.bind("p", platform.trim());
    }

    private static TntUser map(Row r) {
        return new TntUser(
                r.get("user_id", UUID.class),
                instant(r, "first_seen_at"),
                r.get("first_seen_tenant_id", UUID.class),
                r.get("first_seen_platform", String.class),
                instant(r, "last_seen_at"),
                r.get("kernel_actor_id", UUID.class),
                AccountStatus.parse(r.get("status", String.class)),
                r.get("status_reason", String.class),
                instant(r, "status_since"),
                instant(r, "status_until"),
                r.get("status_decided_by", UUID.class),
                r.get("identity_kyc_status", String.class),
                instant(r, "identity_verified_at"),
                r.get("identity_reviewed_by", UUID.class),
                r.get("identity_rejection", String.class),
                r.get("terms_version", String.class),
                instant(r, "terms_accepted_at"),
                r.get("version", Long.class) == null ? 0L : r.get("version", Long.class));
    }

    private static Instant instant(Row r, String column) {
        OffsetDateTime v = r.get(column, OffsetDateTime.class);
        return v == null ? null : v.toInstant();
    }
}
