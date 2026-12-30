package com.yowyob.tiibntick.core.marketback.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.MarketRules;
import com.yowyob.tiibntick.core.auth.application.port.out.IMarketRulesPolicy;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.IEscrowUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.service.WalletExceptionService;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowMirror;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.EscrowOutcomePolicy;
import com.yowyob.tiibntick.core.dispute.application.command.CloseDisputeCommand;
import com.yowyob.tiibntick.core.dispute.application.command.OpenDisputeCommand;
import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeCommandUseCase;
import com.yowyob.tiibntick.core.dispute.domain.enums.ClaimantType;
import com.yowyob.tiibntick.core.dispute.domain.enums.ClosureType;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeCategory;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeCause;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputePriority;
import com.yowyob.tiibntick.core.dispute.domain.enums.RespondentType;
import com.yowyob.tiibntick.core.dispute.domain.model.DisputeId;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderMoneyUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.DecideRefundCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.HoldEscrowCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.RequestRefundCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.EscrowChallengeResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketOrderResponse;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketEventPublisher;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketNotificationPort;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOrderRepository;
import com.yowyob.tiibntick.core.marketback.application.security.MarketOwnership;
import com.yowyob.tiibntick.core.marketback.application.security.MarketPermission;
import com.yowyob.tiibntick.core.marketback.domain.exception.MarketDomainException;
import com.yowyob.tiibntick.core.marketback.domain.exception.MarketOrderNotFoundException;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketOrder;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketOrderId;
import com.yowyob.tiibntick.core.marketback.domain.model.Money;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderStatus;
import com.yowyob.tiibntick.core.marketback.domain.model.PaymentInfo;
import com.yowyob.tiibntick.core.marketback.domain.model.PaymentMethod;
import com.yowyob.tiibntick.core.marketback.domain.service.MarketCommissionPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The money of a Market order (D-372): the price is held by the Kernel when the quote is validated, paid to the
 * provider (minus the platform commission) when the client confirms the reception, and given back when a refund asked
 * before the delivery is accepted by the provider or granted by the administrator through the common dispute module.
 * Return and re-shipping are not built.
 *
 * <p>The Kernel movements go through the wallet's {@link IEscrowUseCase}, keyed by the order id (the escrow subject).
 * A movement the Kernel did not complete (refused, unavailable) fails the call and leaves the order as it was: every
 * step is safe to retry, the wallet applying an action once.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MarketOrderMoneyService implements IManageMarketOrderMoneyUseCase {

    /** Validity of the code the Kernel sends the client to hold the price (bounded by the Kernel challenge). */
    static final Duration INTENT_TTL = Duration.ofMinutes(15);

    private final MarketOwnership ownership;
    private final IMarketOrderRepository orders;
    private final IEscrowUseCase escrows;
    private final IMarketEventPublisher eventPublisher;
    private final IMarketNotificationPort notifications;
    private final IDisputeCommandUseCase disputes;
    private final WalletExceptionService walletExceptions;
    private final ObjectProvider<IMarketRulesPolicy> rulesPolicy;

    // ── escrow at quote validation ───────────────────────────────────────────

    @Override
    @MarketPermission(resource = "market-order", action = "create")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<EscrowChallengeResponse> prepareEscrow(UUID orderId, String tenantId) {
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireActor(o.getClientId(), tenantId).thenReturn(o))
                .flatMap(order -> {
                    if (order.getStatus() != OrderStatus.CONFIRMED) {
                        return Mono.error(new MarketDomainException(
                                "The price is secured once the order is CONFIRMED (order is " + order.getStatus() + ")."));
                    }
                    UUID tenant = UUID.fromString(tenantId);
                    return rulesOf(tenant).flatMap(rules -> {
                        Money total = order.getPricing().total();
                        MarketCommissionPolicy.Split split;
                        try {
                            split = MarketCommissionPolicy.split(order.listPrice().amount(), total.amount(),
                                    rules.commissionRate(), order.getDiscountFundedBy());
                        } catch (IllegalArgumentException e) {
                            return Mono.<EscrowChallengeResponse>error(new MarketDomainException(e.getMessage(), e));
                        }
                        var request = new IEscrowUseCase.IntentRequest(tenant, orderId, null, null,
                                PaymentIntent.Mode.ESCROW, BigDecimal.valueOf(total.amount()), total.currency(),
                                split.escrowRate(), List.of(), order.getClientId(), order.getProviderId(), INTENT_TTL);
                        return escrows.createIntent(request).flatMap(challenge -> {
                            order.escrowIntentPrepared(challenge.intent().id(), rules.commissionRate(),
                                    split.platform(), split.provider());
                            return orders.save(order).thenReturn(new EscrowChallengeResponse(orderId,
                                    challenge.intent().id(), total.amount(), total.currency(), split.platform(),
                                    split.provider(), challenge.challengeToken(), challenge.expiresInSeconds(),
                                    challenge.codePreview()));
                        });
                    });
                });
    }

    @Override
    @MarketPermission(resource = "market-order", action = "create")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> holdEscrow(UUID orderId, HoldEscrowCommand cmd, String tenantId) {
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireActor(o.getClientId(), tenantId).thenReturn(o))
                .flatMap(order -> {
                    if (order.getEscrowHeldAt() != null) {
                        return Mono.just(order); // already held: a retry changes nothing
                    }
                    if (order.getStatus() != OrderStatus.CONFIRMED || order.getEscrowIntentId() == null) {
                        return Mono.<MarketOrder>error(new MarketDomainException(
                                "Ask for the escrow code first (order is " + order.getStatus() + ")."));
                    }
                    return escrows.hold(order.getEscrowIntentId(), order.getClientId(), cmd.challengeToken(), cmd.code())
                            .flatMap(mirror -> {
                                Money total = order.getPricing().total();
                                order.markEscrowHeld(new PaymentInfo(PaymentMethod.WALLET,
                                        String.valueOf(mirror.kernelEscrowId()), LocalDateTime.now(), total, null));
                                List<Object> events = order.pullDomainEvents();
                                return orders.save(order).flatMap(saved -> eventPublisher.publishAll(events, tenantId)
                                        .then(notifications.notifyOrderPaid(tenantId, saved.getProviderId(),
                                                orderId.toString(), total.amount()))
                                        .thenReturn(saved));
                            });
                })
                .map(MarketOrderResponses::of);
    }

    // ── refund before the delivery ──────────────────────────────────────────

    @Override
    @MarketPermission(resource = "market-order", action = "create")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> requestRefund(UUID orderId, RequestRefundCommand cmd, String tenantId) {
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireActor(o.getClientId(), tenantId).thenReturn(o))
                .flatMap(order -> askRefund(order, cmd.reason(), tenantId))
                .map(MarketOrderResponses::of);
    }

    private Mono<MarketOrder> askRefund(MarketOrder order, String reason, String tenantId) {
        order.requestRefund(reason);
        return orders.save(order).flatMap(saved -> notifications
                .notifyRefundRequested(tenantId, saved.getProviderId(), saved.getId().value().toString(), reason)
                .thenReturn(saved));
    }

    @Override
    @MarketPermission(resource = "market-order", action = "manage")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> decideRefund(UUID orderId, DecideRefundCommand cmd, String tenantId) {
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireActor(o.getProviderId(), tenantId).thenReturn(o))
                .flatMap(order -> {
                    if (order.getStatus() != OrderStatus.REFUND_REQUESTED || order.getRefundDecision() != null) {
                        return Mono.<MarketOrder>error(new MarketDomainException(
                                "No undecided refund request on this order (status " + order.getStatus() + ")."));
                    }
                    return cmd.accept()
                            ? refund(order, "PROVIDER_ACCEPTED", cmd.note(), tenantId)
                            : refuse(order, cmd.note(), tenantId);
                })
                .map(MarketOrderResponses::of);
    }

    /**
     * The provider refuses: a dispute of the common module is opened when the caller may open one (the wallet then
     * freezes the escrow), and the administrator rules. A provider's role does not carry {@code dispute:create}: the
     * dispute is then not opened, the refusal stands and the administrator arbitrates from the list of refund requests
     * ({@code GET /api/v1/admin/market/orders/refund-requests}), the order being blocked from payout meanwhile.
     */
    private Mono<MarketOrder> refuse(MarketOrder order, String note, String tenantId) {
        OpenDisputeCommand dispute = new OpenDisputeCommand(
                tenantId, order.getClientId().toString(), ClaimantType.CLIENT,
                order.getProviderId().toString(), RespondentType.PLATFORM,
                DisputeCause.PAYMENT_DISPUTE, DisputeCategory.MARKET_CLAIM, DisputePriority.NORMAL,
                order.getId().value().toString(), null, null, order.getRefundReason(),
                null, null, false);
        return disputes.openDispute(dispute)
                .map(opened -> Optional.of(UUID.fromString(opened.getId().getValue())))
                .onErrorResume(e -> {
                    log.warn("Refund of order {} refused but no dispute could be opened: {}", order.getId().value(), e.toString());
                    return Mono.just(Optional.<UUID>empty());
                })
                .defaultIfEmpty(Optional.empty())
                .flatMap(opened -> {
                    order.refuseRefund(note, opened.orElse(null));
                    return orders.save(order);
                }).flatMap(saved -> notifications.notifyRefundRefused(tenantId, saved.getClientId(),
                        saved.getId().value().toString(), note).thenReturn(saved));
    }

    @Override
    @MarketPermission(resource = "market-commerce-admin", action = "manage")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> ruleRefund(UUID orderId, boolean grant, String reason, UUID adminUserId,
                                                String tenantId) {
        return ownership.requireAdmin().then(findOrError(orderId, tenantId))
                .flatMap(order -> {
                    if (order.getStatus() != OrderStatus.REFUND_REQUESTED
                            || (order.getRefundDecision() != null && !"PROVIDER_REFUSED".equals(order.getRefundDecision()))) {
                        return Mono.<MarketOrder>error(new MarketDomainException(
                                "No refund waiting for the administrator on this order (status " + order.getStatus() + ")."));
                    }
                    Mono<MarketOrder> ruled = grant
                            ? refund(order, "ADMIN_GRANTED", reason, tenantId)
                            : deny(order, reason, tenantId);
                    return ruled.flatMap(saved -> closeDispute(saved, adminUserId, reason, tenantId).thenReturn(saved));
                })
                .map(MarketOrderResponses::of);
    }

    private Mono<MarketOrder> deny(MarketOrder order, String reason, String tenantId) {
        Mono<Void> unfreeze = order.isEscrowOpen()
                ? escrows.apply(order.getId().value(), EscrowOutcomePolicy.Action.UNFREEZE, "MARKET_REFUND_DENIED").then()
                : Mono.empty();
        return unfreeze.then(Mono.defer(() -> {
            order.denyRefund("ADMIN_DENIED", reason);
            return orders.save(order);
        })).flatMap(saved -> notifications.notifyRefundDismissed(tenantId, saved.getClientId(),
                saved.getId().value().toString(), reason).thenReturn(saved));
    }

    /** The dispute is closed after the money moved; a closure that fails is logged, the ruling stands. */
    private Mono<Void> closeDispute(MarketOrder order, UUID adminUserId, String reason, String tenantId) {
        if (order.getDisputeId() == null) {
            return Mono.empty();
        }
        return disputes.closeDispute(new CloseDisputeCommand(DisputeId.of(order.getDisputeId().toString()), tenantId,
                        String.valueOf(adminUserId), ClosureType.ADMINISTRATIVE_CLOSURE, reason))
                .then()
                .onErrorResume(e -> {
                    log.warn("Market refund ruled on order {} but dispute {} was not closed: {}",
                            order.getId().value(), order.getDisputeId(), e.toString());
                    return Mono.empty();
                });
    }

    @Override
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<Void> onRefundDisputeClosed(UUID disputeId, String tenantId) {
        // withdrawn by the client or expired: the refund is not granted, the order resumes
        return orders.findByDisputeId(disputeId, tenantId)
                .filter(o -> o.getStatus() == OrderStatus.REFUND_REQUESTED)
                .flatMap(order -> deny(order, "dispute closed", tenantId))
                .then();
    }

    // ── cancellation of a paid order ────────────────────────────────────────

    /**
     * Cancelling an order that was already paid (D-372): the client's cancellation is a refund request (the provider
     * decides); the provider's is a cancellation with the price returned to the client.
     */
    @Override
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> cancelPaidOrder(UUID orderId, String reason, String tenantId) {
        return findOrError(orderId, tenantId).flatMap(order -> ownership.requireActor(order.getProviderId(), tenantId)
                .thenReturn(true).onErrorReturn(false)
                .flatMap(isProvider -> {
                    if (!isProvider) {
                        return askRefund(order, reason == null || reason.isBlank() ? "Cancelled by the client" : reason,
                                tenantId);
                    }
                    order.cancel(reason);
                    return refund(order, "CANCELLED_BY_PROVIDER", reason, tenantId);
                })).map(MarketOrderResponses::of);
    }

    // ── payout on confirmed reception ───────────────────────────────────────

    /**
     * Pays the provider the price held in the escrow, less the platform's share, when the client confirmed the
     * reception (D-383). An order paid another way (no escrow) has nothing to release. A frozen escrow is not released.
     */
    Mono<Void> releaseFunds(MarketOrder order) {
        if (!order.isEscrowOpen()) {
            return Mono.empty();
        }
        UUID id = order.getId().value();
        return escrows.find(id).flatMap(mirror -> mirror.status() == EscrowMirror.Status.FROZEN
                        ? Mono.<EscrowMirror>error(new MarketDomainException(
                                "The funds of this order are frozen by an incident or a dispute."))
                        : escrows.apply(id, EscrowOutcomePolicy.Action.RELEASE, "MARKET_RECEPTION_CONFIRMED"))
                .switchIfEmpty(Mono.error(new MarketDomainException("The escrow of this order was not found.")))
                .flatMap(mirror -> mirror.status() == EscrowMirror.Status.RELEASED
                        ? Mono.<Void>empty()
                        : Mono.<Void>error(new MarketDomainException(
                                "The Kernel did not release the escrow (status " + mirror.status() + ").")));
    }

    // ── refund execution ────────────────────────────────────────────────────

    private Mono<MarketOrder> refund(MarketOrder order, String decision, String note, String tenantId) {
        UUID id = order.getId().value();
        Money total = order.getPricing().total();
        Mono<Void> money = order.isEscrowOpen()
                ? escrows.apply(id, EscrowOutcomePolicy.Action.UNFREEZE, "MARKET_REFUND").then(Mono.defer(
                        () -> escrows.apply(id, EscrowOutcomePolicy.Action.REFUND, "MARKET_REFUND:" + decision)))
                        .switchIfEmpty(Mono.error(new MarketDomainException("The escrow of this order was not found.")))
                        .flatMap(mirror -> mirror.status() == EscrowMirror.Status.REFUNDED
                                ? Mono.<Void>empty()
                                : Mono.<Void>error(new MarketDomainException(
                                        "The Kernel did not refund the escrow (status " + mirror.status() + ").")))
                // paid another way: nothing the Core can give back by itself, the administrator does it by hand
                : walletExceptions.report(UUID.fromString(tenantId), "MARKET_REFUND_TO_PAY_BY_HAND", id.toString(), id,
                        BigDecimal.valueOf(total.amount()), total.currency(),
                        "Refund (" + decision + ") of a Market order paid outside the escrow");
        return money.then(Mono.defer(() -> {
            order.markRefunded(decision, note);
            List<Object> events = order.pullDomainEvents();
            return orders.save(order).flatMap(saved -> eventPublisher.publishAll(events, tenantId)
                    .then(notifications.notifyOrderRefunded(tenantId, saved.getClientId(), id.toString(), total.amount()))
                    .thenReturn(saved));
        }));
    }

    private Mono<MarketOrder> findOrError(UUID orderId, String tenantId) {
        return orders.findById(MarketOrderId.of(orderId), tenantId)
                .switchIfEmpty(Mono.error(new MarketOrderNotFoundException(orderId.toString())));
    }

    private Mono<MarketRules> rulesOf(UUID tenantId) {
        IMarketRulesPolicy policy = rulesPolicy.getIfAvailable();
        return policy == null ? Mono.just(MarketRules.defaults())
                : policy.rulesOf(tenantId).onErrorReturn(MarketRules.defaults()).defaultIfEmpty(MarketRules.defaults());
    }
}
