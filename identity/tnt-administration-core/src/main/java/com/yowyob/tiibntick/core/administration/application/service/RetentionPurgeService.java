package com.yowyob.tiibntick.core.administration.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Retention of the data the Core keeps for a legal duration (D-359). Each rule deletes what is older than its duration:
 * <ul>
 *   <li>credit notes and invoices issued more than {@code tnt.retention.invoices-years} (10) years ago, credit notes first;</li>
 *   <li>identity-verification files decided more than {@code tnt.retention.kyc-years} (5) years ago;</li>
 *   <li>the proofs of delivery have their own job (7 years, frozen ones kept: {@code DeliveryProofRetentionScheduler});</li>
 *   <li>the administration journal is immutable by trigger and is never purged here: its 5 years are a minimum, its
 *       archiving is a database operation described in the deployment notes.</li>
 * </ul>
 * One line per pass in the administration journal, with the counts, under the system identity.
 */
@Service
public class RetentionPurgeService {

    private static final Logger log = LoggerFactory.getLogger(RetentionPurgeService.class);
    /** The identity written in the journal for what the platform does by itself. */
    public static final UUID SYSTEM = new UUID(0L, 0L);

    private final DatabaseClient db;
    private final IAdminActionRecorder journal;
    private final int invoiceYears;
    private final int kycYears;

    public RetentionPurgeService(DatabaseClient db, IAdminActionRecorder journal,
                                 @Value("${tnt.retention.invoices-years:10}") int invoiceYears,
                                 @Value("${tnt.retention.kyc-years:5}") int kycYears) {
        this.db = db;
        this.journal = journal;
        this.invoiceYears = Math.max(1, invoiceYears);
        this.kycYears = Math.max(1, kycYears);
    }

    /** One pass; every rule is attempted even when another failed. */
    public Mono<Map<String, Long>> purge(Instant now) {
        Instant invoiceLimit = now.minus(invoiceYears * 365L, ChronoUnit.DAYS);
        Instant kycLimit = now.minus(kycYears * 365L, ChronoUnit.DAYS);
        Map<String, Long> done = new LinkedHashMap<>();
        return Flux.just(
                        rule("creditNotes", "DELETE FROM public.tnt_credit_notes WHERE issued_at < :l", invoiceLimit),
                        // an invoice still referred to by a younger credit note is kept with it
                        rule("invoices", "DELETE FROM public.tnt_invoices i WHERE i.issued_at < :l AND NOT EXISTS "
                                + "(SELECT 1 FROM public.tnt_credit_notes c WHERE c.original_invoice_id = i.id)", invoiceLimit),
                        rule("kycSubmissions", "DELETE FROM tnt_actor.tnt_actor_kyc_submission WHERE decided_at IS NOT NULL "
                                + "AND decided_at < :l", kycLimit))
                .concatMap(m -> m)
                .doOnNext(e -> done.put(e.getKey(), e.getValue()))
                .then(Mono.defer(() -> {
                    long total = done.values().stream().filter(v -> v > 0).mapToLong(Long::longValue).sum();
                    if (total == 0) {
                        return Mono.just(done);
                    }
                    log.info("Retention purge: {}", done);
                    Map<String, Object> details = new LinkedHashMap<>(done);
                    return journal.record(new IAdminActionRecorder.AdminAction(SYSTEM, "RETENTION_PURGE", "PLATFORM",
                            "retention", null, "Scheduled purge of data past its legal retention", details)).thenReturn(done);
                }));
    }

    private Mono<Map.Entry<String, Long>> rule(String name, String sql, Instant limit) {
        return db.sql(sql).bind("l", limit.atZone(java.time.ZoneOffset.UTC).toOffsetDateTime()).fetch().rowsUpdated()
                .onErrorResume(e -> {
                    log.error("Retention rule {} failed: {}", name, e.getMessage());
                    return Mono.just(-1L);
                })
                .map(n -> Map.entry(name, n));
    }
}
