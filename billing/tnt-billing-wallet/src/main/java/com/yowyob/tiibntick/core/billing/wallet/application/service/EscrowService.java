package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IEscrowUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.command.RecordSettlementCommand;
import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementMethod;
import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementStatus;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos.Challenge;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos.Escrow;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos.EscrowHoldRequest;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelSettlementDtos.Share;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.kernel.KernelWalletDto;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowShares;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.EscrowOutcomePolicy;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.EscrowSharesPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Escrow of a delivery price (spec §4.1, §4.2, lot L5). Shares from {@link EscrowSharesPolicy}; the platform wallet is
 * {@code tnt.payments.platform-wallet-id}. The Kernel holds the money; {@code billing.wallet_escrows} mirrors it.
 */
@Slf4j
@Service
public class EscrowService implements IEscrowUseCase {

    static final String SUBJECT_DELIVERY = "DELIVERY";
    /**
     * D-427 — the subject type the Kernel sees. {@code DELIVERY} is reserved there to the Kernel's own delivery module: an
     * escrow on that type asks {@code settlement:manage} (or {@code platform:operate}), which the payer never has, so the
     * payer's own call (the code goes to the CALLER's second factor) answered 403. TiiBnTick owns its own type.
     */
    static final String KERNEL_SUBJECT_DELIVERY = "TNT_DELIVERY";
    static final Duration DEFAULT_TTL = Duration.ofMinutes(10);

    private final IKernelSettlementPort kernel;
    private final IPaymentMirrorRepository mirrors;
    private final ISettlementUseCase settlements;
    private final UUID platformWalletId;
    private final Clock clock;

    private WalletExceptionService exceptions;
    private com.yowyob.tiibntick.core.billing.wallet.application.port.out.PlatformWalletStore chosenWallet;

    /** D-421: the wallet an administrator chose (used when no id is configured). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setChosenWallet(com.yowyob.tiibntick.core.billing.wallet.application.port.out.PlatformWalletStore chosenWallet) {
        this.chosenWallet = chosenWallet;
    }

    private com.yowyob.tiibntick.core.billing.wallet.application.port.out.WalletDirectory directory;

    /** D-427: the wallets learned from their owners' own calls (the courier's wallet is found there). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setDirectory(com.yowyob.tiibntick.core.billing.wallet.application.port.out.WalletDirectory directory) {
        this.directory = directory;
    }

    /** The configured id, else the one chosen by an administrator; empty when neither exists. */
    private Mono<UUID> platformWallet() {
        if (platformWalletId != null) {
            return Mono.just(platformWalletId);
        }
        return chosenWallet == null ? Mono.empty() : chosenWallet.find();
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setExceptions(WalletExceptionService exceptions) {
        this.exceptions = exceptions;
    }

    /** A durable trace for the administrator (audit 2026-12-25, MET-006); never fails the flow it reports on. */
    private Mono<Void> reportException(java.util.UUID tenantId, String type, String reference, java.util.UUID delivery,
                                       java.math.BigDecimal amount, String currency, String detail) {
        return exceptions == null ? Mono.empty()
                : exceptions.report(tenantId, type, reference, delivery, amount, currency, detail);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public EscrowService(IKernelSettlementPort kernel, IPaymentMirrorRepository mirrors,
                         ISettlementUseCase settlements,
                         @Value("${tnt.payments.platform-wallet-id:}") String platformWalletId) {
        this(kernel, mirrors, settlements, platformWalletId == null || platformWalletId.isBlank() ? null
                : UUID.fromString(platformWalletId.trim()), Clock.systemUTC());
    }

    public EscrowService(IKernelSettlementPort kernel, IPaymentMirrorRepository mirrors,
                         ISettlementUseCase settlements, UUID platformWalletId, Clock clock) {
        this.kernel = kernel;
        this.mirrors = mirrors;
        this.settlements = settlements;
        this.platformWalletId = platformWalletId;
        this.clock = clock;
    }

    private AgencyShareService agencyShares;

    /** Optional (D-367): the agency of the courier takes its share of the price. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAgencyShares(AgencyShareService agencyShares) {
        this.agencyShares = agencyShares;
    }

    /** Optional: tells the payer and the courier when the escrow is held, released, refunded or frozen. */
    private com.yowyob.tiibntick.core.billing.wallet.application.port.out.IEscrowNotificationPort notifications;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setNotifications(
            com.yowyob.tiibntick.core.billing.wallet.application.port.out.IEscrowNotificationPort notifications) {
        this.notifications = notifications;
    }

    /** Best effort and after the fact: a notification never fails nor delays the money operation's result. */
    private Mono<Void> announce(
            com.yowyob.tiibntick.core.billing.wallet.application.port.out.IEscrowNotificationPort.Event event,
            UUID tenantId, UUID deliveryId, UUID payer, UUID courier, java.math.BigDecimal amount, String currency) {
        if (notifications == null) {
            return Mono.empty();
        }
        return notifications.notify(event, tenantId, deliveryId, payer, courier, amount, currency)
                .onErrorResume(e -> {
                    log.warn("Escrow notification {} of delivery {} failed: {}", event, deliveryId, e.toString());
                    return Mono.empty();
                });
    }

    private Mono<EscrowMirror> afterOutcome(EscrowMirror saved) {
        Mono<Void> settle = saved.status() == EscrowMirror.Status.RELEASED
                ? recordReleased(saved).then(agencyShares == null ? Mono.<Void>empty()
                        : agencyShares.settle(saved.deliveryId(), SettlementMethod.ESCROW,
                                saved.kernelEscrowId().toString()))
                : saved.status() == EscrowMirror.Status.REFUNDED && agencyShares != null
                ? agencyShares.refunded(saved.deliveryId()) : Mono.empty();
        var event = switch (saved.status()) {
            case RELEASED -> com.yowyob.tiibntick.core.billing.wallet.application.port.out.IEscrowNotificationPort.Event.RELEASED;
            case REFUNDED -> com.yowyob.tiibntick.core.billing.wallet.application.port.out.IEscrowNotificationPort.Event.REFUNDED;
            case FROZEN -> com.yowyob.tiibntick.core.billing.wallet.application.port.out.IEscrowNotificationPort.Event.FROZEN;
            default -> null;
        };
        Mono<Void> tell = event == null || notifications == null ? Mono.empty()
                : mirrors.findIntentByDelivery(saved.deliveryId())
                        .flatMap(i -> announce(event, saved.tenantId(), saved.deliveryId(), i.payerActorId(),
                                i.courierActorId(), saved.amount(), saved.currency()))
                        .onErrorResume(e -> Mono.empty());
        return settle.then(tell).thenReturn(saved);
    }

    @Override
    public Mono<IntentChallenge> createIntent(IntentRequest r) {
        return platformWallet()
                .switchIfEmpty(Mono.error(new WalletSettlementException(WalletSettlementException.PLATFORM_WALLET_MISSING,
                        503, "No platform wallet: set tnt.payments.platform-wallet-id, or let an administrator choose"
                        + " one (POST /api/v1/admin/payments/platform-wallet)")))
                .flatMap(platform -> createIntent(r, platform));
    }

    private Mono<IntentChallenge> createIntent(IntentRequest r, UUID platformWalletId) {
        EscrowShares shares;
        try {
            shares = EscrowSharesPolicy.split(r.price(), r.platformRate(), r.merchants());
        } catch (IllegalArgumentException e) {
            return Mono.error(new WalletSettlementException(WalletSettlementException.INVALID_SPLIT, 409,
                    e.getMessage(), e));
        }
        return mirrors.findIntentByDelivery(r.deliveryId())
                .map(java.util.Optional::of)
                .defaultIfEmpty(java.util.Optional.empty())
                .flatMap(existing -> existing.isPresent() && existing.get().consumedAt() != null
                        ? Mono.<IntentChallenge>error(conflict(WalletSettlementException.PAYMENT_INTENT_INVALID,
                                "The payment of delivery " + r.deliveryId() + " was already made"))
                        : withAgencyShare(r, shares)
                        .flatMap(withAgency -> newIntent(r, withAgency, existing.map(PaymentIntent::id).orElse(null), platformWalletId)));
    }

    /** D-367: the agency of the courier takes its part, a MERCHANT share fixed now (the Kernel cannot change it later). */
    private Mono<EscrowShares> withAgencyShare(IntentRequest r, EscrowShares shares) {
        if (agencyShares == null || r.mode() == PaymentIntent.Mode.FUND) {
            return Mono.just(shares);
        }
        return agencyShares.prepare(r.tenantId(), r.deliveryId(), r.courierActorId(), shares.price(),
                        shares.platform(), r.currency())
                .map(part -> {
                    List<EscrowShares.Part> merchants = new ArrayList<>(shares.merchants());
                    merchants.add(part);
                    try {
                        return EscrowSharesPolicy.split(r.price(), r.platformRate(), merchants);
                    } catch (IllegalArgumentException e) {
                        log.warn("AGENCY_SHARE_NOT_APPLIED delivery={}: {}", r.deliveryId(), e.getMessage());
                        return shares;
                    }
                })
                .defaultIfEmpty(shares);
    }

    /** A second request for the same delivery racing the first one hits the unique delivery: a 409, not a 500 (BIL-017). */
    private Mono<PaymentIntent> saveNewIntent(PaymentIntent intent, boolean isNew) {
        Mono<PaymentIntent> saved = mirrors.saveIntent(intent, isNew);
        return isNew
                ? saved.onErrorMap(org.springframework.dao.DuplicateKeyException.class,
                        e -> conflict(WalletSettlementException.PAYMENT_INTENT_INVALID,
                                "A payment is already being prepared for delivery " + intent.deliveryId()))
                : saved;
    }

    private Mono<IntentChallenge> newIntent(IntentRequest r, EscrowShares shares, UUID reusedId, UUID platformWalletId) {
        boolean isNew = reusedId == null;
        // FUND: nothing is taken from the sender — only the courier's wallet matters (the fund pays it)
        Mono<java.util.Optional<UUID>> payerWallet = r.mode() == PaymentIntent.Mode.FUND
                ? Mono.just(java.util.Optional.empty())
                : payersWallet(r.payerActorId()).map(w -> java.util.Optional.of(w.id()));
        return Mono.zip(payerWallet, couriersWallet(r.courierActorId()))
                .flatMap(w -> {
                    Instant now = clock.instant();
                    Duration ttl = r.ttl() != null ? r.ttl() : DEFAULT_TTL;
                    PaymentIntent intent = new PaymentIntent(isNew ? UUID.randomUUID() : reusedId, r.tenantId(),
                            r.deliveryId(),
                            r.announcementId(), r.responseId(), r.mode(), shares.price(),
                            r.currency() == null ? "XAF" : r.currency(), shares, r.payerActorId(), w.getT1().orElse(null),
                            r.courierActorId(), w.getT2().id(), platformWalletId, now.plus(ttl), null, now);
                    if (r.mode() != PaymentIntent.Mode.ESCROW) {
                        return saveNewIntent(intent, isNew).map(i -> new IntentChallenge(i, null, null, null));
                    }
                    return kernel.escrowChallenge(holdRequest(intent))
                            .onErrorMap(EscrowService::kernelError)
                            .switchIfEmpty(Mono.error(() -> unavailable("The Kernel returned no escrow challenge")))
                            .flatMap(ch -> {
                                PaymentIntent bounded = ch.expiresInSeconds() == null ? intent
                                        : boundedBy(intent, now.plusSeconds(ch.expiresInSeconds()));
                                return saveNewIntent(bounded, isNew).map(i -> new IntentChallenge(i,
                                        ch.challengeToken(), ch.expiresInSeconds(), ch.codePreview()));
                            });
                });
    }

    @Override
    public Mono<PaymentIntent> confirmFunded(UUID intentId, UUID callerActorId) {
        return mirrors.findIntent(intentId)
                .switchIfEmpty(Mono.error(() -> new WalletSettlementException(
                        WalletSettlementException.PAYMENT_INTENT_NOT_FOUND, 404, "Unknown payment intent " + intentId)))
                .flatMap(intent -> {
                    if (callerActorId == null || !callerActorId.equals(intent.payerActorId())) {
                        return Mono.error(new WalletSettlementException(
                                WalletSettlementException.PAYMENT_INTENT_FORBIDDEN, 403,
                                "Only the payer confirms this payment"));
                    }
                    if (intent.mode() != PaymentIntent.Mode.FUND) {
                        return Mono.error(conflict(WalletSettlementException.PAYMENT_INTENT_INVALID,
                                "The intent " + intentId + " is not paid by the fund"));
                    }
                    if (intent.consumedAt() != null) {
                        return Mono.just(intent);
                    }
                    if (intent.expired(clock.instant())) {
                        return Mono.error(conflict(WalletSettlementException.PAYMENT_INTENT_EXPIRED,
                                "The payment intent " + intentId + " expired"));
                    }
                    return mirrors.saveIntent(intent.consume(clock.instant()), false);
                });
    }

    @Override
    public Mono<EscrowMirror> hold(UUID intentId, UUID callerActorId, String challengeToken, String code) {
        return mirrors.findIntent(intentId)
                .switchIfEmpty(Mono.error(() -> new WalletSettlementException(
                        WalletSettlementException.PAYMENT_INTENT_NOT_FOUND, 404, "Unknown payment intent " + intentId)))
                .flatMap(intent -> {
                    if (callerActorId == null || !callerActorId.equals(intent.payerActorId())) {
                        return Mono.error(new WalletSettlementException(
                                WalletSettlementException.PAYMENT_INTENT_FORBIDDEN, 403,
                                "Only the payer confirms this payment"));
                    }
                    if (intent.mode() != PaymentIntent.Mode.ESCROW) {
                        return Mono.error(conflict(WalletSettlementException.PAYMENT_INTENT_INVALID,
                                "The intent " + intentId + " is a cash payment"));
                    }
                    return mirrors.findEscrow(intent.deliveryId(), EscrowMirror.DELIVERY)
                            .switchIfEmpty(Mono.defer(() -> holdNow(intent, challengeToken, code)));
                });
    }

    private Mono<EscrowMirror> holdNow(PaymentIntent intent, String token, String code) {
        if (intent.consumedAt() != null) {
            return Mono.error(conflict(WalletSettlementException.PAYMENT_INTENT_INVALID,
                    "The payment intent " + intent.id() + " was already used"));
        }
        if (intent.expired(clock.instant())) {
            return Mono.error(conflict(WalletSettlementException.PAYMENT_INTENT_EXPIRED,
                    "The payment intent " + intent.id() + " expired"));
        }
        // idempotent resumption: an escrow the Kernel already holds for this delivery (a confirmation retried after
        // a timeout) is recorded instead of holding twice
        return kernel.findEscrow(KERNEL_SUBJECT_DELIVERY, intent.deliveryId())
                .onErrorMap(EscrowService::kernelError)
                .switchIfEmpty(Mono.defer(() -> kernel.holdEscrow(holdRequest(intent).withCode(token, code))
                        .onErrorMap(EscrowService::kernelError)
                        .switchIfEmpty(Mono.error(() -> unavailable("The Kernel returned no escrow")))))
                .flatMap(escrow -> record(intent, escrow, EscrowMirror.DELIVERY))
                .flatMap(mirror -> mirrors.saveIntent(intent.consume(clock.instant()), false).thenReturn(mirror))
                .flatMap(mirror -> announce(
                        com.yowyob.tiibntick.core.billing.wallet.application.port.out.IEscrowNotificationPort.Event.HELD,
                        intent.tenantId(), intent.deliveryId(), intent.payerActorId(), intent.courierActorId(),
                        mirror.amount(), mirror.currency()).thenReturn(mirror));
    }

    private Mono<EscrowMirror> record(PaymentIntent intent, Escrow escrow, String purpose) {
        Instant now = clock.instant();
        EscrowMirror.Status status = EscrowMirror.Status.of(escrow.status());
        EscrowMirror mirror = new EscrowMirror(UUID.randomUUID(), intent.tenantId(), intent.deliveryId(),
                purpose, escrow.id(), status != null ? status : EscrowMirror.Status.HELD,
                escrow.amount() != null ? escrow.amount() : intent.amount(), intent.currency(),
                intent.payerWalletId(), null, now, now);
        return mirrors.saveEscrow(mirror, true);
    }

    @Override
    public Mono<EscrowMirror> apply(UUID deliveryId, EscrowOutcomePolicy.Action action, String reason) {
        return applyTo(deliveryId, EscrowMirror.DELIVERY, action, reason);
    }

    // ── return guarantee (D-147, D-151, D-152) ──────────────────────────────

    public static final String SUBJECT_RETURN_GUARANTEE = "RETURN_GUARANTEE";

    @Override
    public Mono<Challenge> guaranteeChallenge(UUID intentId, UUID callerActorId) {
        return payersEscrowIntent(intentId, callerActorId)
                .flatMap(intent -> guaranteeRequest(intent)
                        .flatMap(r -> kernel.escrowChallenge(r).onErrorMap(EscrowService::kernelError))
                        .switchIfEmpty(Mono.error(() -> unavailable("The Kernel returned no guarantee challenge"))));
    }

    @Override
    public Mono<EscrowMirror> holdGuarantee(UUID intentId, UUID callerActorId, String token, String code) {
        return payersEscrowIntent(intentId, callerActorId).flatMap(intent -> mirrors
                .findEscrow(intent.deliveryId(), EscrowMirror.RETURN_GUARANTEE)
                .switchIfEmpty(Mono.defer(() -> {
                    if (intent.consumedAt() == null && intent.expired(clock.instant())) {
                        return Mono.error(conflict(WalletSettlementException.PAYMENT_INTENT_EXPIRED,
                                "The payment intent " + intent.id() + " expired"));
                    }
                    return kernel.findEscrow(SUBJECT_RETURN_GUARANTEE, intent.deliveryId())
                            .onErrorMap(EscrowService::kernelError)
                            .switchIfEmpty(Mono.defer(() -> guaranteeRequest(intent)
                                    .flatMap(r -> kernel.holdEscrow(r.withCode(token, code)))
                                    .onErrorMap(EscrowService::kernelError)
                                    .switchIfEmpty(Mono.error(() -> unavailable("The Kernel returned no guarantee")))))
                            .flatMap(escrow -> record(intent, escrow, EscrowMirror.RETURN_GUARANTEE));
                })));
    }

    @Override
    public Mono<EscrowMirror> applyGuarantee(UUID deliveryId, EscrowOutcomePolicy.Action action, String reason) {
        return applyTo(deliveryId, EscrowMirror.RETURN_GUARANTEE, action, reason);
    }

    @Override
    public Mono<EscrowMirror> findGuarantee(UUID deliveryId) {
        return mirrors.findEscrow(deliveryId, EscrowMirror.RETURN_GUARANTEE);
    }

    private Mono<PaymentIntent> payersEscrowIntent(UUID intentId, UUID callerActorId) {
        return mirrors.findIntent(intentId)
                .switchIfEmpty(Mono.error(() -> new WalletSettlementException(
                        WalletSettlementException.PAYMENT_INTENT_NOT_FOUND, 404, "Unknown payment intent " + intentId)))
                .flatMap(intent -> {
                    if (callerActorId == null || !callerActorId.equals(intent.payerActorId())) {
                        return Mono.error(new WalletSettlementException(
                                WalletSettlementException.PAYMENT_INTENT_FORBIDDEN, 403,
                                "Only the payer confirms this payment"));
                    }
                    if (intent.mode() != PaymentIntent.Mode.ESCROW) {
                        return Mono.error(conflict(WalletSettlementException.PAYMENT_INTENT_INVALID,
                                "A return guarantee goes with an escrow payment only"));
                    }
                    return Mono.just(intent);
                });
    }

    /** Same amount as the delivery (D-151), one PLATFORM share: the compensation fund wallet. */
    private Mono<EscrowHoldRequest> guaranteeRequest(PaymentIntent intent) {
        return kernel.compensationFund()
                .onErrorMap(EscrowService::kernelError)
                .switchIfEmpty(Mono.error(() -> unavailable("The Kernel compensation fund did not answer")))
                .map(fund -> new EscrowHoldRequest(SUBJECT_RETURN_GUARANTEE, intent.deliveryId(),
                        intent.payerWalletId(), intent.currency(),
                        List.of(new Share(Share.PLATFORM, fund.walletId(), intent.amount())), null, null,
                        intent.id()));
    }

    private Mono<EscrowMirror> applyTo(UUID deliveryId, String purpose, EscrowOutcomePolicy.Action action,
                                       String reason) {
        if (action == EscrowOutcomePolicy.Action.NONE) {
            return mirrors.findEscrow(deliveryId, purpose);
        }
        EscrowMirror.Status target = switch (action) {
            case RELEASE -> EscrowMirror.Status.RELEASED;
            case REFUND -> EscrowMirror.Status.REFUNDED;
            case FREEZE -> EscrowMirror.Status.FROZEN;
            case UNFREEZE, NONE -> EscrowMirror.Status.HELD;
        };
        return mirrors.findEscrow(deliveryId, purpose).flatMap(mirror -> {
            if (mirror.status() == target) {
                // a dispute taking over an incident freeze records itself as the holder (no Kernel call)
                return action == EscrowOutcomePolicy.Action.FREEZE && reason != null
                        && reason.startsWith(DISPUTE_FREEZE) && !reason.equals(mirror.reason())
                        ? mirrors.saveEscrow(mirror.with(target, reason, clock.instant()), false)
                        : Mono.just(mirror);
            }
            if (mirror.status().isFinal()) {
                log.warn("ESCROW_ALREADY_SETTLED delivery={} escrow={} status={} requested={} reason={} — left as is",
                        deliveryId, mirror.kernelEscrowId(), mirror.status(), action, reason);
                return Mono.just(mirror);
            }
            if (action == EscrowOutcomePolicy.Action.UNFREEZE && mirror.status() != EscrowMirror.Status.FROZEN) {
                return Mono.just(mirror);
            }
            UUID id = mirror.kernelEscrowId();
            Mono<Escrow> call = switch (action) {
                case RELEASE -> kernel.releaseEscrow(id);
                case REFUND -> kernel.refundEscrow(id, reason);
                case FREEZE -> kernel.freezeEscrow(id, reason);
                default -> kernel.unfreezeEscrow(id, reason);
            };
            return call.onErrorResume(WebClientResponseException.class, e -> e.getStatusCode().is4xxClientError()
                            // refused: maybe already done (a retried operation) — read the Kernel state
                            ? kernel.getEscrow(id).filter(k -> EscrowMirror.Status.of(k.status()) == target)
                                    .switchIfEmpty(Mono.error(e))
                            : Mono.error(e))
                    .onErrorMap(EscrowService::kernelError)
                    .map(k -> EscrowMirror.Status.of(k.status()))
                    .defaultIfEmpty(target)
                    .flatMap(s -> mirrors.saveEscrow(mirror.with(s != null ? s : target, reason, clock.instant()),
                            false))
                    .flatMap(saved -> EscrowMirror.DELIVERY.equals(purpose) ? afterOutcome(saved)
                            : Mono.just(saved));
        });
    }

    @Override
    public Mono<Integer> reconcileSettlements(int pageSize, int maxPages) {
        int size = Math.max(1, Math.min(pageSize, 200));
        return Flux.range(0, Math.max(1, maxPages))
                .concatMap(page -> mirrors.listEscrows(EscrowMirror.Status.RELEASED, size, (long) page * size))
                .filter(e -> EscrowMirror.DELIVERY.equals(e.purpose()))
                .concatMap(e -> settlements.find(e.tenantId(), SUBJECT_DELIVERY, e.deliveryId())
                        .hasElement()
                        .flatMap(recorded -> {
                            if (recorded) {
                                return Mono.just(0);
                            }
                            log.warn("SETTLEMENT_RECONCILED delivery={} escrow={} — released by the Kernel with no "
                                    + "settlement recorded: recording it now", e.deliveryId(), e.kernelEscrowId());
                            return recordReleased(e).thenReturn(1);
                        }))
                .reduce(0, Integer::sum);
    }

    /**
     * E4: the delivery is settled (spec §4.5: {@code wallet_settlements} is fed by the release) — PAID by ESCROW, the
     * platform levy as commission SETTLED at source; this publishes {@code payment.confirmed} and
     * {@code commission.calculated}. The Kernel already moved the money: a failure is logged, never propagated.
     */
    private Mono<Void> recordReleased(EscrowMirror escrow) {
        return mirrors.findIntentByDelivery(escrow.deliveryId())
                .flatMap(intent -> settlements.record(new RecordSettlementCommand(intent.tenantId(),
                        SUBJECT_DELIVERY, intent.deliveryId(), intent.payerActorId(), intent.courierActorId(),
                        escrow.amount(), escrow.currency(), SettlementMethod.ESCROW, SettlementStatus.PAID,
                        escrow.kernelEscrowId().toString(), rate(intent), platformShare(intent))))
                .onErrorResume(e -> {
                    log.error("PAYMENT_UNRECORDED delivery={} escrow={} — released by the Kernel but the settlement "
                            + "could not be saved: {}", escrow.deliveryId(), escrow.kernelEscrowId(), e.toString());
                    return reportException(escrow.tenantId(), "PAYMENT_UNRECORDED", escrow.deliveryId().toString(),
                            escrow.deliveryId(), escrow.amount(), escrow.currency(),
                            "Kernel escrow " + escrow.kernelEscrowId() + " released, settlement not saved: " + e)
                            .then(Mono.empty());
                })
                .then();
    }

    /** The exact platform share of the intent, {@code null} when the intent carries none (BIL-005). */
    static java.math.BigDecimal platformShare(PaymentIntent intent) {
        return intent.shares() == null ? null : intent.shares().platform();
    }

    static java.math.BigDecimal rate(PaymentIntent intent) {
        return intent.amount() == null || intent.amount().signum() == 0 || intent.shares() == null
                ? java.math.BigDecimal.ZERO
                : intent.shares().platform().divide(intent.amount(), 4, java.math.RoundingMode.HALF_UP);
    }

    @Override
    public Mono<PaymentIntent> intent(UUID intentId) {
        return mirrors.findIntent(intentId);
    }

    @Override
    public Mono<PaymentIntent> intentOfDelivery(UUID deliveryId) {
        return mirrors.findIntentByDelivery(deliveryId);
    }

    @Override
    public Mono<EscrowMirror> find(UUID deliveryId) {
        return mirrors.findEscrow(deliveryId, EscrowMirror.DELIVERY);
    }

    /**
     * D-427 — the payer is the person calling: their wallet is read with their own bearer ({@code GET /wallets/mine}),
     * never through the Kernel service account. It is remembered for the day they are the courier of a delivery.
     */
    private Mono<KernelWalletDto> payersWallet(UUID actorId) {
        if (actorId == null) {
            return Mono.error(conflict(WalletSettlementException.WALLET_MISSING, "No payer for this payment"));
        }
        return kernel.myWallet()
                .onErrorMap(EscrowService::kernelError)
                .switchIfEmpty(Mono.error(() -> conflict(WalletSettlementException.WALLET_MISSING,
                        "The payer " + actorId + " has no Kernel wallet: open it from the wallet screen first")))
                .flatMap(w -> remember(actorId, w).thenReturn(w));
    }

    /**
     * D-427 — the courier is not the caller, and the Core does not ask the Kernel service account: the wallet is the one
     * the courier's own calls taught the directory, else the Kernel is asked with the caller's bearer (a refusal means
     * "unknown"). No wallet known: 409, the courier must open their wallet.
     */
    private Mono<KernelWalletDto> couriersWallet(UUID actorId) {
        if (actorId == null) {
            return Mono.error(conflict(WalletSettlementException.WALLET_MISSING, "No courier for this payment"));
        }
        Mono<KernelWalletDto> known = directory == null ? Mono.empty()
                : directory.find(actorId)
                .map(id -> new KernelWalletDto(id, actorId, null, null, null, null, null))
                .onErrorResume(e -> Mono.empty());
        Mono<KernelWalletDto> asked = Mono.defer(() -> kernel.walletOfOwnerAsCaller(actorId))
                .onErrorResume(e -> {
                    if (e instanceof WebClientResponseException w && w.getStatusCode().is5xxServerError()) {
                        return Mono.error(kernelError(e));
                    }
                    log.warn("COURIER_WALLET_NOT_READABLE courier={}: {}", actorId, e.toString());
                    return Mono.empty();
                })
                .flatMap(w -> remember(actorId, w).thenReturn(w));
        return known.switchIfEmpty(asked)
                .switchIfEmpty(Mono.error(() -> conflict(WalletSettlementException.WALLET_MISSING,
                        "The courier " + actorId + " has no Kernel wallet known to TiiBnTick: the courier opens their"
                                + " wallet from the application, then the payment can be prepared")));
    }

    private Mono<Void> remember(UUID actorId, KernelWalletDto wallet) {
        return directory == null || wallet.id() == null ? Mono.empty()
                : directory.remember(wallet.ownerId() != null ? wallet.ownerId() : actorId, wallet.id())
                .onErrorResume(e -> {
                    log.warn("WALLET_DIRECTORY_NOT_UPDATED owner={}: {}", actorId, e.toString());
                    return Mono.empty();
                });
    }

    private static EscrowHoldRequest holdRequest(PaymentIntent i) {
        List<Share> shares = new ArrayList<>();
        if (i.shares().platform().signum() > 0) {
            shares.add(new Share(Share.PLATFORM, i.platformWalletId(), i.shares().platform()));
        }
        i.shares().merchants().forEach(m -> shares.add(new Share(Share.MERCHANT, m.walletId(), m.amount())));
        shares.add(new Share(Share.COURIER, i.courierWalletId(), i.shares().courier()));
        return new EscrowHoldRequest(KERNEL_SUBJECT_DELIVERY, i.deliveryId(), i.payerWalletId(), i.currency(), shares, null,
                null, i.id());
    }

    private static PaymentIntent boundedBy(PaymentIntent i, Instant kernelExpiry) {
        Instant expires = i.expiresAt() == null || kernelExpiry.isBefore(i.expiresAt()) ? kernelExpiry : i.expiresAt();
        return new PaymentIntent(i.id(), i.tenantId(), i.deliveryId(), i.announcementId(), i.responseId(), i.mode(),
                i.amount(), i.currency(), i.shares(), i.payerActorId(), i.payerWalletId(), i.courierActorId(),
                i.courierWalletId(), i.platformWalletId(), expires, i.consumedAt(), i.createdAt());
    }

    private static WalletSettlementException conflict(String code, String message) {
        return new WalletSettlementException(code, 409, message);
    }

    private static WalletSettlementException unavailable(String message) {
        return new WalletSettlementException(WalletSettlementException.KERNEL_UNAVAILABLE, 503, message);
    }

    private static String abbreviate(String body) {
        return body == null ? "" : body.length() <= 500 ? body : body.substring(0, 500) + "...";
    }

    static Throwable kernelError(Throwable e) {
        if (e instanceof WalletSettlementException) {
            return e;
        }
        if (e instanceof WebClientResponseException w && w.getStatusCode().is4xxClientError()) {
            // the Kernel's answer is for the logs only: it is never copied into the message the client reads (BIL-030)
            log.warn("KERNEL_PAYMENT_REFUSED status={} body={}", w.getStatusCode().value(),
                    abbreviate(w.getResponseBodyAsString()));
            return new WalletSettlementException(WalletSettlementException.KERNEL_REFUSED, 409,
                    "The Kernel refused the payment operation (HTTP " + w.getStatusCode().value() + ")", e);
        }
        log.warn("KERNEL_PAYMENT_UNAVAILABLE {}", e.toString());
        return new WalletSettlementException(WalletSettlementException.KERNEL_UNAVAILABLE, 503,
                "The Kernel payment service is unavailable", e);
    }
}
