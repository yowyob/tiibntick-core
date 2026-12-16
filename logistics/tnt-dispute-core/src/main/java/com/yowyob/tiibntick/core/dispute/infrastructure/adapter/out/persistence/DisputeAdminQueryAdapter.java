package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.out.persistence;

import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeAdminQueryPort;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Cross-tenant read of the disputes for the platform administrators: plain SQL, no tenant predicate (the caller is a
 * TNT_ADMIN on an explicit admin route), snake_case keys like the other administration lists.
 */
@Component
public class DisputeAdminQueryAdapter implements IDisputeAdminQueryPort {

    private static final List<String> COLUMNS = List.of("id", "tenant_id", "reference", "status", "priority",
            "category", "claimant_id", "claimant_type", "respondent_id", "respondent_type", "mission_id",
            "package_id", "tracking_code", "filed_at", "deadline", "assigned_mediator_id", "resolution_type",
            "compensation_amount", "compensation_currency", "closed_at", "created_at");

    private final DatabaseClient db;

    public DisputeAdminQueryAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Page> list(String status, String priority, String category, String tenantId, String q, int limit,
                           long offset) {
        List<String> where = new ArrayList<>();
        Map<String, Object> values = new LinkedHashMap<>();
        add(where, values, "status", status);
        add(where, values, "priority", priority);
        add(where, values, "category", category);
        add(where, values, "tenant_id", tenantId);
        if (q != null && !q.isBlank()) {
            where.add("(lower(reference) LIKE :q ESCAPE '\\' OR lower(tracking_code) LIKE :q ESCAPE '\\')");
            values.put("q", "%" + q.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%")
                    .replace("_", "\\_") + "%");
        }
        String clause = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        DatabaseClient.GenericExecuteSpec rows = db.sql("SELECT " + String.join(", ", COLUMNS)
                + " FROM tnt_disputes" + clause + " ORDER BY filed_at DESC, id LIMIT " + limit + " OFFSET " + offset);
        DatabaseClient.GenericExecuteSpec count = db.sql("SELECT COUNT(*) AS n FROM tnt_disputes" + clause);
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

    private static void add(List<String> where, Map<String, Object> values, String column, String value) {
        if (value != null && !value.isBlank()) {
            where.add(column + " = :" + column);
            values.put(column, value.trim());
        }
    }
}
