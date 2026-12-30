package com.yowyob.tiibntick.core.administration.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The immutable journal of platform administrator actions (spec 4 bis). Append-only in the database (a trigger refuses
 * UPDATE and DELETE); this service only inserts and reads.
 */
@Service
public class AdminActionJournal implements IAdminActionRecorder {

    private static final Logger log = LoggerFactory.getLogger(AdminActionJournal.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    static final int MAX_PAGE_SIZE = 200;

    private final DatabaseClient db;

    public AdminActionJournal(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Void> record(AdminAction a) {
        return insert(a, false);
    }

    /** D-378: a sensitive action is refused with a 503 when its line cannot be written. */
    @Override
    public Mono<Void> recordRequired(AdminAction a) {
        return insert(a, true);
    }

    private Mono<Void> insert(AdminAction a, boolean required) {
        if (a == null || a.actorUserId() == null || a.action() == null || a.objectType() == null
                || a.objectId() == null) {
            // never silent: an administrator action without a complete line is a hole in the journal (IDF-010)
            log.error("ADMIN_ACTION_INCOMPLETE not recorded: action={} type={} objectId={} actorPresent={}",
                    a == null ? null : a.action(), a == null ? null : a.objectType(), a == null ? null : a.objectId(),
                    a != null && a.actorUserId() != null);
            return required ? Mono.error(new JournalUnavailableException(
                    new IllegalArgumentException("incomplete journal line"))) : Mono.empty();
        }
        return Mono.defer(() -> {
            DatabaseClient.GenericExecuteSpec spec = db.sql("""
                INSERT INTO administration.tnt_admin_actions
                    (id, occurred_at, actor_user_id, action, object_type, object_id, object_tenant_id, reason, details)
                VALUES (:id, :at, :actor, :action, :type, :oid, :tenant, :reason, :details)""")
                .bind("id", UUID.randomUUID())
                .bind("at", OffsetDateTime.now(ZoneOffset.UTC))
                .bind("actor", a.actorUserId())
                .bind("action", a.action())
                .bind("type", a.objectType())
                .bind("oid", a.objectId());
            spec = a.objectTenantId() == null ? spec.bindNull("tenant", UUID.class) : spec.bind("tenant", a.objectTenantId());
            spec = a.reason() == null ? spec.bindNull("reason", String.class) : spec.bind("reason", a.reason());
            String details = json(a.details());
            spec = details == null ? spec.bindNull("details", String.class) : spec.bind("details", details);
            return spec.fetch().rowsUpdated();
        })
                .doOnSuccess(n -> log.info("ADMIN_ACTION {} {} {} by {} tenant={} reasonLength={}", a.action(), a.objectType(),
                        a.objectId(), a.actorUserId(), a.objectTenantId(),
                        a.reason() == null ? 0 : a.reason().length()))
                .onErrorResume(e -> {
                    log.error("ADMIN_ACTION_UNRECORDED {} {} {} by {}: {}", a.action(), a.objectType(), a.objectId(),
                            a.actorUserId(), e.toString());
                    return required ? Mono.error(new JournalUnavailableException(e)) : Mono.empty();
                })
                .then();
    }

    /** Filters are optional; newest first. */
    public Mono<List<Map<String, Object>>> search(UUID actor, String action, String objectType, String objectId,
                                                  Instant from, Instant to, int page, int size) {
        List<String> where = new ArrayList<>();
        Map<String, Object> values = new LinkedHashMap<>();
        add(where, values, "actor_user_id = :actor", "actor", actor);
        add(where, values, "action = :action", "action", blank(action));
        add(where, values, "object_type = :type", "type", blank(objectType));
        add(where, values, "object_id = :oid", "oid", blank(objectId));
        add(where, values, "occurred_at >= :from", "from", from == null ? null : OffsetDateTime.ofInstant(from, ZoneOffset.UTC));
        add(where, values, "occurred_at < :to", "to", to == null ? null : OffsetDateTime.ofInstant(to, ZoneOffset.UTC));
        int n = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        String sql = "SELECT id, occurred_at, actor_user_id, action, object_type, object_id, object_tenant_id, reason, "
                + "details FROM administration.tnt_admin_actions"
                + (where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where))
                + " ORDER BY occurred_at DESC, id LIMIT " + n + " OFFSET " + (long) Math.max(0, page) * n;
        DatabaseClient.GenericExecuteSpec spec = db.sql(sql);
        for (var e : values.entrySet()) {
            spec = spec.bind(e.getKey(), e.getValue());
        }
        return spec.map((row, md) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            for (String c : List.of("id", "occurred_at", "actor_user_id", "action", "object_type", "object_id",
                    "object_tenant_id", "reason", "details")) {
                m.put(c, row.get(c));
            }
            return m;
        }).all().collectList();
    }

    private static void add(List<String> where, Map<String, Object> values, String clause, String name, Object v) {
        if (v != null) {
            where.add(clause);
            values.put(name, v);
        }
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String json(Map<String, Object> details) {
        if (details == null || details.isEmpty()) {
            return null;
        }
        try {
            return JSON.writeValueAsString(details);
        } catch (JsonProcessingException e) {
            return String.valueOf(details);
        }
    }
}
