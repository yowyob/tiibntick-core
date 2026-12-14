package com.yowyob.tiibntick.core.delivery.adapter.out.persistence;

import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Cross-tenant read model for the platform administrators. Plain SQL on purpose: no tenant predicate (the caller is
 * a TNT_ADMIN on an explicit, audited admin route), and the screens only need a compact projection.
 */
@Component
public class MarketAdminQueryAdapter implements MarketAdminQueryPort {

    private static final List<String> ANNOUNCEMENT_COLUMNS = List.of("id", "tenant_id", "client_id", "title", "status",
            "urgency", "offered_amount", "currency", "pricing_mode", "pickup_city", "delivery_city",
            "required_vehicle_type", "payment_method", "parcel_id", "created_at");
    private static final List<String> DELIVERY_COLUMNS = List.of("id", "tenant_id", "announcement_id", "parcel_id",
            "sender_id", "delivery_person_id", "tracking_code", "status", "urgency", "pickup_city", "delivery_city",
            "agreed_amount", "agreed_currency", "recipient_name", "recipient_phone", "created_at");

    private final DatabaseClient db;

    public MarketAdminQueryAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Flux<Map<String, Object>> listAnnouncements(String status, UUID tenantId, UUID clientId, int limit,
                                                       long offset) {
        Filter f = new Filter().eq("status", status).eq("tenant_id", tenantId).eq("client_id", clientId);
        return select("tnt_delivery_announcements", ANNOUNCEMENT_COLUMNS, f, "created_at DESC, id", limit, offset);
    }

    @Override
    public Mono<Map<String, Object>> getAnnouncement(UUID announcementId) {
        return select("tnt_delivery_announcements", ANNOUNCEMENT_COLUMNS, new Filter().eq("id", announcementId),
                "id", 1, 0).next();
    }

    @Override
    public Flux<Map<String, Object>> listDeliveries(String status, UUID tenantId, UUID senderId,
                                                    UUID deliveryPersonId, String trackingCode, int limit,
                                                    long offset) {
        Filter f = new Filter().eq("status", status).eq("tenant_id", tenantId).eq("sender_id", senderId)
                .eq("delivery_person_id", deliveryPersonId).eq("tracking_code", trackingCode);
        return select("tnt_deliveries", DELIVERY_COLUMNS, f, "created_at DESC, id", limit, offset);
    }

    @Override
    public Mono<Map<String, Object>> getDelivery(UUID deliveryId) {
        return select("tnt_deliveries", DELIVERY_COLUMNS, new Filter().eq("id", deliveryId), "id", 1, 0).next();
    }

    @Override
    public Mono<Map<String, Long>> countAnnouncementsByStatus() {
        return countByStatus("tnt_delivery_announcements");
    }

    @Override
    public Mono<Map<String, Long>> countDeliveriesByStatus() {
        return countByStatus("tnt_deliveries");
    }

    private Mono<Map<String, Long>> countByStatus(String table) {
        return db.sql("SELECT status, COUNT(*) AS n FROM " + table + " GROUP BY status ORDER BY status")
                .map((row, md) -> Map.entry(String.valueOf(row.get("status")), ((Number) row.get("n")).longValue()))
                .all()
                .collectMap(Map.Entry::getKey, Map.Entry::getValue, LinkedHashMap::new);
    }

    /** Table and column names come from the constants above, never from the request; values are bound. */
    private Flux<Map<String, Object>> select(String table, List<String> columns, Filter f, String order, int limit,
                                             long offset) {
        String sql = "SELECT " + String.join(", ", columns) + " FROM " + table + f.where() + " ORDER BY " + order
                + " LIMIT " + limit + " OFFSET " + offset;
        DatabaseClient.GenericExecuteSpec spec = db.sql(sql);
        for (var e : f.values.entrySet()) {
            spec = spec.bind(e.getKey(), e.getValue());
        }
        return spec.map((row, md) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            for (String c : columns) {
                m.put(c, row.get(c));
            }
            return m;
        }).all();
    }

    /** Optional equality filters; a {@code null} value adds nothing. */
    private static final class Filter {
        private final List<String> clauses = new ArrayList<>();
        private final Map<String, Object> values = new LinkedHashMap<>();

        Filter eq(String column, Object value) {
            if (value != null && !(value instanceof String s && s.isBlank())) {
                clauses.add(column + " = :" + column);
                values.put(column, value);
            }
            return this;
        }

        String where() {
            return clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
        }
    }
}
