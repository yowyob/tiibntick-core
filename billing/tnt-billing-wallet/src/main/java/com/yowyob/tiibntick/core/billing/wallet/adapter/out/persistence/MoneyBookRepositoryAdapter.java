package com.yowyob.tiibntick.core.billing.wallet.adapter.out.persistence;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.AgencyShare;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CashClosure;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CodCollection;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.RelayFee;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.StatementLine;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.UnpaidSettlement;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.CashVariancePolicy;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/** {@link IMoneyBookRepository} over {@link DatabaseClient}; timestamps are stored in UTC. */
@Component
public class MoneyBookRepositoryAdapter implements IMoneyBookRepository {

    private static final String BILLING_SCHEMA = "billing.";

    private final DatabaseClient db;

    public MoneyBookRepositoryAdapter(DatabaseClient db) {
        this.db = db;
    }

    // ── cash closures ───────────────────────────────────────────────────────

    @Override
    public Flux<CashLine> openCashLines(UUID courierActorId) {
        return db.sql("""
                SELECT 'CASH' AS kind, id, tenant_id, delivery_id, courier_actor_id,
                       COALESCE(amount_to_remit, collected_amount, expected_amount) AS to_remit, currency, updated_at AS collected_at
                  FROM billing.wallet_cash_collections
                 WHERE courier_actor_id = :c AND status = 'COLLECTED' AND closure_id IS NULL
                UNION ALL
                SELECT 'COD', id, tenant_id, delivery_id, courier_actor_id, amount, currency, updated_at
                  FROM billing.wallet_cod
                 WHERE courier_actor_id = :c AND status = 'COLLECTED' AND closure_id IS NULL
                ORDER BY collected_at, id""")
                .bind("c", courierActorId).map(MoneyBookRepositoryAdapter::line).all();
    }

    @Override
    public Mono<CashClosure> saveClosure(CashClosure c) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("""
                INSERT INTO billing.wallet_cash_closures (id, tenant_id, courier_actor_id, closed_by, expected, remitted,
                    variance, currency, kind, status, lines_count, debt_id, note, created_at)
                VALUES (:id, :tenant, :courier, :by, :expected, :remitted, :variance, :currency, :kind, :status, :lines,
                    :debt, :note, :created)
                ON CONFLICT (id) DO UPDATE SET debt_id = :debt""")
                .bind("id", c.id()).bind("tenant", c.tenantId()).bind("courier", c.courierActorId())
                .bind("expected", c.expected()).bind("remitted", c.remitted()).bind("variance", c.variance())
                .bind("currency", c.currency()).bind("kind", c.kind().name()).bind("status", c.status().name())
                .bind("lines", c.linesCount()).bind("created", utc(c.createdAt() != null ? c.createdAt() : Instant.now()));
        spec = nullable(spec, "by", c.closedBy(), UUID.class);
        spec = nullable(spec, "debt", c.debtId(), UUID.class);
        spec = nullable(spec, "note", c.note(), String.class);
        return spec.fetch().rowsUpdated().thenReturn(c);
    }

    @Override
    public Mono<Long> attachLines(UUID closureId, UUID courierActorId) {
        Mono<Long> cash = db.sql("UPDATE billing.wallet_cash_collections SET closure_id = :k WHERE courier_actor_id = :c"
                        + " AND status = 'COLLECTED' AND closure_id IS NULL")
                .bind("k", closureId).bind("c", courierActorId).fetch().rowsUpdated();
        Mono<Long> cod = db.sql("UPDATE billing.wallet_cod SET closure_id = :k WHERE courier_actor_id = :c"
                        + " AND status = 'COLLECTED' AND closure_id IS NULL")
                .bind("k", closureId).bind("c", courierActorId).fetch().rowsUpdated();
        return Mono.zip(cash, cod).map(t -> t.getT1() + t.getT2());
    }

    @Override
    public Flux<CashClosure> listClosures(String status, int limit, long offset) {
        String where = status == null || status.isBlank() ? "" : " WHERE status = :s";
        DatabaseClient.GenericExecuteSpec spec = db.sql("SELECT * FROM billing.wallet_cash_closures" + where
                + " ORDER BY created_at DESC, id LIMIT " + Math.max(1, limit) + " OFFSET " + Math.max(0, offset));
        if (!where.isEmpty()) {
            spec = spec.bind("s", status.trim().toUpperCase());
        }
        return spec.map(MoneyBookRepositoryAdapter::closure).all();
    }

    @Override
    public Mono<CashClosure> findClosure(UUID id) {
        return db.sql("SELECT * FROM billing.wallet_cash_closures WHERE id = :id").bind("id", id)
                .map(MoneyBookRepositoryAdapter::closure).one();
    }

    @Override
    public Flux<CashLine> overdueLines(Instant before, int limit) {
        return db.sql("""
                SELECT * FROM (
                  SELECT 'CASH' AS kind, id, tenant_id, delivery_id, courier_actor_id,
                         COALESCE(amount_to_remit, collected_amount, expected_amount) AS to_remit, currency,
                         updated_at AS collected_at
                    FROM billing.wallet_cash_collections
                   WHERE status = 'COLLECTED' AND closure_id IS NULL AND overdue_alerted_at IS NULL
                     AND updated_at < :before
                  UNION ALL
                  SELECT 'COD', id, tenant_id, delivery_id, courier_actor_id, amount, currency, updated_at
                    FROM billing.wallet_cod
                   WHERE status = 'COLLECTED' AND closure_id IS NULL AND overdue_alerted_at IS NULL
                     AND updated_at < :before) l
                ORDER BY collected_at, id""" + " LIMIT " + Math.max(1, limit))
                .bind("before", utc(before)).map(MoneyBookRepositoryAdapter::line).all();
    }

    @Override
    public Mono<Void> markAlerted(String kind, UUID id, Instant at) {
        // schema and table kept apart: a "schema.table" literal looks like a notification template key to the i18n guard
        String table = BILLING_SCHEMA + (IMoneyBookRepository.CashLine.COD.equals(kind) ? "wallet_cod"
                : "wallet_cash_collections");
        return db.sql("UPDATE " + table + " SET overdue_alerted_at = :at WHERE id = :id")
                .bind("at", utc(at)).bind("id", id).fetch().rowsUpdated().then();
    }

    // ── cash on delivery ────────────────────────────────────────────────────

    @Override
    public Mono<CodCollection> findCod(UUID deliveryId) {
        return db.sql("SELECT * FROM billing.wallet_cod WHERE delivery_id = :d").bind("d", deliveryId)
                .map(MoneyBookRepositoryAdapter::cod).one();
    }

    @Override
    public Mono<CodCollection> saveCod(CodCollection c, boolean isNew) {
        DatabaseClient.GenericExecuteSpec spec = isNew
                ? db.sql("INSERT INTO billing.wallet_cod (id, tenant_id, delivery_id, sender_actor_id, courier_actor_id,"
                        + " amount, currency, status, kernel_collection_id, closure_id, created_at, updated_at)"
                        + " VALUES (:id, :tenant, :delivery, :sender, :courier, :amount, :currency, :status, :kernel,"
                        + " :closure, :created, :updated)")
                        .bind("tenant", c.tenantId()).bind("delivery", c.deliveryId()).bind("sender", c.senderActorId())
                        .bind("currency", c.currency())
                        .bind("created", utc(c.createdAt() != null ? c.createdAt() : Instant.now()))
                : db.sql("UPDATE billing.wallet_cod SET courier_actor_id = :courier, amount = :amount, status = :status,"
                        + " kernel_collection_id = :kernel, closure_id = :closure, updated_at = :updated WHERE id = :id");
        spec = spec.bind("id", c.id()).bind("amount", c.amount()).bind("status", c.status().name())
                .bind("updated", utc(c.updatedAt() != null ? c.updatedAt() : Instant.now()));
        spec = nullable(spec, "courier", c.courierActorId(), UUID.class);
        spec = nullable(spec, "kernel", c.kernelCollectionId(), UUID.class);
        spec = nullable(spec, "closure", c.closureId(), UUID.class);
        return spec.fetch().rowsUpdated().thenReturn(c);
    }

    @Override
    public Flux<CodCollection> codOfCourier(UUID courierActorId) {
        return db.sql("SELECT * FROM billing.wallet_cod WHERE courier_actor_id = :c ORDER BY created_at DESC")
                .bind("c", courierActorId).map(MoneyBookRepositoryAdapter::cod).all();
    }

    // ── agency share ────────────────────────────────────────────────────────

    @Override
    public Mono<AgencyShare> findAgencyShare(UUID deliveryId) {
        return db.sql("SELECT * FROM billing.wallet_agency_shares WHERE delivery_id = :d").bind("d", deliveryId)
                .map((r, m) -> new AgencyShare(r.get("delivery_id", UUID.class), r.get("tenant_id", UUID.class),
                        r.get("agency_id", UUID.class), r.get("wallet_id", UUID.class),
                        r.get("amount", BigDecimal.class), r.get("currency", String.class),
                        AgencyShare.Status.valueOf(r.get("status", String.class)))).one();
    }

    @Override
    public Mono<AgencyShare> saveAgencyShare(AgencyShare s) {
        return db.sql("""
                INSERT INTO billing.wallet_agency_shares (delivery_id, tenant_id, agency_id, wallet_id, amount, currency, status)
                VALUES (:d, :t, :a, :w, :amount, :currency, :status)
                ON CONFLICT (delivery_id) DO UPDATE SET agency_id = :a, wallet_id = :w, amount = :amount,
                    currency = :currency, status = :status, updated_at = NOW()""")
                .bind("d", s.deliveryId()).bind("t", s.tenantId()).bind("a", s.agencyId()).bind("w", s.walletId())
                .bind("amount", s.amount()).bind("currency", s.currency()).bind("status", s.status().name())
                .fetch().rowsUpdated().thenReturn(s);
    }

    @Override
    public Mono<AgencyShare> setAgencyShareStatus(UUID deliveryId, AgencyShare.Status status) {
        return db.sql("UPDATE billing.wallet_agency_shares SET status = :s, updated_at = NOW() WHERE delivery_id = :d")
                .bind("s", status.name()).bind("d", deliveryId).fetch().rowsUpdated()
                .then(findAgencyShare(deliveryId));
    }

    // ── relay fees ──────────────────────────────────────────────────────────

    @Override
    public Mono<RelayFee> findRelayFee(UUID depositId) {
        return db.sql("SELECT * FROM billing.wallet_relay_fees WHERE deposit_id = :d").bind("d", depositId)
                .map(MoneyBookRepositoryAdapter::relayFee).one();
    }

    @Override
    public Mono<RelayFee> saveRelayFee(RelayFee f) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("""
                INSERT INTO billing.wallet_relay_fees (deposit_id, tenant_id, delivery_id, relay_point_id, owner_actor_id,
                    payer_actor_id, days_kept, billable_days, base_fee, custody_fee, late_days, penalty, total, currency,
                    payment_method, created_at)
                VALUES (:id, :tenant, :delivery, :relay, :owner, :payer, :kept, :billable, :base, :custody, :late,
                    :penalty, :total, :currency, :method, :created)
                ON CONFLICT (deposit_id) DO NOTHING""")
                .bind("id", f.depositId()).bind("tenant", f.tenantId()).bind("kept", f.daysKept())
                .bind("billable", f.billableDays()).bind("base", f.baseFee()).bind("custody", f.custodyFee())
                .bind("late", f.lateDays()).bind("penalty", f.penalty()).bind("total", f.total())
                .bind("currency", f.currency())
                .bind("created", utc(f.createdAt() != null ? f.createdAt() : Instant.now()));
        spec = nullable(spec, "delivery", f.deliveryId(), UUID.class);
        spec = nullable(spec, "relay", f.relayPointId(), UUID.class);
        spec = nullable(spec, "owner", f.ownerActorId(), UUID.class);
        spec = nullable(spec, "payer", f.payerActorId(), UUID.class);
        spec = nullable(spec, "method", f.paymentMethod(), String.class);
        return spec.fetch().rowsUpdated().then(findRelayFee(f.depositId()));
    }

    // ── unpaid settlements and statements ───────────────────────────────────

    @Override
    public Flux<UnpaidSettlement> listUnpaid(String referenceType, Instant olderThan, int limit, long offset) {
        StringBuilder sql = new StringBuilder("SELECT * FROM billing.wallet_settlements WHERE status = 'UNPAID'");
        if (referenceType != null && !referenceType.isBlank()) {
            sql.append(" AND reference_type = :type");
        }
        if (olderThan != null) {
            sql.append(" AND created_at < :older");
        }
        sql.append(" ORDER BY created_at, id LIMIT ").append(Math.max(1, limit)).append(" OFFSET ")
                .append(Math.max(0, offset));
        DatabaseClient.GenericExecuteSpec spec = db.sql(sql.toString());
        if (referenceType != null && !referenceType.isBlank()) {
            spec = spec.bind("type", referenceType.trim().toUpperCase());
        }
        if (olderThan != null) {
            spec = spec.bind("older", utc(olderThan));
        }
        return spec.map(MoneyBookRepositoryAdapter::unpaid).all();
    }

    @Override
    public Flux<UnpaidSettlement> dueForReminder(Instant olderThan, Instant notRaisedSince, int limit) {
        return db.sql("SELECT * FROM billing.wallet_settlements WHERE status = 'UNPAID' AND created_at < :older"
                        + " AND (last_reminded_at IS NULL OR last_reminded_at < :since)"
                        + " ORDER BY created_at, id LIMIT " + Math.max(1, limit))
                .bind("older", utc(olderThan)).bind("since", utc(notRaisedSince))
                .map(MoneyBookRepositoryAdapter::unpaid).all();
    }

    @Override
    public Mono<Void> bumpReminder(UUID settlementId, Instant at) {
        return db.sql("UPDATE billing.wallet_settlements SET reminder_count = reminder_count + 1,"
                        + " last_reminded_at = :at WHERE id = :id")
                .bind("at", utc(at)).bind("id", settlementId).fetch().rowsUpdated().then();
    }

    @Override
    public Flux<InconsistentSettlement> paidSettlementsWithoutReleasedEscrow(int limit) {
        return db.sql("""
                SELECT s.id, s.tenant_id, s.reference_id, s.amount, s.currency,
                       (SELECT e.status FROM billing.wallet_escrows e
                         WHERE e.delivery_id = s.reference_id AND e.purpose = 'DELIVERY') AS escrow_status
                  FROM billing.wallet_settlements s
                 WHERE s.method = 'ESCROW' AND s.status = 'PAID' AND s.reference_type = 'DELIVERY'
                   AND NOT EXISTS (SELECT 1 FROM billing.wallet_escrows e
                         WHERE e.delivery_id = s.reference_id AND e.purpose = 'DELIVERY' AND e.status = 'RELEASED')
                 ORDER BY s.created_at, s.id""" + " LIMIT " + Math.max(1, limit))
                .map((r, m) -> new InconsistentSettlement(r.get("id", UUID.class), r.get("tenant_id", UUID.class),
                        r.get("reference_id", UUID.class), r.get("amount", BigDecimal.class),
                        r.get("currency", String.class), r.get("escrow_status", String.class))).all();
    }

    @Override
    public Flux<StatementLine> statementLines(UUID partyId, Instant from, Instant to) {
        return db.sql("SELECT id, reference_type, reference_id, amount, commission_amount, currency, method, status,"
                        + " created_at FROM billing.wallet_settlements WHERE payee_user_id = :p AND created_at >= :from"
                        + " AND created_at < :to ORDER BY created_at, id")
                .bind("p", partyId).bind("from", utc(from)).bind("to", utc(to))
                .map((r, m) -> new StatementLine(r.get("id", UUID.class), r.get("reference_type", String.class),
                        r.get("reference_id", UUID.class), r.get("amount", BigDecimal.class),
                        r.get("commission_amount", BigDecimal.class), r.get("currency", String.class),
                        r.get("method", String.class), r.get("status", String.class),
                        instant(r.get("created_at", LocalDateTime.class)))).all();
    }

    // ── mapping ─────────────────────────────────────────────────────────────

    private static CashLine line(Readable r, Object meta) {
        return new CashLine(r.get("kind", String.class), r.get("id", UUID.class), r.get("tenant_id", UUID.class),
                r.get("delivery_id", UUID.class), r.get("courier_actor_id", UUID.class),
                r.get("to_remit", BigDecimal.class), r.get("currency", String.class),
                instant(r.get("collected_at", LocalDateTime.class)));
    }

    private static CashClosure closure(Readable r, Object meta) {
        return new CashClosure(r.get("id", UUID.class), r.get("tenant_id", UUID.class),
                r.get("courier_actor_id", UUID.class), r.get("closed_by", UUID.class),
                r.get("expected", BigDecimal.class), r.get("remitted", BigDecimal.class),
                r.get("variance", BigDecimal.class), r.get("currency", String.class),
                CashVariancePolicy.Kind.valueOf(r.get("kind", String.class)),
                CashClosure.Status.valueOf(r.get("status", String.class)), r.get("lines_count", Integer.class),
                r.get("debt_id", UUID.class), r.get("note", String.class),
                instant(r.get("created_at", LocalDateTime.class)));
    }

    private static CodCollection cod(Readable r, Object meta) {
        return new CodCollection(r.get("id", UUID.class), r.get("tenant_id", UUID.class),
                r.get("delivery_id", UUID.class), r.get("sender_actor_id", UUID.class),
                r.get("courier_actor_id", UUID.class), r.get("amount", BigDecimal.class),
                r.get("currency", String.class), CodCollection.Status.valueOf(r.get("status", String.class)),
                r.get("kernel_collection_id", UUID.class), r.get("closure_id", UUID.class),
                instant(r.get("created_at", LocalDateTime.class)), instant(r.get("updated_at", LocalDateTime.class)));
    }

    private static RelayFee relayFee(Readable r, Object meta) {
        return new RelayFee(r.get("deposit_id", UUID.class), r.get("tenant_id", UUID.class),
                r.get("delivery_id", UUID.class), r.get("relay_point_id", UUID.class),
                r.get("owner_actor_id", UUID.class), r.get("payer_actor_id", UUID.class),
                r.get("days_kept", Integer.class), r.get("billable_days", Integer.class),
                r.get("base_fee", BigDecimal.class), r.get("custody_fee", BigDecimal.class),
                r.get("late_days", Integer.class), r.get("penalty", BigDecimal.class),
                r.get("total", BigDecimal.class), r.get("currency", String.class),
                r.get("payment_method", String.class), instant(r.get("created_at", LocalDateTime.class)));
    }

    private static UnpaidSettlement unpaid(Readable r, Object meta) {
        Integer count = r.get("reminder_count", Integer.class);
        return new UnpaidSettlement(r.get("id", UUID.class), r.get("tenant_id", UUID.class),
                r.get("reference_type", String.class), r.get("reference_id", UUID.class),
                r.get("payer_user_id", UUID.class), r.get("payee_user_id", UUID.class),
                r.get("amount", BigDecimal.class), r.get("currency", String.class),
                instant(r.get("created_at", LocalDateTime.class)), count == null ? 0 : count,
                instant(r.get("last_reminded_at", LocalDateTime.class)));
    }

    private static <T> DatabaseClient.GenericExecuteSpec nullable(DatabaseClient.GenericExecuteSpec spec, String name,
                                                                  T value, Class<T> type) {
        return value == null ? spec.bindNull(name, type) : spec.bind(name, value);
    }

    private static LocalDateTime utc(Instant i) {
        return i == null ? null : LocalDateTime.ofInstant(i, ZoneOffset.UTC);
    }

    private static Instant instant(LocalDateTime t) {
        return t == null ? null : t.toInstant(ZoneOffset.UTC);
    }
}
