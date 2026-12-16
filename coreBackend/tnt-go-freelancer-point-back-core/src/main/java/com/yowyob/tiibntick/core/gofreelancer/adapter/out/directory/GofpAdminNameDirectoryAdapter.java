package com.yowyob.tiibntick.core.gofreelancer.adapter.out.directory;

import com.yowyob.tiibntick.core.delivery.application.port.out.AdminNameDirectoryPort;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Readable names for the identifiers of the administrators' delivery and announcement lists. The rows of those lists
 * carry whichever identifier the flow stored (the Go user, the core user, the courier profile, the relay point or
 * its core hub), so one identifier is looked up in every place it can be: the first name found wins, in this order
 * of reliability: a person, a courier or client profile (through its person), a relay point.
 */
@Component
public class GofpAdminNameDirectoryAdapter implements AdminNameDirectoryPort {

    private static final String SQL = """
            SELECT k AS id, n AS name, prio FROM (
                SELECT id AS k, btrim(first_name || ' ' || last_name) AS n, 1 AS prio FROM gofp_users WHERE id = ANY(:ids)
                UNION ALL
                SELECT core_user_id, btrim(first_name || ' ' || last_name), 1 FROM gofp_users WHERE core_user_id = ANY(:ids)
                UNION ALL
                SELECT f.id, COALESCE(NULLIF(btrim(u.first_name || ' ' || u.last_name), ''), f.commercial_name), 2
                  FROM gofp_freelancers f LEFT JOIN gofp_users u ON u.core_user_id = f.core_user_id
                 WHERE f.id = ANY(:ids)
                UNION ALL
                SELECT f.core_freelancer_id, COALESCE(NULLIF(btrim(u.first_name || ' ' || u.last_name), ''), f.commercial_name), 2
                  FROM gofp_freelancers f LEFT JOIN gofp_users u ON u.core_user_id = f.core_user_id
                 WHERE f.core_freelancer_id = ANY(:ids)
                UNION ALL
                SELECT c.id, btrim(u.first_name || ' ' || u.last_name), 2
                  FROM gofp_clients c JOIN gofp_users u ON u.core_user_id = c.core_user_id WHERE c.id = ANY(:ids)
                UNION ALL
                SELECT c.core_client_id, btrim(u.first_name || ' ' || u.last_name), 2
                  FROM gofp_clients c JOIN gofp_users u ON u.core_user_id = c.core_user_id
                 WHERE c.core_client_id = ANY(:ids)
                UNION ALL
                SELECT id, name, 3 FROM gofp_relay_points WHERE id = ANY(:ids)
                UNION ALL
                SELECT core_relay_point_id, name, 3 FROM gofp_relay_points WHERE core_relay_point_id = ANY(:ids)
            ) x WHERE n IS NOT NULL AND n <> ''
            """;

    private final DatabaseClient db;

    public GofpAdminNameDirectoryAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Map<UUID, String>> names(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return Mono.just(Map.of());
        }
        return db.sql(SQL).bind("ids", ids.toArray(new UUID[0]))
                .map((row, md) -> new Found(row.get("id", UUID.class), row.get("name", String.class),
                        row.get("prio", Integer.class)))
                .all().collect(HashMap<UUID, Found>::new, (acc, f) -> acc.merge(f.id(), f,
                        (a, b) -> b.prio() < a.prio() ? b : a))
                .map(best -> {
                    Map<UUID, String> out = new HashMap<>();
                    best.forEach((id, f) -> out.put(id, f.name()));
                    return out;
                });
    }

    private record Found(UUID id, String name, int prio) {
    }
}
