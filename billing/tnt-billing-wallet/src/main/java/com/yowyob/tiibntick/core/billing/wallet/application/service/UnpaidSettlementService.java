package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.core.auth.application.port.out.IMoneyRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.MoneyRules;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.command.RecordSettlementCommand;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.ISettlementRepository;
import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementStatus;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.UnpaidSettlement;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.WalletSettlement;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The board of unpaid settlements and their reminders (D-367, D-369): what is recorded UNPAID (a relay's custody fee,
 * a delivery paid late...), oldest first, with its age; the administrator marks one paid once settled by hand (note
 * mandatory, journaled); after {@code unpaidReminderDays} days (7 by default) each unpaid settlement is raised again
 * as a money case, then every such period while it stays unpaid.
 */
@Slf4j
@Service
public class UnpaidSettlementService {

    public static final String CASE_UNPAID = "UNPAID_SETTLEMENT";
    static final int MAX_PAGE_SIZE = 100;
    static final int REMINDER_BATCH = 200;

    /** An unpaid settlement with its age in days. */
    public record Row(UnpaidSettlement settlement, long ageDays) {
    }

    private final IMoneyBookRepository book;
    private final ISettlementRepository settlementRepository;
    private final ISettlementUseCase settlements;
    private final ObjectProvider<IMoneyRulesPolicy> rules;
    private final Clock clock;

    private WalletExceptionService exceptions;
    private IAdminActionRecorder journal;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setExceptions(WalletExceptionService exceptions) {
        this.exceptions = exceptions;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setJournal(IAdminActionRecorder journal) {
        this.journal = journal;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public UnpaidSettlementService(IMoneyBookRepository book, ISettlementRepository settlementRepository,
                                   ISettlementUseCase settlements, ObjectProvider<IMoneyRulesPolicy> rules) {
        this(book, settlementRepository, settlements, rules, Clock.systemUTC());
    }

    public UnpaidSettlementService(IMoneyBookRepository book, ISettlementRepository settlementRepository,
                                   ISettlementUseCase settlements, ObjectProvider<IMoneyRulesPolicy> rules,
                                   Clock clock) {
        this.book = book;
        this.settlementRepository = settlementRepository;
        this.settlements = settlements;
        this.rules = rules;
        this.clock = clock;
    }

    private Mono<MoneyRules> rules(UUID tenant) {
        IMoneyRulesPolicy policy = rules.getIfAvailable();
        return policy == null ? Mono.just(MoneyRules.defaults())
                : policy.rulesOf(tenant).defaultIfEmpty(MoneyRules.defaults()).onErrorReturn(MoneyRules.defaults());
    }

    /** Unpaid settlements, oldest first; {@code type} (a reference type) and {@code olderThanDays} filter. */
    public Mono<List<Row>> list(String type, Integer olderThanDays, int page, int size) {
        int n = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        Instant now = clock.instant();
        Instant older = olderThanDays == null || olderThanDays <= 0 ? null : now.minus(Duration.ofDays(olderThanDays));
        return book.listUnpaid(type, older, n, (long) Math.max(0, page) * n)
                .map(u -> new Row(u, u.createdAt() == null ? 0 : Duration.between(u.createdAt(), now).toDays()))
                .collectList();
    }

    /** The administrator settled it by hand: PAID, a note is mandatory, the action journaled. */
    public Mono<WalletSettlement> markPaid(UUID settlementId, UUID admin, String note) {
        if (note == null || note.isBlank()) {
            return Mono.error(new WalletSettlementException("NOTE_REQUIRED", 400, "A note is required"));
        }
        return settlementRepository.findById(settlementId)
                .switchIfEmpty(Mono.error(() -> new WalletSettlementException("SETTLEMENT_NOT_FOUND", 404,
                        "Unknown settlement " + settlementId)))
                .flatMap(s -> {
                    if (s.getStatus() != SettlementStatus.UNPAID) {
                        return Mono.<WalletSettlement>error(new WalletSettlementException("SETTLEMENT_NOT_UNPAID", 409,
                                "The settlement " + settlementId + " is " + s.getStatus()));
                    }
                    return settlements.record(new RecordSettlementCommand(s.getTenantId(), s.getReferenceType(),
                            s.getReferenceId(), s.getPayerUserId(), s.getPayeeUserId(), s.getAmount(), s.getCurrency(),
                            s.getMethod(), SettlementStatus.PAID, "MANUAL:" + note.strip(), s.getCommissionRate()));
                })
                .flatMap(paid -> journal == null ? Mono.just(paid)
                        : journal.record(new IAdminActionRecorder.AdminAction(admin, "SETTLEMENT_MARK_PAID",
                                "WALLET_SETTLEMENT", settlementId.toString(), paid.getTenantId(), note.strip(),
                                Map.of("referenceType", String.valueOf(paid.getReferenceType()),
                                        "referenceId", String.valueOf(paid.getReferenceId()),
                                        "amount", String.valueOf(paid.getAmount())))).thenReturn(paid));
    }

    /** Raises again the settlements unpaid for {@code unpaidReminderDays} days; returns how many were raised. */
    public Mono<Integer> remind() {
        UUID tenant = PlatformTenant.id();
        return rules(tenant).flatMap(r -> {
            Instant now = clock.instant();
            Instant limit = now.minus(Duration.ofDays(r.unpaidReminderDays()));
            return book.dueForReminder(limit, limit, REMINDER_BATCH)
                    .concatMap(u -> {
                        int round = u.reminderCount() + 1;
                        log.warn("SETTLEMENT_UNPAID_REMINDER settlement={} {} {} payee={} amount={} {} unpaid since {} "
                                        + "(reminder {})", u.id(), u.referenceType(), u.referenceId(), u.payeeUserId(),
                                u.amount(), u.currency(), u.createdAt(), round);
                        Mono<Void> report = exceptions == null ? Mono.empty()
                                : exceptions.report(u.tenantId(), CASE_UNPAID, u.id() + "#" + round, null, u.amount(),
                                u.currency(), u.referenceType() + " " + u.referenceId() + " to " + u.payeeUserId()
                                        + " unpaid since " + u.createdAt());
                        return report.then(book.bumpReminder(u.id(), now)).thenReturn(1);
                    })
                    .reduce(0, Integer::sum);
        });
    }
}
