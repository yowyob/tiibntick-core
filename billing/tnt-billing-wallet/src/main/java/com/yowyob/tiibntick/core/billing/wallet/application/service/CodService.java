package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility;
import com.yowyob.tiibntick.core.auth.application.port.out.IMoneyRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import com.yowyob.tiibntick.core.auth.domain.model.MoneyRules;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos.CashCollectionRequest;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos.Challenge;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos.Share;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CashCollectionMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CodCollection;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

/**
 * Cash on delivery (D-373): the sender announces the price of the goods the courier collects from the recipient at the
 * delivery. The amount is capped (200 000 XAF by default, set by the administrator) and needs a verified identity of the
 * sender, whatever the switches of the tenant. At the delivery the courier's collection is opened in the Kernel with
 * one MERCHANT share — the sender's wallet — and marked collected; the courier remits it to the sender with his code,
 * once his cash is closed ({@link CashClosureService}). Cancelled with the delivery while it is not collected.
 */
@Slf4j
@Service
public class CodService {

    public static final String SUBJECT_COD = "COD";
    public static final String CASE_NOT_COLLECTED = "COD_NOT_COLLECTED";

    private final IMoneyBookRepository book;
    private final IPaymentMirrorRepository mirrors;
    private final IKernelSettlementPort kernel;
    private final ObjectProvider<IMoneyRulesPolicy> rules;
    private final ObjectProvider<IAccountEligibility> eligibility;
    private final Clock clock;

    private WalletExceptionService exceptions;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setExceptions(WalletExceptionService exceptions) {
        this.exceptions = exceptions;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CodService(IMoneyBookRepository book, IPaymentMirrorRepository mirrors, IKernelSettlementPort kernel,
                      ObjectProvider<IMoneyRulesPolicy> rules, ObjectProvider<IAccountEligibility> eligibility) {
        this(book, mirrors, kernel, rules, eligibility, Clock.systemUTC());
    }

    public CodService(IMoneyBookRepository book, IPaymentMirrorRepository mirrors, IKernelSettlementPort kernel,
                      ObjectProvider<IMoneyRulesPolicy> rules, ObjectProvider<IAccountEligibility> eligibility,
                      Clock clock) {
        this.book = book;
        this.mirrors = mirrors;
        this.kernel = kernel;
        this.rules = rules;
        this.eligibility = eligibility;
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

    /**
     * The sender declares (or corrects, while it is not collected) the amount to collect on delivery.
     * 403 not the payer of the delivery; 403 {@code IDENTITY_REQUIRED}; 409 delivery already closed or collection
     * started; 422 amount above the ceiling; 400 amount not positive; 404 no payment for the delivery.
     */
    public Mono<CodCollection> declare(UUID deliveryId, UUID senderActorId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return Mono.error(new WalletSettlementException("COD_AMOUNT_INVALID", 400,
                    "The amount to collect on delivery must be positive"));
        }
        BigDecimal wanted = amount.setScale(0, RoundingMode.HALF_UP);
        return mirrors.findIntentByDelivery(deliveryId)
                .switchIfEmpty(Mono.error(() -> new WalletSettlementException(
                        WalletSettlementException.PAYMENT_INTENT_NOT_FOUND, 404,
                        "No payment for delivery " + deliveryId)))
                .flatMap(intent -> {
                    if (senderActorId == null || !senderActorId.equals(intent.payerActorId())) {
                        return Mono.<CodCollection>error(new WalletSettlementException("COD_FORBIDDEN", 403,
                                "Only the sender of the delivery announces a cash on delivery"));
                    }
                    if (intent.mode() == PaymentIntent.Mode.FUND) {
                        return Mono.<CodCollection>error(new WalletSettlementException("COD_NOT_ALLOWED", 409,
                                "A return paid by the fund has no cash on delivery"));
                    }
                    UUID tenant = intent.tenantId() != null ? intent.tenantId() : PlatformTenant.id();
                    return verified(senderActorId)
                            .then(rules(tenant))
                            .flatMap(r -> {
                                if (wanted.compareTo(r.codMaxAmount()) > 0) {
                                    return Mono.<CodCollection>error(new WalletSettlementException("COD_ABOVE_CEILING",
                                            422, "A cash on delivery is limited to " + r.codMaxAmount() + " "
                                            + intent.currency()));
                                }
                                return closedDelivery(deliveryId).flatMap(closed -> closed
                                        ? Mono.<CodCollection>error(new WalletSettlementException("COD_TOO_LATE", 409,
                                        "Delivery " + deliveryId + " is already closed"))
                                        : upsert(intent, tenant, wanted));
                            });
                });
    }

    private Mono<Void> verified(UUID senderActorId) {
        IAccountEligibility check = eligibility.getIfAvailable();
        return check == null ? Mono.empty() : check.requireVerifiedIdentity(senderActorId, IdentityScope.DELIVERY);
    }

    /** True once the delivery's money is settled: nothing can be collected for it any more. */
    private Mono<Boolean> closedDelivery(UUID deliveryId) {
        Mono<Boolean> escrow = mirrors.findEscrow(deliveryId, EscrowMirror.DELIVERY)
                .map(e -> e.status() == EscrowMirror.Status.RELEASED || e.status() == EscrowMirror.Status.REFUNDED)
                .defaultIfEmpty(false);
        Mono<Boolean> cash = mirrors.findCashCollection(deliveryId)
                .map(c -> c.status() == CashCollectionMirror.Status.COLLECTED
                        || c.status() == CashCollectionMirror.Status.REMITTED
                        || c.status() == CashCollectionMirror.Status.CANCELLED)
                .defaultIfEmpty(false);
        return Mono.zip(escrow, cash).map(t -> t.getT1() || t.getT2());
    }

    private Mono<CodCollection> upsert(PaymentIntent intent, UUID tenant, BigDecimal amount) {
        return book.findCod(intent.deliveryId())
                .flatMap(existing -> existing.status() != CodCollection.Status.DECLARED
                        ? Mono.<CodCollection>error(new WalletSettlementException("COD_TOO_LATE", 409,
                        "The cash on delivery of " + intent.deliveryId() + " is " + existing.status()))
                        : book.saveCod(existing.withAmount(amount, intent.courierActorId(), clock.instant()), false))
                .switchIfEmpty(Mono.defer(() -> book.saveCod(new CodCollection(UUID.randomUUID(), tenant,
                        intent.deliveryId(), intent.payerActorId(), intent.courierActorId(), amount,
                        intent.currency() == null ? "XAF" : intent.currency(), CodCollection.Status.DECLARED, null,
                        null, clock.instant(), clock.instant()), true)));
    }

    public Mono<CodCollection> find(UUID deliveryId) {
        return book.findCod(deliveryId);
    }

    public Flux<CodCollection> ofCourier(UUID courierActorId) {
        return book.codOfCourier(courierActorId);
    }

    /**
     * The delivery was done: the courier holds the cash. Opens the Kernel collection (one MERCHANT share: the sender's
     * wallet), marks it collected. Idempotent; empty without a declared amount. A failure opens a money case, never
     * fails the delivery.
     */
    public Mono<CodCollection> collected(UUID deliveryId) {
        return book.findCod(deliveryId)
                .filter(c -> c.status() == CodCollection.Status.DECLARED)
                .flatMap(cod -> mirrors.findIntentByDelivery(deliveryId).flatMap(intent -> {
                    UUID courier = intent.courierActorId() != null ? intent.courierActorId() : cod.courierActorId();
                    return kernel.walletOfOwner(cod.senderActorId())
                            .switchIfEmpty(Mono.error(() -> new WalletSettlementException(
                                    WalletSettlementException.WALLET_MISSING, 409,
                                    "The sender " + cod.senderActorId() + " has no Kernel wallet")))
                            .flatMap(senderWallet -> kernel.openCashCollection(new CashCollectionRequest(SUBJECT_COD,
                                    deliveryId, intent.courierWalletId(), cod.currency(),
                                    List.of(new Share(Share.MERCHANT, senderWallet.id(), cod.amount())))))
                            .flatMap(k -> "OPEN".equalsIgnoreCase(k.status())
                                    ? kernel.markCollected(k.id(), cod.amount()).defaultIfEmpty(k) : Mono.just(k))
                            .flatMap(k -> book.saveCod(new CodCollection(cod.id(), cod.tenantId(), deliveryId,
                                    cod.senderActorId(), courier, cod.amount(), cod.currency(),
                                    CodCollection.Status.COLLECTED, k.id(), cod.closureId(), cod.createdAt(),
                                    clock.instant()), false));
                }))
                .onErrorResume(e -> {
                    log.error("COD_NOT_COLLECTED delivery={}: {}", deliveryId, e.toString());
                    return book.findCod(deliveryId)
                            .flatMap(c -> report(c.tenantId(), CASE_NOT_COLLECTED, deliveryId.toString(), deliveryId,
                                    c.amount(), c.currency(), "cash on delivery not opened in the Kernel: " + e))
                            .then(Mono.empty());
                });
    }

    /** The delivery ended without a hand-over: a cash on delivery not yet collected is cancelled. Never fails. */
    public Mono<Void> cancelled(UUID deliveryId) {
        return book.findCod(deliveryId)
                .filter(c -> c.status() == CodCollection.Status.DECLARED)
                .flatMap(c -> book.saveCod(c.with(CodCollection.Status.CANCELLED, null, clock.instant()), false))
                .then()
                .onErrorResume(e -> {
                    log.warn("COD_CANCEL_FAILED delivery={}: {}", deliveryId, e.toString());
                    return Mono.empty();
                });
    }

    /** The courier asks the Kernel for the code that confirms the remittance to the sender (his bearer). */
    public Mono<Challenge> remitChallenge(UUID deliveryId, UUID courierActorId) {
        return remittable(deliveryId, courierActorId)
                .flatMap(c -> kernel.remitChallenge(c.kernelCollectionId()).onErrorMap(EscrowService::kernelError));
    }

    /** The courier remits the cash on delivery to the sender: REMITTED. Only after his cash is closed. */
    public Mono<CodCollection> remit(UUID deliveryId, UUID courierActorId, String token, String code) {
        return book.findCod(deliveryId)
                .filter(c -> c.status() == CodCollection.Status.REMITTED && courierActorId != null
                        && courierActorId.equals(c.courierActorId()))
                .switchIfEmpty(Mono.defer(() -> remittable(deliveryId, courierActorId)
                        .flatMap(c -> kernel.remit(c.kernelCollectionId(), token, code)
                                .onErrorMap(EscrowService::kernelError)
                                .flatMap(k -> "REMITTED".equalsIgnoreCase(k.status())
                                        ? book.saveCod(c.with(CodCollection.Status.REMITTED, null, clock.instant()),
                                        false) : Mono.just(c)))));
    }

    private Mono<CodCollection> remittable(UUID deliveryId, UUID courierActorId) {
        return book.findCod(deliveryId)
                .switchIfEmpty(Mono.error(() -> new WalletSettlementException("COD_NOT_FOUND", 404,
                        "No cash on delivery for delivery " + deliveryId)))
                .flatMap(c -> {
                    if (courierActorId == null || !courierActorId.equals(c.courierActorId())) {
                        return Mono.<CodCollection>error(new WalletSettlementException("COD_FORBIDDEN", 403,
                                "Only the courier who collected the cash remits it"));
                    }
                    if (c.status() != CodCollection.Status.COLLECTED || c.kernelCollectionId() == null) {
                        return Mono.<CodCollection>error(new WalletSettlementException("COD_NOT_REMITTABLE", 409,
                                "The cash on delivery of " + deliveryId + " is " + c.status()));
                    }
                    if (c.closureId() == null) {
                        return Mono.<CodCollection>error(new WalletSettlementException("CASH_CLOSURE_REQUIRED", 409,
                                "Close your cash first: the sender is paid after the closing"));
                    }
                    return Mono.just(c);
                });
    }
}
