package com.yowyob.tiibntick.core.billing.wallet.config;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IEscrowUseCase;
import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Periodic check "released by the Kernel but no settlement recorded" (audit 2026-12-25, BIL-006): the money moved,
 * the mirror write failed and was only logged; this writes it again. One instance at a time (ShedLock).
 */
@Component
public class SettlementReconciliationScheduler {

    private static final Logger log = LoggerFactory.getLogger(SettlementReconciliationScheduler.class);
    private static final Duration LIMIT = Duration.ofMinutes(5);

    private final IEscrowUseCase escrows;

    public SettlementReconciliationScheduler(IEscrowUseCase escrows) {
        this.escrows = escrows;
    }

    @Scheduled(fixedDelayString = "${tnt.billing.wallet.reconciliation-interval-ms:1800000}",
            initialDelayString = "${tnt.billing.wallet.reconciliation-initial-delay-ms:300000}")
    @SchedulerLock(name = "wallet-settlement-reconciliation", lockAtMostFor = "PT10M", lockAtLeastFor = "PT1M")
    public void reconcile() {
        LockAssert.assertLocked();
        try {
            Integer recorded = escrows.reconcileSettlements(100, 5).block(LIMIT);
            if (recorded != null && recorded > 0) {
                log.warn("SETTLEMENT_RECONCILIATION recorded {} missing settlement(s)", recorded);
            }
        } catch (RuntimeException e) {
            log.error("SETTLEMENT_RECONCILIATION failed: {}", e.toString());
        }
    }
}
