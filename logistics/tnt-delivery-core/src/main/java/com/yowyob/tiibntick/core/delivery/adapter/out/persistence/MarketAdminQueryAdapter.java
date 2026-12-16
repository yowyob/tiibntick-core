package com.yowyob.tiibntick.core.delivery.adapter.out.persistence;

import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Cross-tenant read model for the platform administrators. Plain SQL on purpose: no tenant predicate (the caller is
 * a TNT_ADMIN on an explicit, audited admin route), and the screens only need a compact projection.
 *
 * <p>The tracking code is the <b>parcel's</b> (D-136): a delivery carries none of its own any more, so the delivery
 * queries join {@code tnt_parcels} and fall back on the legacy delivery code only for the codes printed before D-136.
 * The tenant of a parcel is the tenant of its current delivery, or of the latest one ({@code tnt_parcels} has no
 * {@code tenant_id}).
 */
@Component
public class MarketAdminQueryAdapter implements MarketAdminQueryPort {

    private static final List<String> ANNOUNCEMENT_COLUMNS = List.of("id", "tenant_id", "client_id", "title", "status",
            "urgency", "offered_amount", "currency", "pricing_mode", "pickup_city", "delivery_city",
            "required_vehicle_type", "payment_method", "parcel_id", "created_at");

    /** Select list of a delivery: every column is read through the alias {@code d}, the code through the parcel. */
    private static final List<String> DELIVERY_COLUMNS = List.of("id", "tenant_id", "announcement_id", "parcel_id",
            "sender_id", "delivery_person_id", "tracking_code", "status", "urgency", "pickup_city", "delivery_city",
            "agreed_amount", "agreed_currency", "recipient_name", "recipient_phone", "relay_hub_id", "created_at");
    private static final String DELIVERY_SELECT = "d.id, d.tenant_id, d.announcement_id, d.parcel_id, d.sender_id, "
            + "d.delivery_person_id, COALESCE(p.tracking_code, d.tracking_code) AS tracking_code, d.status, "
            + "d.urgency, d.pickup_city, d.delivery_city, d.agreed_amount, d.agreed_currency, d.recipient_name, "
            + "d.recipient_phone, d.relay_hub_id, d.created_at";
    private static final String DELIVERY_FROM = "tnt_deliveries d LEFT JOIN tnt_parcels p ON p.id = d.parcel_id";

    private static final List<String> PARCEL_COLUMNS = List.of("id", "tracking_code", "designation", "status",
            "status_changed_at", "weight_kg", "fragile", "perishable", "tenant_id", "current_delivery_id",
            "delivery_status", "sender_id", "recipient_name", "recipient_phone", "pickup_city", "delivery_city",
            "custody_holder_type", "custody_holder_id", "custody_hub_id", "open_dispute_id", "failed_return_count",
            "return_cause", "created_at", "updated_at");
    private static final List<String> PARCEL_DETAIL_EXTRA = List.of("width_cm", "height_cm", "length_cm",
            "thickness_cm", "description", "photo_url", "return_cost_payer", "closed_reason");

    /**
     * A parcel and the delivery it is read through: the current one, else the latest. A lateral join keeps one row
     * per parcel whatever the number of deliveries (outbound, return, redelivery).
     */
    private static final String PARCEL_FROM = "tnt_parcels p LEFT JOIN LATERAL ("
            + "SELECT x.id, x.tenant_id, x.status, x.sender_id, x.recipient_name, x.recipient_phone, x.pickup_city, "
            + "x.delivery_city FROM tnt_deliveries x WHERE x.parcel_id = p.id "
            + "ORDER BY (x.id = p.current_delivery_id) DESC, x.created_at DESC LIMIT 1) d ON TRUE";
    private static final String PARCEL_SELECT = "p.id, p.tracking_code, p.designation, p.status, p.status_changed_at, "
            + "p.weight_kg, p.fragile, p.perishable, d.tenant_id, p.current_delivery_id, d.status AS delivery_status, "
            + "d.sender_id, d.recipient_name, d.recipient_phone, d.pickup_city, d.delivery_city, "
            + "p.custody_holder_type, p.custody_holder_id, p.custody_hub_id, p.open_dispute_id, "
            + "p.failed_return_count, p.return_cause, p.created_at, p.updated_at";
    private static final String PARCEL_DETAIL_SELECT = PARCEL_SELECT + ", p.width_cm, p.height_cm, p.length_cm, "
            + "p.thickness_cm, p.description, p.photo_url, p.return_cost_payer, p.closed_reason";

    private final DatabaseClient db;

    public MarketAdminQueryAdapter(DatabaseClient db) {
        this.db = db;
    }

    // ── announcements ────────────────────────────────────────────────────────────────────────────────────────

    @Override
    public Flux<Map<String, Object>> listAnnouncements(String status, UUID tenantId, UUID clientId, String q,
                                                       int limit, long offset) {
        return select(announcementFilter(status, tenantId, clientId, q), "id, tenant_id, client_id, title, status, "
                + "urgency, offered_amount, currency, pricing_mode, pickup_city, delivery_city, "
                + "required_vehicle_type, payment_method, parcel_id, created_at", "tnt_delivery_announcements",
                ANNOUNCEMENT_COLUMNS, "created_at DESC, id", limit, offset);
    }

    @Override
    public Mono<Long> countAnnouncements(String status, UUID tenantId, UUID clientId, String q) {
        return count("tnt_delivery_announcements", announcementFilter(status, tenantId, clientId, q));
    }

    private static Filter announcementFilter(String status, UUID tenantId, UUID clientId, String q) {
        return new Filter().eq("status", "status", status).eq("tenant_id", "tenant_id", tenantId)
                .eq("client_id", "client_id", clientId).search(q, "title", "pickup_city", "delivery_city");
    }

    @Override
    public Mono<Map<String, Object>> getAnnouncement(UUID announcementId) {
        return select(new Filter().eq("id", "id", announcementId), String.join(", ", ANNOUNCEMENT_COLUMNS),
                "tnt_delivery_announcements", ANNOUNCEMENT_COLUMNS, "id", 1, 0).next();
    }

    // ── deliveries ───────────────────────────────────────────────────────────────────────────────────────────

    @Override
    public Flux<Map<String, Object>> listDeliveries(String status, UUID tenantId, UUID senderId,
                                                    UUID deliveryPersonId, String trackingCode, String q, int limit,
                                                    long offset) {
        return select(deliveryFilter(status, tenantId, senderId, deliveryPersonId, trackingCode, q), DELIVERY_SELECT,
                DELIVERY_FROM, DELIVERY_COLUMNS, "d.created_at DESC, d.id", limit, offset);
    }

    @Override
    public Mono<Long> countDeliveries(String status, UUID tenantId, UUID senderId, UUID deliveryPersonId,
                                      String trackingCode, String q) {
        return count(DELIVERY_FROM, deliveryFilter(status, tenantId, senderId, deliveryPersonId, trackingCode, q));
    }

    private static Filter deliveryFilter(String status, UUID tenantId, UUID senderId, UUID deliveryPersonId,
                                         String trackingCode, String q) {
        Filter f = new Filter().eq("d.status", "status", status).eq("d.tenant_id", "tenant_id", tenantId)
                .eq("d.sender_id", "sender_id", senderId)
                .eq("d.delivery_person_id", "delivery_person_id", deliveryPersonId);
        // exact code, in either place (the parcel's, or the legacy one of a delivery), whatever the case or the blanks
        String code = normaliseCode(trackingCode);
        if (code != null) {
            f.raw("(upper(btrim(p.tracking_code)) = :code OR upper(btrim(d.tracking_code)) = :code)", "code", code);
        }
        return f.search(q, "p.tracking_code", "d.tracking_code", "d.recipient_name", "d.recipient_phone",
                "d.pickup_city", "d.delivery_city");
    }

    @Override
    public Mono<Map<String, Object>> getDelivery(UUID deliveryId) {
        return select(new Filter().eq("d.id", "id", deliveryId), DELIVERY_SELECT, DELIVERY_FROM, DELIVERY_COLUMNS,
                "d.id", 1, 0).next();
    }

    // ── parcels ──────────────────────────────────────────────────────────────────────────────────────────────

    @Override
    public Flux<Map<String, Object>> listParcels(ParcelFilter f, int limit, long offset) {
        return select(parcelFilter(f), PARCEL_SELECT, PARCEL_FROM, PARCEL_COLUMNS, "p.created_at DESC, p.id", limit,
                offset);
    }

    @Override
    public Mono<Long> countParcels(ParcelFilter f) {
        return count(PARCEL_FROM, parcelFilter(f));
    }

    private static Filter parcelFilter(ParcelFilter f) {
        Filter w = new Filter().eq("p.status", "status", f.status()).eq("d.tenant_id", "tenant_id", f.tenantId())
                .eq("p.custody_hub_id", "hub", f.custodyHubId());
        String code = normaliseCode(f.trackingCode());
        if (code != null) {
            w.raw("upper(btrim(p.tracking_code)) = :code", "code", code);
        }
        if (Boolean.TRUE.equals(f.disputed())) {
            w.raw("p.open_dispute_id IS NOT NULL", null, null);
        } else if (Boolean.FALSE.equals(f.disputed())) {
            w.raw("p.open_dispute_id IS NULL", null, null);
        }
        if (f.blockedReturn() != null) {
            w.raw("p.status = 'RETURN_REQUESTED' AND COALESCE(p.failed_return_count, 0) >= :maxReturns",
                    "maxReturns", f.blockedReturn());
        }
        return w.search(f.q(), "p.tracking_code", "p.designation", "d.recipient_name");
    }

    @Override
    public Mono<Map<String, Object>> getParcel(UUID parcelId) {
        return select(new Filter().eq("p.id", "id", parcelId), PARCEL_DETAIL_SELECT, PARCEL_FROM,
                union(PARCEL_COLUMNS, PARCEL_DETAIL_EXTRA), "p.id", 1, 0).next();
    }

    @Override
    public Flux<Map<String, Object>> deliveriesOfParcel(UUID parcelId) {
        return select(new Filter().eq("d.parcel_id", "parcel", parcelId), "d.id, d.status, d.kind, d.delivery_person_id, "
                + "d.return_guarantee_status, d.return_guarantee_reason, d.created_at", "tnt_deliveries d",
                List.of("id", "status", "kind", "delivery_person_id", "return_guarantee_status",
                        "return_guarantee_reason", "created_at"), "d.created_at DESC, d.id", 100, 0);
    }

    @Override
    public Flux<Map<String, Object>> incidentsOfParcel(UUID parcelId) {
        return ifTable("tnt_incidents", () -> select(new Filter().eq("l.parcel_id", "parcel", parcelId),
                "i.id, i.type, i.severity, i.status, i.description, i.created_at",
                "tnt_parcel_incident_links l JOIN tnt_incidents i ON i.id = l.incident_id",
                List.of("id", "type", "severity", "status", "description", "created_at"),
                "i.created_at DESC, i.id", 100, 0));
    }

    @Override
    public Flux<Map<String, Object>> disputesOfParcel(UUID parcelId) {
        return ifTable("tnt_disputes", () -> select(new Filter().eq("d.package_id", "parcel", parcelId.toString()),
                "d.id, d.reference, d.status, d.category, d.priority, d.created_at", "tnt_disputes d",
                List.of("id", "reference", "status", "category", "priority", "created_at"),
                "d.created_at DESC, d.id", 100, 0));
    }

    /**
     * Runs the lookup only when the table of another module exists in this deployment ({@code to_regclass}), so the
     * parcel detail does not depend on every module being installed.
     */
    private Flux<Map<String, Object>> ifTable(String table, java.util.function.Supplier<Flux<Map<String, Object>>> lookup) {
        return db.sql("SELECT to_regclass('" + table + "') IS NOT NULL AS present")
                .map((row, md) -> Boolean.TRUE.equals(row.get("present"))).one()
                .flatMapMany(present -> present ? lookup.get() : Flux.empty());
    }

    @Override
    public Mono<Map<String, Long>> countParcelsByStatus() {
        return countByStatus("tnt_parcels");
    }

    @Override
    public Mono<Long> countBlockedReturns(int maxFailedReturns) {
        return db.sql("SELECT COUNT(*) AS n FROM tnt_parcels WHERE status = 'RETURN_REQUESTED' "
                        + "AND COALESCE(failed_return_count, 0) >= :max")
                .bind("max", maxFailedReturns).map((row, md) -> ((Number) row.get("n")).longValue()).one();
    }

    @Override
    public Flux<Map<String, Object>> returnGuaranteeQueue(int limit, long offset) {
        return select(new Filter().raw("d.return_guarantee_status IN ('NOT_HANDLED', 'FAILED')", null, null),
                "d.id, d.parcel_id, d.tenant_id, d.status, d.return_guarantee_status, d.return_guarantee_reason, "
                        + "COALESCE(p.tracking_code, d.tracking_code) AS tracking_code, d.created_at", DELIVERY_FROM,
                List.of("id", "parcel_id", "tenant_id", "status", "return_guarantee_status",
                        "return_guarantee_reason", "tracking_code", "created_at"), "d.created_at DESC, d.id", limit,
                offset);
    }

    @Override
    public Flux<Map<String, Object>> unpublishedReturnDrafts(int limit, long offset) {
        return select(new Filter().raw("kind = 'RETURN' AND status = 'DRAFT'", null, null),
                "id, tenant_id, client_id, parcel_id, title, status, created_at, creator_role",
                "tnt_delivery_announcements", List.of("id", "tenant_id", "client_id", "parcel_id", "title", "status",
                        "created_at", "creator_role"), "created_at DESC, id", limit, offset);
    }

    // ── counts ───────────────────────────────────────────────────────────────────────────────────────────────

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

    // ── plumbing ─────────────────────────────────────────────────────────────────────────────────────────────

    /** The code as it is stored: blanks removed, upper case; {@code null} for none. */
    static String normaliseCode(String raw) {
        return raw == null || raw.isBlank() ? null : raw.trim().toUpperCase(Locale.ROOT);
    }

    private static List<String> union(List<String> a, List<String> b) {
        List<String> all = new ArrayList<>(a);
        all.addAll(b);
        return all;
    }

    /**
     * Select list, table and column names come from the constants above, never from the request; values are bound.
     * {@code columns} are the aliases read back from each row.
     */
    private Flux<Map<String, Object>> select(Filter f, String selectList, String from, List<String> columns,
                                             String order, int limit, long offset) {
        String sql = "SELECT " + selectList + " FROM " + from + f.where() + " ORDER BY " + order + " LIMIT " + limit
                + " OFFSET " + offset;
        return f.bind(db.sql(sql)).map((row, md) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            for (String c : columns) {
                m.put(c, row.get(c));
            }
            return m;
        }).all();
    }

    private Mono<Long> count(String from, Filter f) {
        return f.bind(db.sql("SELECT COUNT(*) AS n FROM " + from + f.where()))
                .map((row, md) -> ((Number) row.get("n")).longValue()).one();
    }

    /** Optional filters; a {@code null} value adds nothing. */
    private static final class Filter {
        private final List<String> clauses = new ArrayList<>();
        private final Map<String, Object> values = new LinkedHashMap<>();

        /** {@code column = :param} when the value is present. */
        Filter eq(String column, String param, Object value) {
            if (value != null && !(value instanceof String s && s.isBlank())) {
                clauses.add(column + " = :" + param);
                values.put(param, value);
            }
            return this;
        }

        /** A fixed clause; {@code param} is bound when not {@code null}. */
        Filter raw(String clause, String param, Object value) {
            clauses.add(clause);
            if (param != null) {
                values.put(param, value);
            }
            return this;
        }

        /**
         * Case-insensitive substring search across columns ("q"). The text is bound, and {@code %}, {@code _} and
         * the escape character itself are escaped so a typed "50%" looks for those characters.
         */
        Filter search(String q, String... columns) {
            if (q == null || q.isBlank()) {
                return this;
            }
            String like = "%" + q.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%")
                    .replace("_", "\\_") + "%";
            List<String> any = new ArrayList<>();
            for (String c : columns) {
                any.add("lower(" + c + ") LIKE :q ESCAPE '\\'");
            }
            clauses.add("(" + String.join(" OR ", any) + ")");
            values.put("q", like);
            return this;
        }

        String where() {
            return clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
        }

        DatabaseClient.GenericExecuteSpec bind(DatabaseClient.GenericExecuteSpec spec) {
            for (var e : values.entrySet()) {
                spec = spec.bind(e.getKey(), e.getValue());
            }
            return spec;
        }
    }
}
