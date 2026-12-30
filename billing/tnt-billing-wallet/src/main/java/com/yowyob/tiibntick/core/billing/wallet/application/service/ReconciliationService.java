package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CashCollectionMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * The daily check of the Core's mirrors against the Kernel (D-369): escrows still held or frozen, cash collections still
 * open or collected, and the escrow settlements recorded PAID whose escrow is not released. Each gap becomes one money
 * case ({@code RECONCILIATION_*}), keyed by the object and the two statuses so that the same gap is never raised twice.
 * Recharges are not checked here: they live entirely in the Kernel (D-370). A Kernel that does not answer for one object
 * skips it; the next run retries.
 */
@Slf4j
@Service
public class ReconciliationService {

    public static final String CASE_ESCROW = "RECONCILIATION_ESCROW";
    public static final String CASE_CASH = "RECONCILIATION_CASH";
    public static final String CASE_SETTLEMENT = "RECONCILIATION_SETTLEMENT";
    static final int PAGE = 100;
    static final int MAX_PAGES = 50;

    /** What a run found. */
    public record Result(int escrowsChecked, int cashChecked, int gaps) {
    }

    private final IPaymentMirrorRepository mirrors;
    private final IKernelSettlementPort kernel;
    private final IMoneyBookRepository book;
    private final WalletExceptionService exceptions;

    public ReconciliationService(IPaymentMirrorRepository mirrors, IKernelSettlementPort kernel,
                                 IMoneyBookRepository book, WalletExceptionService exceptions) {
        this.mirrors = mirrors;
        this.kernel = kernel;
        this.book = book;
        this.exceptions = exceptions;
    }

    public Mono<Result> run() {
        return Mono.zip(escrows(), cash(), settlements()).map(t -> new Result(t.getT1()[0], t.getT2()[0],
                t.getT1()[1] + t.getT2()[1] + t.getT3()));
    }

    /** {checked, gaps} */
    private Mono<int[]> escrows() {
        return all(p -> mirrors.listEscrows(EscrowMirror.Status.HELD, PAGE, (long) p * PAGE))
                .concatWith(all(p -> mirrors.listEscrows(EscrowMirror.Status.FROZEN, PAGE, (long) p * PAGE)))
                .concatMap(this::checkEscrow)
                .reduce(new int[]{0, 0}, ReconciliationService::add);
    }

    private Mono<int[]> checkEscrow(EscrowMirror e) {
        return kernel.getEscrow(e.kernelEscrowId())
                .flatMap(k -> {
                    EscrowMirror.Status ks = EscrowMirror.Status.of(k.status());
                    boolean statusGap = ks != null && ks != e.status();
                    boolean amountGap = k.amount() != null && e.amount() != null
                            && k.amount().compareTo(e.amount()) != 0;
                    if (!statusGap && !amountGap) {
                        return Mono.just(new int[]{1, 0});
                    }
                    return report(CASE_ESCROW, e.kernelEscrowId() + ":" + e.status() + ">" + k.status()
                                    + (amountGap ? ":" + k.amount() : ""), e.tenantId(), e.deliveryId(), e.amount(),
                            e.currency(), "Core mirror " + e.status() + " " + e.amount() + ", Kernel " + k.status() + " "
                                    + k.amount()).thenReturn(new int[]{1, 1});
                })
                .onErrorResume(err -> {
                    log.warn("RECONCILIATION_SKIPPED escrow={}: {}", e.kernelEscrowId(), err.toString());
                    return Mono.just(new int[]{0, 0});
                })
                .defaultIfEmpty(new int[]{0, 0});
    }

    private Mono<int[]> cash() {
        return all(p -> mirrors.listCashCollections(CashCollectionMirror.Status.OPEN, PAGE, (long) p * PAGE))
                .concatWith(all(p -> mirrors.listCashCollections(CashCollectionMirror.Status.COLLECTED, PAGE,
                        (long) p * PAGE)))
                .concatMap(this::checkCash)
                .reduce(new int[]{0, 0}, ReconciliationService::add);
    }

    private Mono<int[]> checkCash(CashCollectionMirror c) {
        if (c.kernelCollectionId() == null) {
            return Mono.just(new int[]{0, 0});
        }
        return kernel.getCashCollection(c.kernelCollectionId())
                .flatMap(k -> {
                    CashCollectionMirror.Status ks = CashCollectionMirror.Status.of(k.status());
                    if (ks == null || ks == c.status()) {
                        return Mono.just(new int[]{1, 0});
                    }
                    return report(CASE_CASH, c.kernelCollectionId() + ":" + c.status() + ">" + k.status(),
                            c.tenantId(), c.deliveryId(), c.expectedAmount(), c.currency(),
                            "Core mirror " + c.status() + ", Kernel " + k.status()).thenReturn(new int[]{1, 1});
                })
                .onErrorResume(err -> {
                    log.warn("RECONCILIATION_SKIPPED cash={}: {}", c.kernelCollectionId(), err.toString());
                    return Mono.just(new int[]{0, 0});
                })
                .defaultIfEmpty(new int[]{0, 0});
    }

    private Mono<Integer> settlements() {
        return book.paidSettlementsWithoutReleasedEscrow(500)
                .concatMap(s -> report(CASE_SETTLEMENT, s.settlementId() + ":" + s.escrowStatus(), s.tenantId(),
                        s.deliveryId(), s.amount(), s.currency(), "settlement PAID by escrow, but the escrow of the "
                                + "delivery is " + (s.escrowStatus() == null ? "unknown" : s.escrowStatus()))
                        .thenReturn(1))
                .reduce(0, Integer::sum);
    }

    private Mono<Void> report(String type, String reference, UUID tenant, UUID delivery, BigDecimal amount,
                              String currency, String detail) {
        log.error("{} {} — {}", type, reference, detail);
        return exceptions.report(tenant, type, truncate(reference), delivery, amount, currency, detail);
    }

    private static String truncate(String s) {
        return s.length() <= 100 ? s : s.substring(0, 100);
    }

    /** Every page of a listing, until an empty one (bounded by {@link #MAX_PAGES}). */
    private static <T> Flux<T> all(java.util.function.IntFunction<Flux<T>> page) {
        return Flux.range(0, MAX_PAGES).concatMap(p -> page.apply(p).collectList()).takeWhile(l -> !l.isEmpty())
                .concatMap(Flux::fromIterable);
    }

    private static int[] add(int[] a, int[] b) {
        return new int[]{a[0] + b[0], a[1] + b[1]};
    }
}
