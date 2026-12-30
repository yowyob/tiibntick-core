package com.yowyob.tiibntick.core.billing.wallet.config;

import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import com.yowyob.tiibntick.core.billing.wallet.application.service.CashClosureService;
import com.yowyob.tiibntick.core.billing.wallet.application.service.ReconciliationService;
import com.yowyob.tiibntick.core.billing.wallet.application.service.UnpaidSettlementService;
import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * The periodic money controls of wave 4, one instance at a time (ShedLock): cash kept past the remit deadline (D-361),
 * the daily Core↔Kernel check (D-369) and the reminder of unpaid settlements (D-367, D-369). Each one raises money
 * cases for the administrator; none changes money by itself.
 */
@Component
public class MoneyFlowsScheduler {

    private static final Logger log = LoggerFactory.getLogger(MoneyFlowsScheduler.class);

    private final CashClosureService closures;
    private final ReconciliationService reconciliation;
    private final UnpaidSettlementService unpaid;

    public MoneyFlowsScheduler(CashClosureService closures, ReconciliationService reconciliation,
                               UnpaidSettlementService unpaid) {
        this.closures = closures;
        this.reconciliation = reconciliation;
        this.unpaid = unpaid;
    }

    @Scheduled(fixedDelayString = "${tnt.billing.wallet.cash-overdue-interval-ms:3600000}",
            initialDelayString = "${tnt.billing.wallet.cash-overdue-initial-delay-ms:600000}")
    @SchedulerLock(name = "wallet-cash-remit-overdue", lockAtMostFor = "PT10M", lockAtLeastFor = "PT1M")
    public void cashOverdue() {
        LockAssert.assertLocked();
        try {
            Integer raised = ReactiveListenerSupport.awaitBounded(closures.alertOverdue(), Duration.ofMinutes(8));
            if (raised != null && raised > 0) {
                log.warn("CASH_REMIT_OVERDUE raised {} line(s) to the administrator", raised);
            }
        } catch (RuntimeException e) {
            log.error("CASH_REMIT_OVERDUE check failed: {}", e.toString());
        }
    }

    @Scheduled(cron = "${tnt.billing.wallet.reconciliation-cron:0 30 3 * * *}")
    @SchedulerLock(name = "wallet-kernel-reconciliation", lockAtMostFor = "PT30M", lockAtLeastFor = "PT2M")
    public void kernelReconciliation() {
        LockAssert.assertLocked();
        try {
            ReconciliationService.Result r = ReactiveListenerSupport.awaitBounded(reconciliation.run(),
                    Duration.ofMinutes(25));
            if (r != null) {
                log.info("WALLET_RECONCILIATION checked {} escrow(s), {} cash collection(s): {} gap(s)",
                        r.escrowsChecked(), r.cashChecked(), r.gaps());
            }
        } catch (RuntimeException e) {
            log.error("WALLET_RECONCILIATION failed: {}", e.toString());
        }
    }

    @Scheduled(cron = "${tnt.billing.wallet.unpaid-reminder-cron:0 0 8 * * *}")
    @SchedulerLock(name = "wallet-unpaid-settlement-reminder", lockAtMostFor = "PT15M", lockAtLeastFor = "PT2M")
    public void unpaidReminder() {
        LockAssert.assertLocked();
        try {
            Integer n = ReactiveListenerSupport.awaitBounded(unpaid.remind(), Duration.ofMinutes(10));
            if (n != null && n > 0) {
                log.warn("SETTLEMENT_UNPAID_REMINDER raised {} settlement(s)", n);
            }
        } catch (RuntimeException e) {
            log.error("SETTLEMENT_UNPAID_REMINDER failed: {}", e.toString());
        }
    }
}
