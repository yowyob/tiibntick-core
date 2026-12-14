package com.yowyob.tiibntick.core.tp.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Removes an abusive rating on the order of a platform administrator (spec 7.4 L10). The rating is not deleted: it is
 * marked as moderated with the reason and the administrator, no longer listed and no longer counted, and the average
 * and the count of the rated profile are recomputed from the ratings that remain. The action is journaled.
 */
@Service
public class RatingModerationService {

    private final DatabaseClient db;
    private IAdminActionRecorder journal;

    public RatingModerationService(DatabaseClient db) {
        this.db = db;
    }

    @Autowired(required = false)
    public void setJournal(IAdminActionRecorder journal) {
        this.journal = journal;
    }

    public Mono<Map<String, Object>> get(UUID id) {
        return db.sql("""
                SELECT id, tenant_id, rated_third_party_id, rater_actor_id, mission_id, score, comment, created_at,
                       subject_kind, moderated_at, moderation_reason
                FROM tnt_tp_ratings WHERE id = :id""").bind("id", id)
                .map((r, md) -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    for (String c : new String[]{"id", "tenant_id", "rated_third_party_id", "rater_actor_id",
                            "mission_id", "score", "comment", "created_at", "subject_kind", "moderated_at",
                            "moderation_reason"}) {
                        m.put(c, r.get(c));
                    }
                    return m;
                }).one()
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "No rating " + id)));
    }

    public Mono<Map<String, Object>> remove(UUID id, UUID adminUserId, String reason) {
        if (reason == null || reason.isBlank()) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "A reason is mandatory"));
        }
        return get(id).flatMap(rating -> {
            if (rating.get("moderated_at") != null) {
                return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, "Rating already removed"));
            }
            UUID tenant = (UUID) rating.get("tenant_id");
            UUID rated = (UUID) rating.get("rated_third_party_id");
            return db.sql("""
                            UPDATE tnt_tp_ratings SET moderated_at = :at, moderation_reason = :reason, moderated_by = :by
                            WHERE id = :id AND moderated_at IS NULL""")
                    .bind("at", OffsetDateTime.now(ZoneOffset.UTC)).bind("reason", reason.trim())
                    .bind("by", adminUserId == null ? new UUID(0, 0) : adminUserId).bind("id", id)
                    .fetch().rowsUpdated()
                    .flatMap(n -> n == 0 ? Mono.<Long>error(new ResponseStatusException(HttpStatus.CONFLICT,
                            "Rating already removed")) : recompute(tenant, rated))
                    .then(record(adminUserId, id, tenant, reason, rating))
                    .thenReturn(Map.<String, Object>of("id", id, "removed", true));
        });
    }

    /** The profile figures are those of the ratings that still count. */
    private Mono<Long> recompute(UUID tenant, UUID rated) {
        return db.sql("""
                        UPDATE tnt_client_profiles p SET
                            rating_count = s.n,
                            average_rating = CASE WHEN s.n = 0 THEN NULL ELSE ROUND(s.avg::numeric, 1) END
                        FROM (SELECT COUNT(*)::int AS n, AVG(score) AS avg FROM tnt_tp_ratings
                              WHERE tenant_id = :tenant AND rated_third_party_id = :rated AND moderated_at IS NULL) s
                        WHERE p.tenant_id = :tenant AND p.third_party_id = :rated""")
                .bind("tenant", tenant).bind("rated", rated).fetch().rowsUpdated();
    }

    private Mono<Void> record(UUID admin, UUID id, UUID tenant, String reason, Map<String, Object> rating) {
        if (journal == null || admin == null) {
            return Mono.empty();
        }
        return journal.record(new IAdminActionRecorder.AdminAction(admin, "RATING_REMOVE", "RATING", id.toString(),
                tenant, reason, Map.of("score", String.valueOf(rating.get("score")),
                "ratedThirdPartyId", String.valueOf(rating.get("rated_third_party_id")))));
    }
}
