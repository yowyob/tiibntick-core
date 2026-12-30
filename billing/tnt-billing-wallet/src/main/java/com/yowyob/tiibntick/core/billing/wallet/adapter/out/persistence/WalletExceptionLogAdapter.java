package com.yowyob.tiibntick.core.billing.wallet.adapter.out.persistence;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IWalletExceptionLog;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** {@link IWalletExceptionLog} over {@code billing.wallet_exceptions}. */
@Component
public class WalletExceptionLogAdapter implements IWalletExceptionLog {

    private final DatabaseClient db;

    public WalletExceptionLogAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Void> report(Report r) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("""
                INSERT INTO billing.wallet_exceptions (id, tenant_id, type, reference, delivery_id, amount, currency, detail)
                VALUES (:id, :tenant, :type, :ref, :delivery, :amount, :currency, :detail)
                ON CONFLICT (type, reference) DO NOTHING""")
                .bind("id", UUID.randomUUID())
                .bind("type", r.type())
                .bind("ref", r.reference());
        spec = r.tenantId() == null ? spec.bindNull("tenant", UUID.class) : spec.bind("tenant", r.tenantId());
        spec = r.deliveryId() == null ? spec.bindNull("delivery", UUID.class) : spec.bind("delivery", r.deliveryId());
        spec = r.amount() == null ? spec.bindNull("amount", BigDecimal.class) : spec.bind("amount", r.amount());
        spec = r.currency() == null ? spec.bindNull("currency", String.class) : spec.bind("currency", r.currency());
        String detail = r.detail() == null ? null : r.detail().substring(0, Math.min(500, r.detail().length()));
        spec = detail == null ? spec.bindNull("detail", String.class) : spec.bind("detail", detail);
        return spec.fetch().rowsUpdated().then();
    }

    @Override
    public Mono<List<Map<String, Object>>> list(String status, int limit, long offset) {
        String where = status == null || status.isBlank() ? "" : " WHERE status = :status";
        DatabaseClient.GenericExecuteSpec spec = db.sql("SELECT * FROM billing.wallet_exceptions" + where
                + " ORDER BY created_at DESC, id LIMIT " + limit + " OFFSET " + offset);
        if (!where.isEmpty()) {
            spec = spec.bind("status", status.trim().toUpperCase());
        }
        return spec.map((row, md) -> toMap(row)).all().collectList();
    }

    @Override
    public Mono<Map<String, Object>> findOpen(UUID id) {
        return db.sql("SELECT * FROM billing.wallet_exceptions WHERE id = :id AND status = 'OPEN'")
                .bind("id", id).map((row, md) -> toMap(row)).one();
    }

    @Override
    public Mono<Map<String, Object>> resolve(UUID id, UUID admin, String note) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("""
                UPDATE billing.wallet_exceptions
                   SET status = 'RESOLVED', resolved_at = NOW(), resolved_by = :admin, resolution_note = :note
                 WHERE id = :id AND status = 'OPEN'
                RETURNING *""")
                .bind("id", id).bind("admin", admin).bind("note", note);
        return spec.map((row, md) -> toMap(row)).one();
    }

    private static Map<String, Object> toMap(io.r2dbc.spi.Readable row) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", row.get("id", UUID.class));
        m.put("tenantId", row.get("tenant_id", UUID.class));
        m.put("type", row.get("type", String.class));
        m.put("reference", row.get("reference", String.class));
        m.put("deliveryId", row.get("delivery_id", UUID.class));
        m.put("amount", row.get("amount", BigDecimal.class));
        m.put("currency", row.get("currency", String.class));
        m.put("detail", row.get("detail", String.class));
        m.put("status", row.get("status", String.class));
        var created = row.get("created_at", java.time.LocalDateTime.class);
        m.put("createdAt", created == null ? null : created.toInstant(ZoneOffset.UTC));
        var resolved = row.get("resolved_at", java.time.LocalDateTime.class);
        m.put("resolvedAt", resolved == null ? null : resolved.toInstant(ZoneOffset.UTC));
        m.put("resolvedBy", row.get("resolved_by", UUID.class));
        m.put("resolutionNote", row.get("resolution_note", String.class));
        return m;
    }
}
