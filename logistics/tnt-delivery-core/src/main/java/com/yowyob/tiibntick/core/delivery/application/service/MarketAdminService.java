package com.yowyob.tiibntick.core.delivery.application.service;

import com.yowyob.tiibntick.core.delivery.application.port.in.MarketAdminUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.out.AdminNameDirectoryPort;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryThresholdsPort;
import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort;
import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort.ParcelFilter;
import com.yowyob.tiibntick.core.delivery.domain.exception.AnnouncementNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class MarketAdminService implements MarketAdminUseCase {

    static final int MAX_PAGE_SIZE = 100;
    /** The failed-return limit when the thresholds cannot be read (platform default). */
    static final int DEFAULT_MAX_FAILED_RETURNS = 3;

    /** Row column that holds an identifier, and the row column that receives its readable name. */
    private static final Map<String, String> NAME_COLUMNS = Map.of(
            "client_id", "client_name",
            "sender_id", "sender_name",
            "delivery_person_id", "delivery_person_name",
            "relay_hub_id", "relay_name");

    /** Actions an administrator can take on a parcel; each one is a transition of the parcel's table. */
    static final Set<String> PARCEL_ACTIONS = Set.of("order_return", "declare_lost", "declare_damaged");

    private final MarketAdminQueryPort query;
    private final DeliveryThresholdsPort thresholds;
    private AdminNameDirectoryPort names;

    public MarketAdminService(MarketAdminQueryPort query, DeliveryThresholdsPort thresholds) {
        this.query = query;
        this.thresholds = thresholds;
    }

    /** Optional: the names live above this module; without a directory the rows carry no name. */
    @Autowired(required = false)
    public void setNames(AdminNameDirectoryPort names) {
        this.names = names;
    }

    @Override
    public Mono<Page> announcements(String status, UUID tenantId, UUID clientId, String q, int page, int size) {
        String s = normalise(status);
        return Mono.zip(query.listAnnouncements(s, tenantId, clientId, text(q), clamp(size), offset(page, size))
                                .collectList().flatMap(this::withNames),
                        query.countAnnouncements(s, tenantId, clientId, text(q)))
                .map(t -> new Page(t.getT1(), t.getT2()));
    }

    @Override
    public Mono<Map<String, Object>> announcement(UUID announcementId) {
        return query.getAnnouncement(announcementId)
                .switchIfEmpty(Mono.error(new AnnouncementNotFoundException(announcementId)))
                .flatMap(row -> withNames(List.of(row)).map(l -> l.get(0)));
    }

    @Override
    public Mono<Page> deliveries(String status, UUID tenantId, UUID senderId, UUID deliveryPersonId,
                                 String trackingCode, String q, int page, int size) {
        String s = normalise(status);
        return Mono.zip(query.listDeliveries(s, tenantId, senderId, deliveryPersonId, trackingCode, text(q),
                                        clamp(size), offset(page, size)).collectList().flatMap(this::withNames),
                        query.countDeliveries(s, tenantId, senderId, deliveryPersonId, trackingCode, text(q)))
                .map(t -> new Page(t.getT1(), t.getT2()));
    }

    @Override
    public Mono<Map<String, Object>> delivery(UUID deliveryId) {
        return query.getDelivery(deliveryId).switchIfEmpty(Mono.error(new DeliveryNotFoundException(deliveryId)))
                .flatMap(row -> withNames(List.of(row)).map(l -> l.get(0)));
    }

    @Override
    public Mono<Page> parcels(ParcelFilter filter, int page, int size) {
        ParcelFilter f = new ParcelFilter(normalise(filter.status()), filter.trackingCode(), text(filter.q()),
                filter.tenantId(), filter.custodyHubId(), filter.disputed(), filter.blockedReturn());
        return Mono.zip(query.listParcels(f, clamp(size), offset(page, size)).collectList().flatMap(this::withNames),
                        query.countParcels(f))
                .map(t -> new Page(t.getT1(), t.getT2()));
    }

    @Override
    public Mono<Map<String, Object>> parcel(UUID parcelId) {
        return query.getParcel(parcelId)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Parcel not found for id: " + parcelId)))
                .flatMap(row -> withNames(List.of(row)).map(l -> l.get(0)))
                .flatMap(row -> Mono.zip(query.deliveriesOfParcel(parcelId).collectList(),
                        query.incidentsOfParcel(parcelId).collectList(),
                        query.disputesOfParcel(parcelId).collectList()).map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>(row);
                    m.put("deliveries", t.getT1());
                    m.put("incidents", t.getT2());
                    m.put("disputes", t.getT3());
                    m.put("allowed_actions", allowedActions(row));
                    return m;
                }));
    }

    @Override
    public Mono<Map<String, Object>> parcelStats() {
        return maxFailedReturns().flatMap(max -> Mono.zip(query.countParcelsByStatus(), query.countBlockedReturns(max))
                .map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("by_status", t.getT1());
                    m.put("total", t.getT1().values().stream().mapToLong(Long::longValue).sum());
                    m.put("blocked_returns", t.getT2());
                    m.put("max_failed_returns", max);
                    return m;
                }));
    }

    @Override
    public Mono<Page> supportQueue(String type, int page, int size) {
        String t = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
        int limit = clamp(size);
        long off = offset(page, size);
        return switch (t) {
            case "RETURN_BLOCKED" -> maxFailedReturns().flatMap(max -> {
                ParcelFilter f = new ParcelFilter(null, null, null, null, null, null, max);
                return Mono.zip(query.listParcels(f, limit, off).collectList().flatMap(this::withNames),
                        query.countParcels(f)).map(x -> new Page(x.getT1(), x.getT2()));
            });
            case "RETURN_GUARANTEE" -> query.returnGuaranteeQueue(limit, off).collectList()
                    .map(rows -> new Page(rows, rows.size() < limit ? off + rows.size() : off + limit + 1L));
            case "UNPUBLISHED_RETURN_DRAFT" -> query.unpublishedReturnDrafts(limit, off).collectList()
                    .flatMap(this::withNames)
                    .map(rows -> new Page(rows, rows.size() < limit ? off + rows.size() : off + limit + 1L));
            default -> Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "type must be RETURN_BLOCKED, RETURN_GUARANTEE or UNPUBLISHED_RETURN_DRAFT"));
        };
    }

    @Override
    public Mono<Map<String, Object>> stats() {
        return Mono.zip(query.countAnnouncementsByStatus(), query.countDeliveriesByStatus())
                .map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("announcementsByStatus", t.getT1());
                    m.put("announcementsTotal", t.getT1().values().stream().mapToLong(Long::longValue).sum());
                    m.put("deliveriesByStatus", t.getT2());
                    m.put("deliveriesTotal", t.getT2().values().stream().mapToLong(Long::longValue).sum());
                    return m;
                });
    }

    /**
     * What the administrator can do on this parcel, from the parcel's own table (ParcelStateMachine): losing,
     * damaging or sending a parcel back is only a ruling on its open dispute (rows P14–P16), so each action names
     * the dispute that carries it. A parcel without an open dispute offers none (its other moves are caused by its
     * deliveries).
     */
    static List<Map<String, Object>> allowedActions(Map<String, Object> parcel) {
        List<Map<String, Object>> actions = new ArrayList<>();
        Object dispute = parcel.get("open_dispute_id");
        if (dispute != null && "UNDER_DISPUTE".equals(String.valueOf(parcel.get("status")))) {
            for (String a : List.of("order_return", "declare_lost", "declare_damaged")) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("action", a);
                m.put("via", "dispute");
                m.put("dispute_id", dispute);
                actions.add(m);
            }
        }
        return actions;
    }

    /**
     * An action on a parcel. Today every transition an administrator may ask for (return to sender, lost, damaged)
     * belongs to the ruling of the parcel's open dispute, which also settles the compensation: the call is refused
     * with the dispute to rule on (409 {@code RESOLVE_THROUGH_DISPUTE}); anything else is not in the parcel's table
     * (409 {@code TRANSITION_NOT_PERMITTED}).
     */
    @Override
    public Mono<Map<String, Object>> parcelAction(UUID parcelId, String action, String reason) {
        String a = action == null ? "" : action.trim().toLowerCase(Locale.ROOT);
        if (!PARCEL_ACTIONS.contains(a)) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "action must be one of " + new java.util.TreeSet<>(PARCEL_ACTIONS)));
        }
        if (reason == null || reason.isBlank()) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "reason is required"));
        }
        return parcel(parcelId).flatMap(p -> {
            List<?> allowed = (List<?>) p.get("allowed_actions");
            if (allowed.isEmpty()) {
                return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT,
                        "TRANSITION_NOT_PERMITTED: parcel " + parcelId + " is " + p.get("status")
                                + ", its table has no such move without a dispute"));
            }
            return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT,
                    "RESOLVE_THROUGH_DISPUTE: rule on dispute " + p.get("open_dispute_id")
                            + " (POST /api/v1/disputes/{id}/close or its compensation routes)"));
        });
    }

    private Mono<Integer> maxFailedReturns() {
        return Mono.defer(() -> thresholds.forAgency(null)).map(DeliveryThresholdsPort.Thresholds::maxFailedReturns)
                .defaultIfEmpty(DEFAULT_MAX_FAILED_RETURNS).onErrorReturn(DEFAULT_MAX_FAILED_RETURNS);
    }

    /** Adds the readable names to the rows, when a directory is wired; a failure of the directory never fails a list. */
    private Mono<List<Map<String, Object>>> withNames(List<Map<String, Object>> rows) {
        if (names == null || rows.isEmpty()) {
            return Mono.just(rows);
        }
        Collection<UUID> ids = new LinkedHashSet<>();
        for (Map<String, Object> row : rows) {
            for (String column : NAME_COLUMNS.keySet()) {
                if (row.get(column) instanceof UUID id) {
                    ids.add(id);
                }
            }
        }
        if (ids.isEmpty()) {
            return Mono.just(rows);
        }
        return names.names(ids).onErrorReturn(Map.of()).map(byId -> {
            List<Map<String, Object>> out = new ArrayList<>(rows.size());
            for (Map<String, Object> row : rows) {
                Map<String, Object> m = new LinkedHashMap<>(row);
                NAME_COLUMNS.forEach((column, nameColumn) -> {
                    if (row.containsKey(column)) {
                        m.put(nameColumn, row.get(column) instanceof UUID id ? byId.get(id) : null);
                    }
                });
                out.add(m);
            }
            return out;
        });
    }

    static String text(String q) {
        return q == null || q.isBlank() ? null : q.trim();
    }

    static int clamp(int size) {
        return Math.max(1, Math.min(size, MAX_PAGE_SIZE));
    }

    static long offset(int page, int size) {
        return (long) Math.max(0, page) * clamp(size);
    }

    private static String normalise(String status) {
        return status == null || status.isBlank() ? null : status.trim().toUpperCase(Locale.ROOT);
    }
}
