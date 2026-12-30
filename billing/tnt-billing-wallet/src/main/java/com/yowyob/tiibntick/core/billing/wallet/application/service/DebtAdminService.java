package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IDebtUseCase;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.WalletDebt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/**
 * What an administrator does on a debt towards the compensation fund: name the debtor, write the debt off. Both
 * change who owes or whether money is still owed, so each one needs a written reason and leaves a line in the
 * immutable administration journal; without the journal the action is refused (audit BIL-016).
 */
@Service
public class DebtAdminService {

    private static final Logger log = LoggerFactory.getLogger(DebtAdminService.class);
    static final int MIN_REASON_LENGTH = EscrowAdminService.MIN_REASON_LENGTH;

    private final IDebtUseCase debts;
    private final ObjectProvider<IAdminActionRecorder> journal;

    public DebtAdminService(IDebtUseCase debts, ObjectProvider<IAdminActionRecorder> journal) {
        this.debts = debts;
        this.journal = journal;
    }

    public Mono<WalletDebt> assign(UUID admin, UUID debtId, UUID debtorId, String reason) {
        return guard(reason).flatMap(recorder -> debts.assign(debtId, debtorId)
                .flatMap(d -> trace(recorder, admin, "DEBT_ASSIGN", d, reason.trim(),
                        Map.of("debtorId", String.valueOf(debtorId))).thenReturn(d)));
    }

    public Mono<WalletDebt> writeOff(UUID admin, UUID debtId, String reason) {
        return guard(reason).flatMap(recorder -> debts.writeOff(debtId, reason.trim())
                .flatMap(d -> trace(recorder, admin, "DEBT_WRITE_OFF", d, reason.trim(),
                        Map.of("amount", String.valueOf(d.amount()), "currency", String.valueOf(d.currency())))
                        .thenReturn(d)));
    }

    private Mono<IAdminActionRecorder> guard(String reason) {
        if (reason == null || reason.isBlank()) {
            return Mono.error(new WalletSettlementException("ADMIN_REASON_REQUIRED", 400,
                    "A reason is mandatory to change a debt"));
        }
        if (reason.trim().length() < MIN_REASON_LENGTH) {
            return Mono.error(new WalletSettlementException("ADMIN_REASON_TOO_SHORT", 400,
                    "The reason must hold at least " + MIN_REASON_LENGTH + " characters"));
        }
        IAdminActionRecorder recorder = journal.getIfAvailable();
        if (recorder == null) {
            log.error("ADMIN_JOURNAL_UNAVAILABLE a debt change was refused, no journal is wired");
            return Mono.error(new WalletSettlementException("ADMIN_JOURNAL_UNAVAILABLE", 503,
                    "The administration journal is not available: the debt change is refused"));
        }
        return Mono.just(recorder);
    }

    private static Mono<Void> trace(IAdminActionRecorder recorder, UUID admin, String action, WalletDebt debt,
                                    String reason, Map<String, Object> details) {
        return recorder.record(new IAdminActionRecorder.AdminAction(admin, action, "DEBT", debt.id().toString(),
                null, reason, details));
    }
}
