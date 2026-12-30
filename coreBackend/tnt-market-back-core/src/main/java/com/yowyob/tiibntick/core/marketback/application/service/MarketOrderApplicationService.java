package com.yowyob.tiibntick.core.marketback.application.service;

import com.yowyob.tiibntick.core.marketback.application.security.MarketOwnership;
import com.yowyob.tiibntick.core.marketback.application.security.MarketPermission;
import com.yowyob.tiibntick.core.actor.application.port.out.IKernelActorPort;
import com.yowyob.tiibntick.core.billing.invoice.application.port.in.GenerateInvoiceUseCase;
import com.yowyob.tiibntick.core.billing.invoice.application.port.in.command.GenerateInvoiceCommand;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.InvoiceLine;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.enums.LineItemType;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.command.RecordSettlementCommand;
import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementMethod;
import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementStatus;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.dispute.application.command.OpenDisputeCommand;
import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeCommandUseCase;
import com.yowyob.tiibntick.core.dispute.domain.enums.ClaimantType;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeCategory;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeCause;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputePriority;
import com.yowyob.tiibntick.core.dispute.domain.enums.RespondentType;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.PlaceMarketOrderCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.PlaceOrderFromQuoteCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.ProcessPaymentCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketOrderResponse;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketEventPublisher;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketNotificationPort;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOrderRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IQuoteRequestRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IServiceOfferRepository;
import com.yowyob.tiibntick.core.marketback.domain.exception.InvalidClientException;
import com.yowyob.tiibntick.core.marketback.domain.exception.MarketDomainException;
import com.yowyob.tiibntick.core.marketback.domain.exception.MarketOrderNotFoundException;
import com.yowyob.tiibntick.core.marketback.domain.exception.QuoteRequestNotFoundException;
import com.yowyob.tiibntick.core.marketback.domain.exception.ServiceOfferNotFoundException;
import com.yowyob.tiibntick.core.marketback.domain.model.Address;
import com.yowyob.tiibntick.core.marketback.domain.model.DeliveryRequest;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketOrder;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketOrderId;
import com.yowyob.tiibntick.core.marketback.domain.model.Money;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderPricing;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderStatus;
import com.yowyob.tiibntick.core.marketback.domain.model.ParcelSpec;
import com.yowyob.tiibntick.core.marketback.domain.model.PaymentInfo;
import com.yowyob.tiibntick.core.marketback.domain.model.QuoteRequest;
import com.yowyob.tiibntick.core.marketback.domain.model.QuoteRequestId;
import com.yowyob.tiibntick.core.marketback.domain.model.QuoteResponse;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceOffer;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceOfferId;
import com.yowyob.tiibntick.core.sales.application.port.in.CreateTntOrderLineCommand;
import com.yowyob.tiibntick.core.sales.application.port.in.CreateTntSalesOrderCommand;
import com.yowyob.tiibntick.core.sales.application.port.in.CreateTntSalesOrderUseCase;
import com.yowyob.tiibntick.core.sales.domain.model.OrderPriority;
import com.yowyob.tiibntick.core.sales.domain.model.TntAddress;
import com.yowyob.tiibntick.core.tp.application.port.in.command.EarnLoyaltyPointsCommand;
import com.yowyob.tiibntick.core.tp.application.service.LoyaltyService;
import com.yowyob.tiibntick.core.tp.application.service.TntClientProfileService;
import com.yowyob.tiibntick.core.auth.application.port.out.IMarketRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.MarketRules;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.ConfirmReceptionCommand;
import org.springframework.beans.factory.ObjectProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Application service — manages the full MarketOrder lifecycle.
 * Covers: placement, payment, dispatch, tracking, completion and cancellation.
 *
 * <p>Mechanical port of the standalone tiibntick-market-backend's
 * {@code MarketOrderService}, adapted to this module's already-ported
 * {@code marketback} domain/port vocabulary (Money.amount() replacing the
 * old app's raw longs, MarketOrder's internal {@code pullDomainEvents()}
 * replacing manually-constructed event objects).</p>
 *
 * <p>Cross-module wiring (all same-JVM Spring bean injection, no HTTP):</p>
 * <ul>
 *   <li>tnt-actor-core — validates {@code clientId} against the Kernel on {@link #placeOrder}.</li>
 *   <li>tnt-tp-core — awards loyalty points and increments the delivery counter on {@link #completeOrder}
 *       (best-effort enrichment, via the concrete {@code @Service} classes since the tp-core inbound
 *       ports are package-private).</li>
 *   <li>tnt-delivery-core — best-effort status cross-check on {@link #dispatchOrder} (soft consistency
 *       check only; the Kafka-driven {@code MarketKafkaConsumer} remains the source of truth for
 *       status transitions).</li>
 *   <li>tnt-dispute-core — opens a {@code MARKET_CLAIM} dispute on {@link #cancelOrder} when the order
 *       had already progressed past placement (money/logistics commitment already made).</li>
 *   <li>tnt-realtime-core — TODO(market-migration): no natural touchpoint. {@code LiveETAUpdate} needs
 *       real GPS/ETA data that {@code MarketOrder} does not carry; fabricating placeholder coordinates
 *       would be worse than not wiring this integration at all. See {@link #markInTransit}.</li>
 *   <li>tnt-sales-core — records a formal {@code TntSalesOrder} on {@link #completeOrder} (best-effort).</li>
 *   <li>tnt-billing-invoice — generates an {@code Invoice} on {@link #confirmOrder} (best-effort).</li>
 *   <li>tnt-billing-wallet — real wallet debit/commission-credit on {@link #processPayment}
 *       (business-critical, see the reasoning documented on that method).</li>
 * </ul>
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MarketOrderApplicationService implements IManageMarketOrderUseCase {

    /** Default country code used when a market Address has none (module has no country field wired yet). */
    private static final String DEFAULT_COUNTRY_CODE = "CM";

    /** Flat loyalty-point award per completed market order (placeholder formula — no tiered rule yet). */
    private static final int LOYALTY_POINTS_PER_COMPLETED_ORDER = 10;

    private final MarketOwnership ownership;
    private final IMarketOrderRepository orderRepository;
    private final IServiceOfferRepository offerRepository;
    private final com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository listingRepository;
    private final IQuoteRequestRepository quoteRepository;
    private final IMarketEventPublisher eventPublisher;
    private final IMarketNotificationPort notificationPort;

    // ── Cross-module ports (wired 2026-07-11, see class javadoc) ──────────────
    private final IKernelActorPort actorPort;
    private final TntClientProfileService clientProfileService;
    private final LoyaltyService loyaltyService;
    private final DeliveryQueryUseCase deliveryQueryUseCase;
    private final IDisputeCommandUseCase disputeCommandUseCase;
    private final CreateTntSalesOrderUseCase salesOrderUseCase;
    private final GenerateInvoiceUseCase invoiceUseCase;
    private final ISettlementUseCase settlements;

    // ── Money, promo codes and rules (D-372, D-383, D-360) ──
    private final MarketOrderMoneyService money;
    private final MarketPromoService promos;
    private final ObjectProvider<IMarketRulesPolicy> rulesPolicy;

    @Override
    @MarketPermission(resource = "market-order", action = "create")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> placeOrder(PlaceMarketOrderCommand cmd) {
        log.debug("Placing MarketOrder for client={} offer={} tenant={}", cmd.clientId(), cmd.offerId(), cmd.tenantId());
        // audit 2026-12-25 (LMA-002): the order is placed by the client, or for them by someone who acts for them
        return ownership.requireActor(cmd.clientId(), cmd.tenantId())
                .then(actorPort.exists(cmd.clientId()))
                .flatMap(exists -> {
                    if (!Boolean.TRUE.equals(exists)) {
                        return Mono.<MarketOrder>error(new InvalidClientException(cmd.clientId().toString()));
                    }
                    return offerRepository.findById(ServiceOfferId.of(cmd.offerId()))
                            .switchIfEmpty(Mono.error(new ServiceOfferNotFoundException(cmd.offerId().toString())))
                            // the offer is one of the order's tenant (through its listing), and that listing is published
                            // (audit 2026-12-25, LMA-007)
                            .flatMap(o -> listingRepository.findById(o.getListingId(), cmd.tenantId())
                                    .switchIfEmpty(Mono.error(new ServiceOfferNotFoundException(cmd.offerId().toString())))
                                    .flatMap(listing -> listing.getStatus() == com.yowyob.tiibntick.core.marketback.domain.model.ListingStatus.PUBLISHED
                                            ? Mono.just(o)
                                            : Mono.<ServiceOffer>error(new MarketDomainException(
                                                    "This provider's listing is not published: orders are closed."))))
                            .flatMap(offer -> {
                                ParcelSpec parcel = new ParcelSpec(cmd.parcelDescription(), cmd.weightKg(),
                                        cmd.lengthCm(), cmd.widthCm(), cmd.heightCm(), cmd.valueXaf(),
                                        cmd.fragile(), cmd.perishable(), cmd.requiresInsurance(), cmd.quantity());
                                Address pickup = new Address(cmd.pickupStreet(), cmd.pickupDistrict(), cmd.pickupCity(),
                                        null, null, cmd.pickupLat(), cmd.pickupLng(), null);
                                Address delivery = new Address(cmd.deliveryStreet(), cmd.deliveryDistrict(), cmd.deliveryCity(),
                                        null, null, cmd.deliveryLat(), cmd.deliveryLng(), null);
                                DeliveryRequest deliveryReq = new DeliveryRequest(pickup, delivery, parcel,
                                        null, null, cmd.urgency(), cmd.specialInstructions());
                                String refusal = offer.unavailabilityReason(deliveryReq);
                                if (refusal != null) {
                                    return Mono.<MarketOrder>error(new MarketDomainException(refusal));
                                }
                                Money price = offer.estimatePrice(deliveryReq);
                                OrderPricing pricing = OrderPricing.fromEstimate(price);

                                MarketOrder order = MarketOrder.create(cmd.tenantId(), cmd.clientId(),
                                        offer.getProviderId(), offer.getListingId(), offer.getId(),
                                        deliveryReq, pricing);
                                // Domain events (MarketOrderCreatedEvent) are attached to `order` by the
                                // factory method — pull them before save() may hand back a freshly
                                // reconstituted instance with no pending events.
                                List<Object> events = order.pullDomainEvents();

                                // D-360: the promo code typed at the order takes its use in this transaction
                                return promos.apply(order, cmd.promoCode(), offer.getServiceType())
                                        .flatMap(orderRepository::save)
                                        .flatMap(saved -> eventPublisher.publishAll(events, cmd.tenantId())
                                                .then(ownership.recordOwner(MarketOwnership.ORDER, saved.getId().value(), cmd.tenantId()))
                                                .thenReturn(saved));
                            });
                })
                .map(this::toResponse);
    }

    /**
     * Places a MarketOrder from a QuoteRequest whose client already picked a response via
     * {@code IManageQuoteRequestUseCase#selectQuoteResponse}. Provider, listing, delivery request
     * and pricing are all derived from the QuoteRequest aggregate + its selected QuoteResponse —
     * see {@link MarketOrder#fromQuote}. Reuses {@link IQuoteRequestRepository}, the same outbound
     * port {@code QuoteRequestApplicationService} uses, rather than a new one.
     *
     * <p>Also calls {@link QuoteRequest#markConvertedToOrder()} and persists the quote — this is
     * the "different vertical" that {@link QuoteRequest}'s class javadoc refers to
     * ("later converted into a MarketOrder"), previously never wired up anywhere. Besides
     * completing the QuoteRequest state machine, this doubles as the guard against converting the
     * same quote into two orders: {@code markConvertedToOrder} itself throws once status is no
     * longer {@code SELECTED}, i.e. on a second call for the same quote.</p>
     */
    @Override
    @MarketPermission(resource = "market-order", action = "create")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> placeOrderFromQuote(PlaceOrderFromQuoteCommand cmd) {
        log.debug("Placing MarketOrder from quote={} client={} tenant={}", cmd.quoteRequestId(), cmd.clientId(), cmd.tenantId());
        return quoteRepository.findById(QuoteRequestId.of(cmd.quoteRequestId()), cmd.tenantId())
                .switchIfEmpty(Mono.error(new QuoteRequestNotFoundException(cmd.quoteRequestId().toString())))
                .flatMap(q -> ownership.requireOwner(MarketOwnership.QUOTE_REQUEST, cmd.quoteRequestId(), q.getClientId()).thenReturn(q))
                .flatMap(quote -> {
                    if (!quote.hasSelectedResponse()) {
                        return Mono.error(new MarketDomainException(
                                "QuoteRequest " + cmd.quoteRequestId() + " has no selected response — call selectQuoteResponse first."));
                    }
                    QuoteResponse selectedResponse = quote.getSelectedResponse();
                    if (selectedResponse == null) {
                        return Mono.error(new MarketDomainException(
                                "QuoteRequest " + cmd.quoteRequestId() + " selected response could not be resolved."));
                    }

                    MarketOrder order = MarketOrder.fromQuote(quote, selectedResponse, cmd.tenantId());
                    List<Object> events = order.pullDomainEvents();

                    // Guards against double-conversion (throws MarketDomainException if the quote
                    // isn't SELECTED anymore, e.g. a retried/duplicate call).
                    quote.markConvertedToOrder();

                    return quoteRepository.save(quote)
                            .then(promos.apply(order, cmd.promoCode(), null))
                            .flatMap(orderRepository::save)
                            .flatMap(saved -> eventPublisher.publishAll(events, cmd.tenantId())
                                    .then(ownership.recordOwner(MarketOwnership.ORDER, saved.getId().value(), cmd.tenantId()))
                                    .thenReturn(saved));
                })
                .map(this::toResponse);
    }

    @Override
    @MarketPermission(resource = "market-order", action = "create")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> processPayment(UUID orderId, ProcessPaymentCommand cmd, String tenantId) {
        // ── Kernel wallet migration (business-critical — read before touching) ──────────────────
        // ProcessPaymentCommand is a payment CONFIRMATION (paymentMethod + transactionRef +
        // paidAmountXaf): the client already paid MTN/Orange/Stripe/cash, or transferred from their
        // own Kernel wallet. The Core no longer moves any money here — there is no local ledger and
        // the Kernel needs the payer's confirmation code for every debit. What the Core records is
        // the settlement of the order (which channel, which reference), written BEFORE order.save():
        // if recording fails the order is never persisted as PAID, so a retry is safe. Errors are
        // intentionally NOT swallowed.
        //
        // Limit (Kernel request R3): a WALLET confirmation is taken at face value — the Kernel
        // transaction reference is stored but cannot be verified until the Kernel documents its
        // transaction schema.
        if (cmd.paymentMethod() == com.yowyob.tiibntick.core.marketback.domain.model.PaymentMethod.WALLET) {
            // D-372: a wallet payment is no longer taken at face value, the Kernel holds the price (escrow routes)
            return Mono.error(new MarketDomainException(
                    "A wallet payment is made through the escrow: POST /orders/{id}/escrow/challenge then /escrow/hold."));
        }
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireAny(MarketOwnership.ORDER, orderId, tenantId, o.getClientId()).thenReturn(o))
                .flatMap(order -> {
                    Money paidAmount = new Money(cmd.paidAmountXaf(), "XAF");
                    PaymentInfo payment = new PaymentInfo(cmd.paymentMethod(), cmd.transactionRef(),
                            LocalDateTime.now(), paidAmount, cmd.mobileMoneyPhone());
                    order.markAsPaid(payment);
                    List<Object> events = order.pullDomainEvents();
                    UUID tenantUuid = UUID.fromString(tenantId);

                    return rulesOf(tenantUuid)
                            .flatMap(rules -> recordSettlement(tenantUuid, orderId, order, cmd, paidAmount,
                                    rules.commissionRate()))
                            .then(orderRepository.save(order))
                            .flatMap(saved -> eventPublisher.publishAll(events, tenantId)
                                    .then(notificationPort.notifyOrderPaid(tenantId, saved.getProviderId(),
                                            orderId.toString(), payment.paidAmount().amount()))
                                    .thenReturn(saved));
                })
                .map(this::toResponse);
    }

    /**
     * Records the settlement of a confirmed order payment. Not error-swallowing — see
     * {@link #processPayment}. The platform commission (rate chosen by the administrator, D-372) is recorded as due.
     */
    private Mono<Void> recordSettlement(UUID tenantUuid, UUID orderId, MarketOrder order,
                                              ProcessPaymentCommand cmd, Money paidAmount, BigDecimal commissionRate) {
        boolean cash = cmd.paymentMethod() == com.yowyob.tiibntick.core.marketback.domain.model.PaymentMethod.CASH_ON_DELIVERY;
        return settlements.record(new RecordSettlementCommand(
                        tenantUuid, "MARKET_ORDER", orderId, order.getClientId(), order.getProviderId(),
                        BigDecimal.valueOf(paidAmount.amount()), paidAmount.currency(),
                        switch (cmd.paymentMethod()) {
                            case WALLET -> SettlementMethod.WALLET_TRANSFER;
                            case CASH_ON_DELIVERY -> SettlementMethod.CASH;
                            default -> SettlementMethod.EXTERNAL_PROVIDER;
                        },
                        cash ? SettlementStatus.CASH_COLLECTED : SettlementStatus.PAID,
                        cmd.transactionRef(), commissionRate))
                .then();
    }

    @Override
    @MarketPermission(resource = "market-order", action = "manage")
    public Mono<MarketOrderResponse> confirmOrder(UUID orderId, String tenantId) {
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireActor(o.getProviderId(), tenantId).thenReturn(o))
                .flatMap(order -> { order.confirm(); return orderRepository.save(order); })
                .flatMap(saved -> generateInvoiceForOrder(tenantId, saved)
                        .flatMap(invoiceId -> {
                            saved.setInvoiceId(invoiceId);
                            return orderRepository.save(saved);
                        })
                        .defaultIfEmpty(saved))
                .map(this::toResponse);
    }

    /**
     * tnt-billing-invoice enrichment — generates an invoice for the just-confirmed order.
     * Non-critical: any failure logs a warning and completes empty so confirmOrder still succeeds.
     */
    private Mono<UUID> generateInvoiceForOrder(String tenantId, MarketOrder order) {
        OrderPricing pricing = order.getPricing();
        if (pricing == null) {
            return Mono.empty();
        }
        Money total = pricing.total();
        com.yowyob.tiibntick.core.billing.invoice.domain.model.Money unitPrice =
                com.yowyob.tiibntick.core.billing.invoice.domain.model.Money.of(
                        BigDecimal.valueOf(total.amount()), total.currency());
        InvoiceLine line = InvoiceLine.of(1, "TiiBnTick Market order " + order.getId().value(),
                1, unitPrice, BigDecimal.ZERO, LineItemType.DELIVERY_FEE);

        GenerateInvoiceCommand cmd = new GenerateInvoiceCommand(
                UUID.fromString(tenantId), tenantId, DEFAULT_COUNTRY_CODE,
                null, order.getId().value().toString(),
                order.getClientId().toString(), List.of(line), null,
                total.currency(), null,
                null, null, null, null, List.of(), null, null, true);

        return invoiceUseCase.generate(cmd)
                .map(invoice -> {
                    log.info("Generated invoice {} for confirmed MarketOrder {}", invoice.getId(), order.getId().value());
                    return invoice.getId();
                })
                .onErrorResume(e -> {
                    log.warn("tnt-billing-invoice: failed to generate invoice for MarketOrder {}: {}",
                            order.getId().value(), e.toString());
                    return Mono.empty();
                });
    }

    @Override
    @MarketPermission(resource = "market-order", action = "manage")
    public Mono<MarketOrderResponse> dispatchOrder(UUID orderId, String deliveryMissionId, String tenantId) {
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireActor(o.getProviderId(), tenantId).thenReturn(o))
                .flatMap(order -> {
                    // audit 2026-12-25 (LMA-004): an unreadable mission id is a refusal, not a 500
                    UUID missionId;
                    try {
                        missionId = UUID.fromString(deliveryMissionId);
                    } catch (IllegalArgumentException | NullPointerException e) {
                        return Mono.<MarketOrder>error(new MarketDomainException("deliveryMissionId must be a delivery id (UUID)."));
                    }
                    order.dispatch(missionId);
                    return orderRepository.save(order);
                })
                .flatMap(saved -> checkDeliveryConsistency(tenantId, deliveryMissionId).thenReturn(saved))
                .map(this::toResponse);
    }

    /**
     * tnt-delivery-core soft consistency check — best-effort only. tnt-market-back-core does not
     * create delivery missions directly (delivery-core creates them via its own announcement/bidding
     * flow); the Kafka-driven {@code MarketKafkaConsumer} is the real source of truth for status
     * transitions. This is purely a "does the mission still look sane" log-only check.
     */
    private Mono<Void> checkDeliveryConsistency(String tenantId, String deliveryMissionId) {
        UUID deliveryId;
        try {
            deliveryId = UUID.fromString(deliveryMissionId);
        } catch (IllegalArgumentException e) {
            log.warn("dispatchOrder: deliveryMissionId '{}' is not a valid UUID — skipping delivery-core consistency check",
                    deliveryMissionId);
            return Mono.empty();
        }
        return deliveryQueryUseCase.findDeliveryById(UUID.fromString(tenantId), deliveryId)
                .doOnNext(delivery -> {
                    DeliveryStatus status = delivery.getStatus();
                    if (status == DeliveryStatus.CANCELLED || status == DeliveryStatus.FAILED) {
                        log.warn("dispatchOrder: MarketOrder just dispatched but delivery-core Delivery {} is already {} — "
                                + "possible status inconsistency between market and delivery modules.", deliveryMissionId, status);
                    }
                })
                .switchIfEmpty(Mono.fromRunnable(() -> log.warn(
                        "dispatchOrder: no delivery-core Delivery found for missionId={} — market/delivery-core may be out of sync.",
                        deliveryMissionId)))
                .onErrorResume(e -> {
                    log.warn("dispatchOrder: delivery-core consistency check failed for missionId={}: {}",
                            deliveryMissionId, e.toString());
                    return Mono.empty();
                })
                .then();
    }

    @Override
    @MarketPermission(resource = "market-order", action = "manage")
    public Mono<MarketOrderResponse> markInTransit(UUID orderId, String tenantId) {
        // TODO(market-migration): tnt-realtime-core's IBroadcastEtaUseCase#broadcastEtaUpdate needs
        // real GPS coordinates/ETA data that MarketOrder does not carry — no clean touchpoint here
        // without fabricating placeholder location data. Skipped deliberately (see class javadoc).
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireActor(o.getProviderId(), tenantId).thenReturn(o))
                .flatMap(order -> { order.markInTransit(); return orderRepository.save(order); })
                .map(this::toResponse);
    }

    @Override
    @MarketPermission(resource = "market-order", action = "manage")
    public Mono<MarketOrderResponse> markDelivered(UUID orderId, String tenantId) {
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireActor(o.getProviderId(), tenantId).thenReturn(o))
                .flatMap(order -> { order.markDelivered(); return orderRepository.save(order); })
                // D-383: the client confirms the reception, which pays the provider
                .flatMap(saved -> notificationPort.notifyReceptionToConfirm(tenantId, saved.getClientId(),
                        orderId.toString()).thenReturn(saved))
                .map(this::toResponse);
    }

    @Override
    @MarketPermission(resource = "market-order", action = "manage")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> completeOrder(UUID orderId, String tenantId) {
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireActor(o.getProviderId(), tenantId).thenReturn(o))
                .flatMap(order -> {
                    if (order.isEscrowOpen()) {
                        // D-383: the price is paid out when the CLIENT confirms the reception, not on the provider's word
                        return Mono.<MarketOrder>error(new MarketDomainException(
                                "The client must confirm the reception to complete this order (POST /orders/{id}/reception)."));
                    }
                    order.complete();
                    List<Object> events = order.pullDomainEvents();
                    return orderRepository.save(order)
                            .flatMap(saved -> eventPublisher.publishAll(events, tenantId)
                                    .then(notificationPort.notifyOrderCompleted(tenantId, saved.getClientId(), orderId.toString()))
                                    .then(enrichOnCompletion(tenantId, saved))
                                    .thenReturn(saved));
                })
                .map(this::toResponse);
    }

    /**
     * The client confirms he received the parcel, with an optional photo (D-383, LMA-M-003): the price held by the
     * Kernel is paid out to the provider less the platform commission, and the order is completed. The payout comes
     * first: a Kernel failure fails the call with the order still DELIVERED, and the client may retry.
     */
    @Override
    @MarketPermission(resource = "market-order", action = "create")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> confirmReception(UUID orderId, ConfirmReceptionCommand cmd, String tenantId) {
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireActor(o.getClientId(), tenantId).thenReturn(o))
                .flatMap(order -> {
                    if (order.getStatus() != OrderStatus.DELIVERED) {
                        return Mono.<MarketOrder>error(new MarketDomainException(
                                "The reception can only be confirmed once the order is DELIVERED (order is "
                                        + order.getStatus() + ")."));
                    }
                    return money.releaseFunds(order).then(Mono.defer(() -> {
                        boolean paidOut = order.isEscrowOpen();
                        order.confirmReception(cmd == null ? null : cmd.photoRef());
                        if (paidOut) {
                            order.markFundsReleased();
                        }
                        List<Object> events = order.pullDomainEvents();
                        return orderRepository.save(order).flatMap(saved -> eventPublisher.publishAll(events, tenantId)
                                .then(paidOut && saved.getProviderAmount() != null
                                        ? notificationPort.notifyFundsReleased(tenantId, saved.getProviderId(),
                                                orderId.toString(), saved.getProviderAmount())
                                        : Mono.<Void>empty())
                                .then(notificationPort.notifyOrderCompleted(tenantId, saved.getClientId(), orderId.toString()))
                                .then(enrichOnCompletion(tenantId, saved))
                                .thenReturn(saved));
                    }));
                })
                .map(this::toResponse);
    }

    /**
     * A delivery event arrived while a refund is being decided: the order will go back to that later status if the
     * refund is denied. Any other state ignores it.
     */
    @Override
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<Void> deliveryProgressedDuringRefund(UUID orderId, OrderStatus reached, String tenantId) {
        return findOrError(orderId, tenantId).flatMap(order -> {
            order.deliveryProgressedDuringRefund(reached);
            return orderRepository.save(order);
        }).then();
    }

    private Mono<MarketRules> rulesOf(UUID tenantId) {
        IMarketRulesPolicy policy = rulesPolicy.getIfAvailable();
        return policy == null ? Mono.just(MarketRules.defaults())
                : policy.rulesOf(tenantId).onErrorReturn(MarketRules.defaults()).defaultIfEmpty(MarketRules.defaults());
    }

    /**
     * Post-completion enrichments — tnt-tp-core (loyalty + delivery count) and tnt-sales-core
     * (formal sales order record). Both are non-critical: failures are logged and swallowed so a
     * hiccup in either module never fails order completion.
     */
    private Mono<Void> enrichOnCompletion(String tenantId, MarketOrder order) {
        return awardLoyaltyAndDeliveryCount(tenantId, order)
                .then(recordSalesOrder(tenantId, order))
                .onErrorResume(e -> {
                    log.warn("completeOrder: post-completion enrichment failed for order {}: {}",
                            order.getId().value(), e.toString());
                    return Mono.empty();
                });
    }

    private Mono<Void> awardLoyaltyAndDeliveryCount(String tenantId, MarketOrder order) {
        UUID tenantUuid = UUID.fromString(tenantId);
        UUID clientId = order.getClientId();
        String missionId = order.getId().value().toString();

        Mono<Void> incrementDeliveries = clientProfileService.incrementDeliveries(tenantUuid, clientId)
                .onErrorResume(e -> {
                    log.warn("tnt-tp-core: incrementDeliveries failed for client {} (order {}): {}",
                            clientId, missionId, e.toString());
                    return Mono.empty();
                })
                .then();

        EarnLoyaltyPointsCommand earnCmd = new EarnLoyaltyPointsCommand(
                tenantUuid, clientId, LOYALTY_POINTS_PER_COMPLETED_ORDER, missionId);
        Mono<Void> earnPoints = loyaltyService.earn(earnCmd)
                .onErrorResume(e -> {
                    log.warn("tnt-tp-core: loyalty earn failed for client {} (order {}): {}",
                            clientId, missionId, e.toString());
                    return Mono.empty();
                })
                .then();

        return incrementDeliveries.then(earnPoints);
    }

    /**
     * tnt-sales-core enrichment — records a formal sales order for the completed MarketOrder.
     * MarketOrder has no organizationId/agencyId concept of its own; providerId is used as a
     * best-effort stand-in for both, since the provider is the executing business entity.
     * listingId (or offerId as fallback) is used as the single order line's productId, since
     * MarketOrder does not model discrete product lines.
     */
    private Mono<Void> recordSalesOrder(String tenantId, MarketOrder order) {
        DeliveryRequest deliveryRequest = order.getDeliveryRequest();
        TntAddress deliveryAddress = toSalesAddress(
                deliveryRequest != null ? deliveryRequest.deliveryAddress() : null);
        if (deliveryAddress == null) {
            log.warn("tnt-sales-core: MarketOrder {} has no delivery address, skipping sales order recording",
                    order.getId().value());
            return Mono.empty();
        }

        OrderPricing pricing = order.getPricing();
        Money total = pricing != null ? pricing.total() : Money.zeroXaf();
        UUID productId = order.getListingId() != null ? order.getListingId().value()
                : order.getOfferId() != null ? order.getOfferId().value()
                : new UUID(0L, 0L);

        CreateTntOrderLineCommand line = new CreateTntOrderLineCommand(
                productId, "TiiBnTick Market order " + order.getId().value(), null,
                BigDecimal.ONE, BigDecimal.valueOf(total.amount()), total.currency(), null);

        UUID tenantUuid = UUID.fromString(tenantId);
        CreateTntSalesOrderCommand cmd = new CreateTntSalesOrderCommand(
                tenantUuid, order.getProviderId(), order.getProviderId(), order.getClientId(),
                List.of(line), deliveryAddress, null, OrderPriority.NORMAL, total.currency(),
                order.getClientId().toString(), null, order.getProviderId().toString());

        return salesOrderUseCase.createOrder(cmd)
                .doOnNext(so -> log.info("tnt-sales-core: recorded sales order {} for MarketOrder {}",
                        so.getId(), order.getId().value()))
                .onErrorResume(e -> {
                    log.warn("tnt-sales-core: failed to record sales order for MarketOrder {}: {}",
                            order.getId().value(), e.toString());
                    return Mono.empty();
                })
                .then();
    }

    private TntAddress toSalesAddress(Address address) {
        if (address == null) {
            return null;
        }
        String country = address.country() != null ? address.country() : DEFAULT_COUNTRY_CODE;
        return new TntAddress(address.street(), address.district(), address.city(), country,
                address.landmark(), address.lat(), address.lng(), null, null);
    }

    /**
     * Cancels an order. Before the payment (DRAFT, CONFIRMED) it is a plain cancellation and the promo code use is given
     * back. Once paid (D-372) the price sits in the Kernel escrow: the client's cancellation is a refund request, the
     * provider's cancellation returns the price (see {@link MarketOrderMoneyService#cancelPaidOrder}).
     */
    @Override
    @MarketPermission(resource = "market-order", action = "create")
    @Transactional(transactionManager = "marketTransactionManager")
    public Mono<MarketOrderResponse> cancelOrder(UUID orderId, String reason, String tenantId) {
        return findOrError(orderId, tenantId)
                .flatMap(o -> ownership.requireAny(MarketOwnership.ORDER, orderId, tenantId, o.getClientId(), o.getProviderId()).thenReturn(o))
                .flatMap(order -> {
                    OrderStatus status = order.getStatus();
                    if (status == OrderStatus.PAID || status == OrderStatus.DISPATCHED || status == OrderStatus.IN_TRANSIT) {
                        return money.cancelPaidOrder(orderId, reason, tenantId);
                    }
                    order.cancel(reason);
                    return orderRepository.save(order)
                            .flatMap(saved -> promos.release(saved).thenReturn(saved))
                            .map(this::toResponse);
                });
    }

    @Override
    public Mono<MarketOrderResponse> getOrder(UUID orderId, String tenantId) {
        return findOrError(orderId, tenantId).map(this::toResponse);
    }

    @Override
    public Flux<MarketOrderResponse> getOrdersByDelivery(UUID deliveryId, String tenantId) {
        // each order is shown to its client, its provider or an administrator
        return orderRepository.findByDeliveryId(deliveryId, tenantId)
                .concatMap(o -> ownership.requireAny(MarketOwnership.ORDER, o.getId().value(), tenantId,
                        o.getClientId(), o.getProviderId()).thenReturn(o))
                .map(this::toResponse);
    }

    @Override
    public Flux<MarketOrderResponse> getOrdersByClient(UUID clientId, String tenantId) {
        return ownership.requireActor(clientId, tenantId)
                .thenMany(orderRepository.findByClientId(clientId, tenantId)).map(this::toResponse);
    }

    @Override
    public Flux<MarketOrderResponse> getOrdersByProvider(UUID providerId, String tenantId) {
        return ownership.requireActor(providerId, tenantId)
                .thenMany(orderRepository.findByProviderId(providerId, tenantId)).map(this::toResponse);
    }

    @Override
    public Flux<MarketOrderResponse> getOrdersByStatus(OrderStatus status, String tenantId) {
        return ownership.requireAdmin()
                .thenMany(orderRepository.findByStatus(status, tenantId)).map(this::toResponse);
    }

    private Mono<MarketOrder> findOrError(UUID orderId, String tenantId) {
        return orderRepository.findById(MarketOrderId.of(orderId), tenantId)
                .switchIfEmpty(Mono.error(new MarketOrderNotFoundException(orderId.toString())));
    }

    private MarketOrderResponse toResponse(MarketOrder o) {
        return MarketOrderResponses.of(o);
    }
}
