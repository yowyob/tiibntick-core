package com.yowyob.tiibntick.core.billing.report.application.service;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Indicators of the platform for the administration (D-384, MET-M-009): volume, failure rate and punctuality of the
 * deliveries, revenue, open debts, unpaid settlements and open money cases, over a period and, for the deliveries and
 * the invoices, for one organisation. Read-only SQL aggregates on the tenant's own rows: nothing is cached, nothing is
 * written, and every figure carries the period it was computed on.
 */
@Service
public class PlatformIndicatorsService {

    /** The period is at most one year: an indicator is a recent view, not an export. */
    static final int MAX_DAYS = 366;

    public record Money(String currency, BigDecimal amount) { }

    public record Deliveries(long created, long delivered, long failed, long cancelled, Double failureRatePercent,
                             long measuredForPunctuality, long onTime, Double punctualityPercent) { }

    public record Indicators(LocalDate from, LocalDate to, UUID organizationId, Deliveries deliveries,
                             List<Money> revenuePaid, long invoicesPaid, List<Money> openDebts, long unpaidSettlements,
                             List<Money> unpaidSettlementsAmount, long openMoneyCases, long pendingDataRequests,
                             long overdueDataRequests, String note) { }

    private final DatabaseClient db;

    public PlatformIndicatorsService(DatabaseClient db) {
        this.db = db;
    }

    /** {@code to} is inclusive. A missing bound defaults to the last 30 days; an inverted or too long period is refused. */
    public Mono<Indicators> compute(UUID tenantId, LocalDate from, LocalDate to, UUID organizationId) {
        LocalDate end = to != null ? to : LocalDate.now(ZoneOffset.UTC);
        LocalDate start = from != null ? from : end.minusDays(29);
        if (start.isAfter(end)) {
            return Mono.error(new IllegalArgumentException("from must not be after to"));
        }
        if (java.time.temporal.ChronoUnit.DAYS.between(start, end) >= MAX_DAYS) {
            return Mono.error(new IllegalArgumentException("The period is at most " + MAX_DAYS + " days"));
        }
        Instant lo = start.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant hi = end.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return Mono.zip(deliveries(tenantId, lo, hi, organizationId), revenue(tenantId, lo, hi, organizationId),
                        openDebts(tenantId), unpaid(tenantId), openCases(tenantId), dataRequests(tenantId))
                .map(t -> new Indicators(start, end, organizationId, t.getT1(), t.getT2().getT2(), t.getT2().getT1(),
                        t.getT3(), t.getT4().getT1(), t.getT4().getT2(), t.getT5(),
                        t.getT6().getT1(), t.getT6().getT2(),
                        "Open debts, unpaid settlements, open money cases and requests of persons are the current state of the tenant, "
                                + "not limited to the period or to the organisation."));
    }

    private Mono<Deliveries> deliveries(UUID tenant, Instant lo, Instant hi, UUID org) {
        String sql = "SELECT count(*) AS created, "
                + "count(*) FILTER (WHERE status = 'DELIVERED') AS delivered, "
                + "count(*) FILTER (WHERE status = 'FAILED') AS failed, "
                + "count(*) FILTER (WHERE status = 'CANCELLED') AS cancelled, "
                + "count(*) FILTER (WHERE status = 'DELIVERED' AND actual_delivery_time IS NOT NULL "
                + "     AND COALESCE(delivery_window_end, estimated_delivery_time) IS NOT NULL) AS measured, "
                + "count(*) FILTER (WHERE status = 'DELIVERED' AND actual_delivery_time IS NOT NULL "
                + "     AND actual_delivery_time <= COALESCE(delivery_window_end, estimated_delivery_time)) AS on_time "
                + "FROM tnt_deliveries WHERE tenant_id = :t AND created_at >= :lo::timestamptz AND created_at < :hi::timestamptz"
                + (org == null ? "" : " AND agency_id = :o");
        DatabaseClient.GenericExecuteSpec spec = db.sql(sql).bind("t", tenant).bind("lo", lo).bind("hi", hi);
        if (org != null) {
            spec = spec.bind("o", org);
        }
        return spec.map((r, m) -> {
            long created = n(r.get("created")), delivered = n(r.get("delivered")), failed = n(r.get("failed"));
            long measured = n(r.get("measured")), onTime = n(r.get("on_time"));
            long closed = delivered + failed;
            return new Deliveries(created, delivered, failed, n(r.get("cancelled")),
                    closed == 0 ? null : round(100.0 * failed / closed),
                    measured, onTime, measured == 0 ? null : round(100.0 * onTime / measured));
        }).one();
    }

    /** Paid invoices of the period (by payment date), with their number. */
    private Mono<reactor.util.function.Tuple2<Long, List<Money>>> revenue(UUID tenant, Instant lo, Instant hi, UUID org) {
        String sql = "SELECT net_amount_currency AS currency, sum(net_amount_amount) AS amount, count(*) AS n "
                + "FROM tnt_invoices WHERE tenant_id = :t AND status = 'PAID' AND paid_at >= :lo::timestamptz "
                + "AND paid_at < :hi::timestamptz" + (org == null ? "" : " AND issuer_org_id = :o")
                + " GROUP BY net_amount_currency ORDER BY net_amount_currency";
        DatabaseClient.GenericExecuteSpec spec = db.sql(sql).bind("t", tenant).bind("lo", lo).bind("hi", hi);
        if (org != null) {
            spec = spec.bind("o", org.toString());
        }
        return spec.map((r, m) -> Map.entry(new Money(r.get("currency", String.class), r.get("amount", BigDecimal.class)),
                        n(r.get("n")))).all().collectList()
                .map(rows -> reactor.util.function.Tuples.of(rows.stream().mapToLong(Map.Entry::getValue).sum(),
                        rows.stream().map(Map.Entry::getKey).toList()));
    }

    private Mono<List<Money>> openDebts(UUID tenant) {
        return db.sql("SELECT currency, sum(amount) AS amount FROM billing.wallet_debts WHERE tenant_id = :t "
                        + "AND status IN ('OPEN', 'COLLECTED') GROUP BY currency ORDER BY currency")
                .bind("t", tenant).map((r, m) -> new Money(r.get("currency", String.class), r.get("amount", BigDecimal.class)))
                .all().collectList();
    }

    private Mono<reactor.util.function.Tuple2<Long, List<Money>>> unpaid(UUID tenant) {
        return db.sql("SELECT currency, sum(amount) AS amount, count(*) AS n FROM billing.wallet_settlements "
                        + "WHERE tenant_id = :t AND status = 'UNPAID' GROUP BY currency ORDER BY currency")
                .bind("t", tenant)
                .map((r, m) -> Map.entry(new Money(r.get("currency", String.class), r.get("amount", BigDecimal.class)),
                        n(r.get("n")))).all().collectList()
                .map(rows -> reactor.util.function.Tuples.of(rows.stream().mapToLong(Map.Entry::getValue).sum(),
                        rows.stream().map(Map.Entry::getKey).toList()));
    }

    private Mono<Long> openCases(UUID tenant) {
        return db.sql("SELECT count(*) AS n FROM billing.wallet_exceptions WHERE tenant_id = :t AND status = 'OPEN'")
                .bind("t", tenant).map((r, m) -> n(r.get("n"))).one();
    }

    /** Requests of persons (D-375) waiting for a decision, and those past their 30-day deadline. */
    private Mono<reactor.util.function.Tuple2<Long, Long>> dataRequests(UUID tenant) {
        return db.sql("SELECT count(*) AS pending, count(*) FILTER (WHERE due_at < now()) AS overdue "
                        + "FROM tnt_actor.tnt_data_subject_requests WHERE tenant_id = :t AND status = 'PENDING'")
                .bind("t", tenant)
                .map((r, m) -> reactor.util.function.Tuples.of(n(r.get("pending")), n(r.get("overdue")))).one();
    }

    private static long n(Object o) {
        return o instanceof Number x ? x.longValue() : 0L;
    }

    private static double round(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
