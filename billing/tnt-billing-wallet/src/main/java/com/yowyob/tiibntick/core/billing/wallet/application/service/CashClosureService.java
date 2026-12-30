package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.core.auth.application.port.out.IMoneyRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.MoneyRules;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IDebtUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository.CashLine;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CashClosure;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.WalletDebt;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.CashVariancePolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The closing of the cash of a courier (D-361). What he should hand over is the sum of the amounts to remit of his
 * collected cash (cash deliveries and cash on delivery) not yet closed; {@code variance = expected − remitted}. Up to
 * the threshold (500 XAF by default) the gap is noted; a shortage beyond it opens a money case and a debt in his name
 * (recovered through the Kernel like every debt), a surplus beyond it opens a money case. Cash kept longer than the
 * remit deadline (48 h by default) is raised to the administrator, once per line, as a money case.
 */
@Slf4j
@Service
public class CashClosureService {

    public static final String CASE_VARIANCE = "CASH_VARIANCE";
    public static final String CASE_SURPLUS = "CASH_SURPLUS";
    public static final String CASE_OVERDUE = "CASH_REMIT_OVERDUE";
    static final int MAX_PAGE_SIZE = 100;
    static final int OVERDUE_BATCH = 200;

    /** What a courier should hand over now. */
    public record Expected(UUID courierActorId, BigDecimal expected, String currency, List<CashLine> lines) {
    }

    private final IMoneyBookRepository book;
    private final IDebtUseCase debts;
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
    public CashClosureService(IMoneyBookRepository book, IDebtUseCase debts, ObjectProvider<IMoneyRulesPolicy> rules) {
        this(book, debts, rules, Clock.systemUTC());
    }

    public CashClosureService(IMoneyBookRepository book, IDebtUseCase debts, ObjectProvider<IMoneyRulesPolicy> rules,
                              Clock clock) {
        this.book = book;
        this.debts = debts;
        this.rules = rules;
        this.clock = clock;
    }

    private Mono<MoneyRules> rules(UUID tenant) {
        IMoneyRulesPolicy policy = rules.getIfAvailable();
        return policy == null ? Mono.just(MoneyRules.defaults())
                : policy.rulesOf(tenant).defaultIfEmpty(MoneyRules.defaults()).onErrorReturn(MoneyRules.defaults());
    }

    private Mono<Void> report(UUID tenant, String type, String reference, UUID delivery, BigDecimal amount,
                              String currency, String detail) {
        return exceptions == null ? Mono.empty()
                : exceptions.report(tenant, type, reference, delivery, amount, currency, detail);
    }

    /** What the courier should hand over now (the lines still open). */
    public Mono<Expected> expected(UUID courierActorId) {
        return book.openCashLines(courierActorId).collectList().map(lines -> {
            BigDecimal sum = lines.stream().map(l -> l.amountToRemit() == null ? BigDecimal.ZERO : l.amountToRemit())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return new Expected(courierActorId, sum, lines.isEmpty() ? "XAF" : lines.get(0).currency(), lines);
        });
    }

    /**
     * Closes the cash of the courier: compares {@code remitted} with what he should hand over and acts on the gap.
     *
     * @param closedBy who recorded the closing (the courier himself, or the staff who counted the cash)
     */
    public Mono<CashClosure> close(UUID tenantId, UUID courierActorId, BigDecimal remitted, String note, UUID closedBy) {
        if (remitted == null || remitted.signum() < 0) {
            return Mono.error(new WalletSettlementException("CASH_REMITTED_INVALID", 400,
                    "The amount handed over is mandatory and cannot be negative"));
        }
        UUID tenant = tenantId != null ? tenantId : PlatformTenant.id();
        return expected(courierActorId).flatMap(exp -> {
            if (exp.lines().isEmpty()) {
                return Mono.<CashClosure>error(new WalletSettlementException("NOTHING_TO_CLOSE", 409,
                        "No collected cash waits to be closed for " + courierActorId));
            }
            if (exp.lines().stream().map(CashLine::currency).distinct().count() > 1) {
                return Mono.<CashClosure>error(new WalletSettlementException("MIXED_CURRENCIES", 409,
                        "The cash to close is in several currencies: close it with the administrator"));
            }
            return rules(tenant).flatMap(r -> {
                CashVariancePolicy.Outcome o = CashVariancePolicy.evaluate(exp.expected(), remitted,
                        r.cashVarianceThreshold());
                boolean raised = o.kind() == CashVariancePolicy.Kind.SHORT || o.kind() == CashVariancePolicy.Kind.SURPLUS;
                CashClosure closure = new CashClosure(UUID.randomUUID(), tenant, courierActorId, closedBy, o.expected(),
                        o.remitted(), o.variance(), exp.currency(), o.kind(),
                        raised ? CashClosure.Status.CASE_OPENED : CashClosure.Status.NOTED, exp.lines().size(), null,
                        note == null || note.isBlank() ? null : truncate(note.strip()), clock.instant());
                return book.saveClosure(closure)
                        .then(book.attachLines(closure.id(), courierActorId))
                        .then(Mono.defer(() -> follow(closure, o)));
            });
        });
    }

    /** A shortage beyond the threshold: a case and a debt; a surplus beyond it: a case. */
    private Mono<CashClosure> follow(CashClosure closure, CashVariancePolicy.Outcome o) {
        switch (o.kind()) {
            case SHORT:
                return debts.record(new IDebtUseCase.NewDebt(closure.tenantId(), WalletDebt.DebtorType.COURIER,
                                closure.courierActorId(), WalletDebt.Reason.CASH_VARIANCE,
                                WalletDebt.cashClosureReference(closure.id()), null, o.variance(), closure.currency()))
                        .map(d -> closure.withDebt(d.id()))
                        .onErrorResume(e -> {
                            log.error("CASH_VARIANCE_DEBT_NOT_RECORDED closure={} courier={} amount={} {}: {}",
                                    closure.id(), closure.courierActorId(), o.variance(), closure.currency(),
                                    e.toString());
                            return Mono.just(closure);
                        })
                        .flatMap(c -> (c.debtId() == null ? Mono.<CashClosure>empty() : book.saveClosure(c))
                                .defaultIfEmpty(c))
                        .flatMap(c -> report(c.tenantId(), CASE_VARIANCE, c.id().toString(), null, o.variance(),
                                c.currency(), "courier " + c.courierActorId() + " handed over " + o.remitted()
                                        + " instead of " + o.expected() + (c.debtId() == null ? "; debt NOT recorded"
                                        : "; debt " + c.debtId())).thenReturn(c));
            case SURPLUS:
                return report(closure.tenantId(), CASE_SURPLUS, closure.id().toString(), null, o.variance().abs(),
                        closure.currency(), "courier " + closure.courierActorId() + " handed over " + o.remitted()
                                + " instead of " + o.expected() + ": the platform owes him the difference")
                        .thenReturn(closure);
            default:
                return Mono.just(closure);
        }
    }

    public Flux<CashClosure> list(String status, int page, int size) {
        int n = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        return book.listClosures(status, n, (long) Math.max(0, page) * n);
    }

    /**
     * Raises, once per line, the cash collected for longer than the remit deadline and still not closed (D-361). Run by
     * the scheduler; the lines already raised are skipped.
     */
    public Mono<Integer> alertOverdue() {
        UUID tenant = PlatformTenant.id();
        return rules(tenant).flatMap(r -> {
            Instant now = clock.instant();
            Instant before = now.minus(Duration.ofHours(r.cashRemitDeadlineHours()));
            return book.overdueLines(before, OVERDUE_BATCH)
                    .concatMap(line -> {
                        log.error("CASH_REMIT_OVERDUE line={} {} delivery={} courier={} amount={} {} collected={} — "
                                        + "raised to the administrator", line.kind(), line.id(), line.deliveryId(),
                                line.courierActorId(), line.amountToRemit(), line.currency(), line.collectedAt());
                        return report(line.tenantId(), CASE_OVERDUE, line.kind() + ":" + line.id(), line.deliveryId(),
                                line.amountToRemit(), line.currency(), "courier " + line.courierActorId()
                                        + " holds cash collected on " + line.collectedAt() + ", not closed after "
                                        + r.cashRemitDeadlineHours() + " h")
                                .then(book.markAlerted(line.kind(), line.id(), now))
                                .thenReturn(1);
                    })
                    .reduce(0, Integer::sum);
        });
    }

    /** Journals the closing made by staff for a courier (admin route). */
    public Mono<CashClosure> closeByStaff(UUID tenantId, UUID staff, UUID courierActorId, BigDecimal remitted,
                                          String note) {
        return close(tenantId, courierActorId, remitted, note, staff)
                .flatMap(c -> journal == null ? Mono.just(c)
                        : journal.record(new IAdminActionRecorder.AdminAction(staff, "CASH_CLOSURE", "CASH_CLOSURE",
                                c.id().toString(), c.tenantId(), note == null || note.isBlank() ? "cash closure" : note,
                                closureDetails(c))).thenReturn(c));
    }

    private static Map<String, Object> closureDetails(CashClosure c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("courier", c.courierActorId().toString());
        m.put("expected", c.expected());
        m.put("remitted", c.remitted());
        m.put("variance", c.variance());
        m.put("kind", c.kind().name());
        return m;
    }

    private static String truncate(String s) {
        return s.length() <= 255 ? s : s.substring(0, 255);
    }
}
