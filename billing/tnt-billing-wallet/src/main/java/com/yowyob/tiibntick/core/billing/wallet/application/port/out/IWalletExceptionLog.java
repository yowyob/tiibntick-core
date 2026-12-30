package com.yowyob.tiibntick.core.billing.wallet.application.port.out;

import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The durable list of the cases where the money moved but nothing was written, or where an outcome is left to the
 * administrator (audit 2026-12-25, MET-006). One row per (type, reference): reporting twice does not duplicate.
 */
public interface IWalletExceptionLog {

    /** What is reported. {@code reference} identifies the case within its type (delivery, escrow, debt...). */
    record Report(UUID tenantId, String type, String reference, UUID deliveryId, BigDecimal amount, String currency,
                  String detail) { }

    Mono<Void> report(Report report);

    Mono<List<Map<String, Object>>> list(String status, int limit, long offset);

    /** The case when it exists and is still open; empty otherwise. Read before the decision, to journal it first (D-378). */
    Mono<Map<String, Object>> findOpen(UUID id);

    /** Marks the case resolved; empty when it does not exist or is already resolved. */
    Mono<Map<String, Object>> resolve(UUID id, UUID admin, String note);
}
