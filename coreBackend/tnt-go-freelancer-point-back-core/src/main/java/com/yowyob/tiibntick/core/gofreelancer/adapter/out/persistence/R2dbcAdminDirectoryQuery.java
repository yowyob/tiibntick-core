package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.common.admin.AdminListQuery;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.AdminDirectoryQueryPort;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** {@link AdminDirectoryQueryPort} in plain SQL. */
@Component
public class R2dbcAdminDirectoryQuery implements AdminDirectoryQueryPort {

    private static final String FREELANCER_STATUS = "COALESCE(dp.status, 'PENDING')";
    private static final String FREELANCERS = "gofp_freelancers f LEFT JOIN tnt_delivery_persons dp ON dp.id = f.id "
            + "LEFT JOIN gofp_users u ON u.core_user_id = f.core_user_id";
    private static final String CLIENTS = "gofp_clients c LEFT JOIN gofp_users u ON u.core_user_id = c.core_user_id";

    private final DatabaseClient db;

    public R2dbcAdminDirectoryQuery(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<IdPage> freelancerIds(String status, String q, int page, int size) {
        return ids(AdminListQuery.of("f.id", FREELANCERS, List.of("id"), "f.created_at DESC NULLS LAST, f.id")
                .raw(FREELANCER_STATUS + " = :status", "status", upper(status))
                .search(q, "f.commercial_name", "u.first_name", "u.last_name", "u.email", "u.phone"), page, size);
    }

    @Override
    public Mono<IdPage> clientIds(String status, String q, int page, int size) {
        return ids(AdminListQuery.of("c.id", CLIENTS, List.of("id"), "c.created_at DESC NULLS LAST, c.id")
                .eq("c.status", "status", upper(status))
                .search(q, "u.first_name", "u.last_name", "u.email", "u.phone"), page, size);
    }

    @Override
    public Mono<IdPage> relayPointIds(String status, String q, int page, int size) {
        return ids(AdminListQuery.of("r.id", "gofp_relay_points r", List.of("id"), "r.created_at DESC NULLS LAST, r.id")
                .eq("r.status", "status", upper(status))
                .search(q, "r.name", "r.owner_first_name", "r.owner_last_name", "r.owner_email", "r.owner_phone"),
                page, size);
    }

    @Override
    public Mono<Map<String, Long>> freelancerCountsByStatus() {
        return counts("SELECT " + FREELANCER_STATUS + " AS s, COUNT(*) AS n FROM gofp_freelancers f "
                + "LEFT JOIN tnt_delivery_persons dp ON dp.id = f.id GROUP BY 1");
    }

    @Override
    public Mono<Map<String, Long>> clientCountsByStatus() {
        return counts("SELECT COALESCE(status, 'UNKNOWN') AS s, COUNT(*) AS n FROM gofp_clients GROUP BY 1");
    }

    @Override
    public Mono<Map<String, Long>> relayPointCountsByStatus() {
        return counts("SELECT COALESCE(status, 'UNKNOWN') AS s, COUNT(*) AS n FROM gofp_relay_points GROUP BY 1");
    }

    private Mono<IdPage> ids(AdminListQuery query, int page, int size) {
        return query.execute(db, page, size).map(p -> new IdPage(
                p.items().stream().map(m -> UUID.fromString(String.valueOf(m.get("id")))).toList(), p.total()));
    }

    private Mono<Map<String, Long>> counts(String sql) {
        return db.sql(sql).map((row, md) -> Map.entry(String.valueOf(row.get("s")),
                        ((Number) row.get("n")).longValue()))
                .all().collectList().map(entries -> {
                    Map<String, Long> m = new TreeMap<>();
                    entries.forEach(e -> m.put(e.getKey(), e.getValue()));
                    return m;
                });
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
