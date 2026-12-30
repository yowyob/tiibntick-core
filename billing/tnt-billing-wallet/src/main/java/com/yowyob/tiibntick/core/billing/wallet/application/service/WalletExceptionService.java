package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IWalletExceptionLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Reports and lists the money cases left to the administrator (audit 2026-12-25, MET-006). Reporting never fails the
 * caller: the payment flow it comes from has already moved the money; a failure to write the row is logged loudly.
 */
@Service
public class WalletExceptionService {

    private static final Logger log = LoggerFactory.getLogger(WalletExceptionService.class);
    static final int MAX_PAGE_SIZE = 100;

    private final IWalletExceptionLog log_;
    private IAdminActionRecorder journal;

    public WalletExceptionService(IWalletExceptionLog log_) {
        this.log_ = log_;
    }

    @Autowired(required = false)
    public void setJournal(IAdminActionRecorder journal) {
        this.journal = journal;
    }

    private io.micrometer.core.instrument.MeterRegistry meters;

    /** Optional: counts the money cases left to the administrator, per type (BIL-006, BOOT-016). */
    @Autowired(required = false)
    public void setMeterRegistry(io.micrometer.core.instrument.MeterRegistry meters) {
        this.meters = meters;
    }

    private void count(String type, boolean stored) {
        try {
            if (meters != null) {
                io.micrometer.core.instrument.Counter.builder("tnt.wallet.exceptions.total")
                        .description("Money cases reported for manual handling")
                        .tag("type", type == null ? "UNKNOWN" : type)
                        .tag("stored", String.valueOf(stored))
                        .register(meters).increment();
            }
        } catch (RuntimeException e) {
            log.warn("WALLET_METRIC_NOT_RECORDED {}", e.toString());
        }
    }

    public Mono<Void> report(UUID tenantId, String type, String reference, UUID deliveryId, BigDecimal amount,
                             String currency, String detail) {
        return Mono.defer(() -> log_.report(new IWalletExceptionLog.Report(tenantId, type, reference, deliveryId,
                        amount, currency, detail)))
                .doOnSuccess(v -> count(type, true))
                .onErrorResume(e -> {
                    count(type, false);
                    log.error("WALLET_EXCEPTION_NOT_STORED type={} reference={} amount={} {}: {}", type, reference,
                            amount, currency, e.toString());
                    return Mono.empty();
                });
    }

    public Mono<List<Map<String, Object>>> list(String status, int page, int size) {
        int n = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        return Mono.defer(() -> log_.list(status, n, (long) Math.max(0, page) * n));
    }

    /** The administrator settled it by hand: the case is closed, the action journaled; the note is mandatory. */
    public Mono<Map<String, Object>> resolve(UUID id, UUID admin, String note) {
        if (note == null || note.isBlank()) {
            return Mono.error(new com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException(
                    "NOTE_REQUIRED", 400, "A note is required to resolve a case"));
        }
        String why = note.trim();
        // D-378: the journal line comes first and is required; when it cannot be written the case stays open (503)
        return log_.findOpen(id)
                .flatMap(open -> (journal == null ? Mono.<Void>empty()
                        : journal.recordRequired(new IAdminActionRecorder.AdminAction(admin, "WALLET_EXCEPTION_RESOLVE",
                                "WALLET_EXCEPTION", id.toString(), (UUID) open.get("tenantId"), why,
                                Map.of("type", String.valueOf(open.get("type")),
                                        "reference", String.valueOf(open.get("reference"))))))
                        .then(Mono.defer(() -> log_.resolve(id, admin, why))));
    }
}
