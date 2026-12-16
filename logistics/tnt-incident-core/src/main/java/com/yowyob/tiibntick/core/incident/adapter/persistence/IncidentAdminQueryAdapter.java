package com.yowyob.tiibntick.core.incident.adapter.persistence;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Cross-tenant read of the incidents for the platform administrators: plain SQL, no tenant predicate (the caller is a
 * TNT_ADMIN on an explicit admin route), snake_case keys like the other administration lists.
 */
@Component
public class IncidentAdminQueryAdapter {

    private static final List<String> COLUMNS = List.of("id", "reference_code", "tenant_id", "agency_id",
            "source_platform", "mission_id", "category", "type", "severity", "status", "resolution_mode",
            "tracking_code", "blocking", "sla_breached", "reported_by_actor_id", "reported_at", "resolved_at",
            "closed_at", "created_at");

    private final DatabaseClient db;

    public IncidentAdminQueryAdapter(DatabaseClient db) {
        this.db = db;
    }

    /** One page: the rows and the total behind the filters. */
    public record Page(List<Map<String, Object>> items, long total) {
    }

    public Mono<Page> list(String status, String severity, UUID tenantId, UUID agencyId, String q, int limit,
                           long offset) {
        List<String> where = new ArrayList<>();
        Map<String, Object> values = new LinkedHashMap<>();
        eq(where, values, "status", status);
        eq(where, values, "severity", severity);
        eq(where, values, "tenant_id", tenantId);
        eq(where, values, "agency_id", agencyId);
        if (q != null && !q.isBlank()) {
            where.add("(lower(reference_code) LIKE :q ESCAPE '\\' OR lower(tracking_code) LIKE :q ESCAPE '\\' "
                    + "OR lower(description) LIKE :q ESCAPE '\\')");
            values.put("q", "%" + q.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%")
                    .replace("_", "\\_") + "%");
        }
        String clause = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        DatabaseClient.GenericExecuteSpec rows = db.sql("SELECT " + String.join(", ", COLUMNS)
                + " FROM tnt_incidents" + clause + " ORDER BY reported_at DESC NULLS LAST, id LIMIT " + limit
                + " OFFSET " + offset);
        DatabaseClient.GenericExecuteSpec count = db.sql("SELECT COUNT(*) AS n FROM tnt_incidents" + clause);
        for (var e : values.entrySet()) {
            rows = rows.bind(e.getKey(), e.getValue());
            count = count.bind(e.getKey(), e.getValue());
        }
        Mono<List<Map<String, Object>>> items = rows.map((row, md) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            for (String c : COLUMNS) {
                m.put(c, row.get(c));
            }
            return m;
        }).all().collectList();
        Mono<Long> total = count.map((row, md) -> ((Number) row.get("n")).longValue()).one();
        return Mono.zip(items, total).map(t -> new Page(t.getT1(), t.getT2()));
    }

    private static void eq(List<String> where, Map<String, Object> values, String column, Object value) {
        if (value != null && !(value instanceof String s && s.isBlank())) {
            where.add(column + " = :" + column);
            values.put(column, value instanceof String s ? s.trim() : value);
        }
    }
}
