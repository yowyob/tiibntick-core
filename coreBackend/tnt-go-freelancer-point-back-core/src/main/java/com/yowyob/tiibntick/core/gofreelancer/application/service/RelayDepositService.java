package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.command.RecordSettlementCommand;
import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementMethod;
import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementStatus;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryLifecycleUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CompleteDeliveryCommand;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayHubPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayDepositRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayPointSubscriptionRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDepositStorage;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointSubscriptionType;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.RelayRetrievalException;
import com.yowyob.tiibntick.core.inventory.application.port.in.CancelHubDepositUseCase;
import com.yowyob.tiibntick.core.inventory.application.port.in.DepositHubPackageCommand;
import com.yowyob.tiibntick.core.inventory.application.port.in.DepositHubPackageUseCase;
import com.yowyob.tiibntick.core.inventory.application.port.in.FindHubPackagesUseCase;
import com.yowyob.tiibntick.core.inventory.application.port.in.PickupHubPackageUseCase;
import com.yowyob.tiibntick.core.trust.application.port.in.RecordCustodyTransferUseCase;
import com.yowyob.tiibntick.core.trust.domain.model.enums.CustodyTransferType;
import com.yowyob.tiibntick.core.trust.domain.model.valueobject.CustodyTransferRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Parcels deposited at relay points.
 *
 * <p>The deposit <strong>is</strong> the {@code tnt-inventory-core} hub package entry (owner = the
 * client who collects it, storage fee and currency carried by the entry); occupancy is
 * {@code tnt-geo-core} ({@link IRelayHubPort}); the delivery step is {@code tnt-delivery-core}.
 * {@link RelayDeposit} is only the view the Go-Freelancer API returns (same id as the entry).</p>
 *
 * @author MANFOUO BRAUN
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RelayDepositService {

    private final RelayDepositRepository relayDepositRepository;
    private final DeliveryRepository deliveryRepository;
    private final OtpService otpService;
    private final RecordCustodyTransferUseCase custodyTransferUseCase;
    private final NotificationService notificationService;
    private final GofpRelayPointRepository gofpRelayPointRepository;
    private final GofpUserRepository gofpUserRepository;
    private final ISettlementUseCase settlements;
    private final IDeliveryNeedRepository deliveryNeedRepository;
    private final RelayPointSubscriptionRepository relayPointSubscriptionRepository;
    private final DepositHubPackageUseCase depositHubPackageUseCase;
    private final PickupHubPackageUseCase pickupHubPackageUseCase;
    private final FindHubPackagesUseCase findHubPackagesUseCase;
    private final IRelayHubPort relayHubPort;
    private final DeliveryLifecycleUseCase deliveryLifecycleUseCase;
    /** D-189 — removes the inventory entry of a deposit whose delivery transition was refused. */
    private final CancelHubDepositUseCase cancelHubDepositUseCase;
    /** D-190 — the tenant the delivery lives in (the shipper's, lot C-56), for the relay retrieval. */
    private final IDeliveryLifecyclePort lifecycle;

    /**
     * Audit 2026-12-25 (GOFPM-008): the storage fee of a deposit is the relay point's own tariff, never an amount typed
     * by the courier. Optional (setter) so that older constructions keep working; absent, the fee is 0.
     */
    private RelayPointPricingApplicationService pricing;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setPricing(RelayPointPricingApplicationService pricing) {
        this.pricing = pricing;
    }

    /**
     * D-367 — the custody fee and the late penalty of a retrieved deposit, from the relay's own tariff. Optional: absent,
     * only the fee agreed at the deposit is settled.
     */
    private com.yowyob.tiibntick.core.billing.wallet.application.service.RelayFeeService relayFees;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setRelayFees(com.yowyob.tiibntick.core.billing.wallet.application.service.RelayFeeService relayFees) {
        this.relayFees = relayFees;
    }

    /** The fee charged at the deposit: {@code baseFee} of the relay point's pricing policy, 0 without a policy. */
    Mono<Double> depositFeeOf(GofpRelayPoint rp) {
        if (pricing == null) {
            return Mono.just(0.0);
        }
        return pricing.getPolicy(rp.getId())
                .switchIfEmpty(Mono.defer(() -> rp.getCoreRelayPointId() == null ? Mono.empty()
                        : pricing.getPolicy(rp.getCoreRelayPointId())))
                .map(p -> p.getBaseFee() != null && p.getBaseFee() > 0 ? p.getBaseFee() : 0.0)
                .defaultIfEmpty(0.0);
    }

    /**
     * D-189 — a deposit whose place is reserved in {@code tnt-geo-core} and whose inventory entry is written, not yet
     * confirmed by the delivery transition. {@code placeReserved} is false only on the "hub absent in geo-core
     * (migration)" branch, where no place was taken.
     */
    public record ReservedDeposit(GofpRelayPoint relayPoint, UUID hubId, RelayDeposit deposit, boolean placeReserved) {
    }

    /**
     * Deposits the parcel in the hub inventory (with its owner and storage fee) and counts it in
     * the geo occupancy — reservation then inventory ({@link #reserveDeposit}), then the suites
     * ({@link #confirmDeposit}). Used where no delivery transition is involved.
     *
     * @param packetId           parcel / delivery-need id
     * @param clientId           client who will pick up
     * @param relayPointId       GofpRelayPoint id <em>or</em> {@code coreRelayPointId} (RelayHub.id)
     * @param storageFee         storage fee
     * @param depositedByActorId delivery person / actor depositing the parcel
     */
    public Mono<RelayDeposit> createRelayDeposit(UUID packetId,
                                                  UUID clientId,
                                                  UUID relayPointId,
                                                  Double storageFee,
                                                  UUID depositedByActorId) {
        return reserveDeposit(packetId, clientId, relayPointId, storageFee, depositedByActorId)
                .flatMap(this::confirmDeposit);
    }

    /**
     * D-189, steps 2 and 3 of a deposit, <strong>in sequence</strong>: the place of the hub is reserved first
     * (atomic; refused → the error propagates, 409, and nothing else is written), then the inventory entry is
     * written; if the entry fails, the place is released and the error propagates.
     */
    public Mono<ReservedDeposit> reserveDeposit(UUID packetId,
                                                UUID clientId,
                                                UUID relayPointId,
                                                Double storageFee,
                                                UUID depositedByActorId) {
        UUID tenantId = TenantContextHolder.PLATFORM_TENANT;

        return resolveRelayPoint(relayPointId)
                .flatMap(rp -> depositFeeOf(rp).flatMap(fee -> {
                    UUID hubId = rp.getCoreRelayPointId();
                    log.info("Depositing packet={} at hub={} for client={} (fee {} from the relay tariff; requested {} ignored)",
                            packetId, hubId, clientId, fee, storageFee);

                    // Soft: geo hub may be missing during migration — warn, don't invent success occupancy
                    // D-374: a closed relay refuses the deposit before any place is taken (409 RELAY_CLOSED + next opening)
                    Mono<Boolean> reservePlace = requireOpen(hubId, "DEPOSIT", null, depositedByActorId)
                            .then(Mono.defer(() -> relayHubPort.reserveSlot(hubId, tenantId)))
                            .doOnError(e -> log.warn(
                                    "Geo place reservation REFUSED/FAILED for hub={} — nothing written", hubId, e))
                            .thenReturn(Boolean.TRUE)
                            .onErrorResume(e -> {
                                // If hub simply not provisioned in geo yet, continue with inventory+mirror
                                if (e instanceof IllegalStateException
                                        && e.getMessage() != null
                                        && e.getMessage().contains("not found")) {
                                    log.warn("RelayHub {} absent in geo-core — skipping occupancy (migration)", hubId);
                                    return Mono.just(Boolean.FALSE);
                                }
                                return fullAsRelayFull(e, rp);
                            });

                    return reservePlace.flatMap(reserved -> depositHubPackageUseCase.depositPackage(
                                    new DepositHubPackageCommand(
                                            tenantId,
                                            hubId,
                                            packetId,
                                            packetId.toString(),
                                            null,
                                            depositedByActorId,
                                            null,
                                            clientId,
                                            java.math.BigDecimal.valueOf(fee)
                                                    .setScale(2, java.math.RoundingMode.HALF_UP),
                                            "XAF"))
                            .doOnSuccess(e -> log.info("Inventory HubPackageEntry {} deposited at hub={}",
                                    e.id(), hubId))
                            .map(entry -> new ReservedDeposit(rp, hubId, RelayDepositViews.of(entry), reserved))
                            .onErrorResume(e -> {
                                log.error("Inventory deposit FAILED for packet={} hub={} — releasing the place",
                                        packetId, hubId, e);
                                return (reserved ? releasePlace(hubId, "inventory deposit failed") : Mono.<Void>empty())
                                        .then(Mono.error(e));
                            }));
                }));
    }

    /**
     * D-189 — compensation of a reserved deposit whose delivery transition failed, in reverse order: the inventory
     * entry is removed (the deposit never happened physically), then the place is released. A compensation failure
     * is logged for reconciliation; the caller propagates the original error.
     */
    public Mono<Void> cancelReservedDeposit(ReservedDeposit reserved) {
        UUID entryId = reserved.deposit().getId();
        return cancelHubDepositUseCase.cancelDeposit(entryId)
                .doOnSuccess(v -> log.info("Inventory entry {} cancelled (deposit refused by delivery-core)", entryId))
                .onErrorResume(e -> {
                    log.error("COMPENSATION FAILED: inventory entry {} not cancelled — manual reconciliation needed",
                            entryId, e);
                    return Mono.empty();
                })
                .then(reserved.placeReserved()
                        ? releasePlace(reserved.hubId(), "delivery transition refused")
                        : Mono.empty());
    }

    /**
     * D-189, step 5 — once the delivery is {@code AT_RELAY_HUB}: deposit counters of the relay point, then the
     * relay-full alert (lot C-59) when the reserved place was the last one. Best-effort: the deposit already
     * happened, a failure here is logged and never fails it.
     */
    public Mono<RelayDeposit> confirmDeposit(ReservedDeposit reserved) {
        RelayDeposit saved = reserved.deposit();
        GofpRelayPoint rp = reserved.relayPoint();
        return bumpDepositCounters(rp)
                .onErrorResume(e -> {
                    log.error("Deposit counters of relay point {} not updated — best-effort", rp.getId(), e);
                    return Mono.empty();
                })
                // Lot C-59 — this deposit may have used up the last free place.
                .then(relayFullAlerts == null ? Mono.<Void>empty() : relayFullAlerts.afterDeposit(rp, saved))
                .thenReturn(saved);
    }

    /** Frees one place, best-effort (logged): used by compensations and after a retrieval. */
    private Mono<Void> releasePlace(UUID hubId, String why) {
        return relayHubPort.releaseSlot(hubId, TenantContextHolder.PLATFORM_TENANT)
                .doOnNext(hub -> log.info("Geo place released hub={} ({})", hubId, why))
                .onErrorResume(e -> {
                    log.error("Geo place NOT released for hub={} ({}) — occupancy to reconcile", hubId, why, e);
                    return Mono.empty();
                })
                .then();
    }

    /** D-374: opening hours, closures and the log of the overrides. Optional (setter): absent, no hours are enforced. */
    private com.yowyob.tiibntick.core.geo.application.service.RelayScheduleService schedules;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setSchedules(com.yowyob.tiibntick.core.geo.application.service.RelayScheduleService schedules) {
        this.schedules = schedules;
    }

    /** D-379: the nearby relay points with room proposed when a relay is full. Optional (setter). */
    private RelayPointDirectoryService directory;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setDirectory(RelayPointDirectoryService directory) {
        this.directory = directory;
    }

    private Mono<Void> requireOpen(UUID hubId, String operation, String overrideReason, UUID actor) {
        return schedules == null ? Mono.empty() : schedules.requireOpen(hubId, operation, overrideReason, actor);
    }

    private static final java.util.regex.Pattern NO_SLOT = java.util.regex.Pattern.compile("occupancy=(\\d+)/(\\d+)");

    /**
     * D-379: the hub refused the place because its capacity is reached (not because it is unapproved or closed) →
     * 409 {@code RELAY_FULL} with the relay points close to this one that still have room. Any other error is kept.
     */
    Mono<Boolean> fullAsRelayFull(Throwable e, GofpRelayPoint rp) {
        if (!(e instanceof com.yowyob.tiibntick.core.geo.domain.exception.RelayHubStateException) || e.getMessage() == null) {
            return Mono.error(e);
        }
        var m = NO_SLOT.matcher(e.getMessage());
        if (!m.find() || Integer.parseInt(m.group(1)) < Integer.parseInt(m.group(2))) {
            return Mono.error(e);
        }
        int capacity = Integer.parseInt(m.group(2));
        Mono<java.util.List<com.yowyob.tiibntick.core.geo.domain.exception.RelayFullException.NearbyRelay>> nearby =
                directory == null ? Mono.just(java.util.List.of()) : directory.publicView(rp)
                        .flatMap(here -> here.latitude() == null || here.longitude() == null
                                ? Mono.just(java.util.List.<com.yowyob.tiibntick.core.geo.domain.exception.RelayFullException.NearbyRelay>of())
                                : directory.nearby(gofpRelayPointRepository.findAllActiveApproved()
                                                .filter(o -> !o.getId().equals(rp.getId())), here.latitude(),
                                        here.longitude(), 15, 5)
                                        .map(n -> new com.yowyob.tiibntick.core.geo.domain.exception.RelayFullException.NearbyRelay(
                                                n.relayPoint().coreRelayPointId(), n.relayPoint().name(), n.distanceKm(),
                                                n.relayPoint().freePlaces() != null ? n.relayPoint().freePlaces().intValue() : 0,
                                                n.relayPoint().latitude(), n.relayPoint().longitude()))
                                        .collectList())
                        .onErrorResume(x -> Mono.just(java.util.List.of()));
        return nearby.flatMap(list -> Mono.error(new com.yowyob.tiibntick.core.geo.domain.exception.RelayFullException(
                rp.getCoreRelayPointId(), capacity, list)));
    }

    /** Lot C-59 — relay-full alerts (absent in narrow tests). */
    private RelayFullAlerts relayFullAlerts;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setRelayFullAlerts(RelayFullAlerts relayFullAlerts) {
        this.relayFullAlerts = relayFullAlerts;
    }

    /** Backward-compatible overload (no actor id). */
    public Mono<RelayDeposit> createRelayDeposit(UUID packetId,
                                                  UUID clientId,
                                                  UUID relayPointId,
                                                  Double storageFee) {
        return createRelayDeposit(packetId, clientId, relayPointId, storageFee, null);
    }

    public Flux<RelayDeposit> getDepositsByRelayPointId(UUID relayPointId) {
        return relayDepositRepository.findByRelayPointId(relayPointId);
    }

    public Mono<RelayDeposit> findById(UUID id) {
        return relayDepositRepository.findById(id);
    }

    /**
     * The deposits of a relay point with the real end of their custody period and the reminders scheduled for it
     * (read from delivery-core, which owns the deadline). A deposit whose delivery cannot be read is still listed,
     * without storage data: one failing lookup never hides the counter's list.
     */
    public Flux<RelayDepositStorage> getStorageViewsByRelayPointId(UUID relayPointId) {
        Instant now = Instant.now();
        return relayDepositRepository.findByRelayPointId(relayPointId)
                .concatMap(deposit -> storageOf(deposit, now));
    }

    private Mono<RelayDepositStorage> storageOf(RelayDeposit deposit, Instant now) {
        if (deposit.getStatus() == com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.logistics
                .RelayDepositStatus.RETRIEVED) {
            return Mono.just(RelayDepositStorage.withoutStorage(deposit, null));
        }
        // same keys as the retrieval: the parcel id (the need's packet), older deposits the need or the announcement
        return deliveryRepository.findByDeliveryNeedId(deposit.getPacketId())
                .switchIfEmpty(deliveryRepository.findByAnnouncementId(deposit.getPacketId()))
                .switchIfEmpty(Mono.defer(() -> deliveryRepository.findByParcelId(deposit.getPacketId())))
                .flatMap(delivery -> lifecycle.findStateAnyTenant(delivery.getId()))
                .map(state -> storageView(deposit, state, now))
                .onErrorResume(e -> {
                    log.warn("Storage data of deposit {} unreadable: {}", deposit.getId(), e.toString());
                    return Mono.just(RelayDepositStorage.withoutStorage(deposit, null));
                })
                .defaultIfEmpty(RelayDepositStorage.withoutStorage(deposit, null));
    }

    static RelayDepositStorage storageView(RelayDeposit deposit, IDeliveryLifecyclePort.CoreDeliveryState state,
                                           Instant now) {
        Instant ends = state.relayStorageExpiresAt();
        if (ends == null) {
            return RelayDepositStorage.withoutStorage(deposit, state.status(), state.trackingCode());
        }
        java.util.List<RelayDepositStorage.Reminder> reminders = new java.util.ArrayList<>();
        var due = state.reminders();
        if (due != null) {
            if (due.firstEarlyAt() != null) {
                reminders.add(new RelayDepositStorage.Reminder(RelayDepositStorage.EARLY_1, due.firstEarlyAt(),
                        due.earlyRaised() >= 1, null));
            }
            if (due.secondEarlyAt() != null) {
                reminders.add(new RelayDepositStorage.Reminder(RelayDepositStorage.EARLY_2, due.secondEarlyAt(),
                        due.earlyRaised() >= 2, null));
            }
            if (due.finalAt() != null) {
                reminders.add(new RelayDepositStorage.Reminder(RelayDepositStorage.STORAGE_EXPIRING, due.finalAt(),
                        due.finalSentAt() != null, due.finalSentAt()));
            }
        }
        String stateName = ends.isAfter(now) ? RelayDepositStorage.RUNNING : RelayDepositStorage.EXPIRED;
        return new RelayDepositStorage(deposit, state.status(), state.relayStorageDays(), ends, stateName, reminders,
                state.trackingCode());
    }

    public Flux<RelayDeposit> getDepositsByClientId(UUID clientId) {
        return relayDepositRepository.findByClientId(clientId);
    }

    /** D-269 — wrong-code counting and block (absent in narrow tests: plain comparison). */
    private HandoverCodeVerifier codeVerifier;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setCodeVerifier(HandoverCodeVerifier codeVerifier) {
        this.codeVerifier = codeVerifier;
    }

    /**
     * D-269 — the recipient's delivery code is accepted only at the relay point of destination. At a relay point on the
     * way, the next courier takes the parcel with the exit code held by the counter, never with this code. Unknown
     * state (narrow tests, core without a view): not refused here.
     */
    private Mono<Void> requireDestination(UUID tenantId, com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery delivery) {
        Mono<IDeliveryLifecyclePort.CoreDeliveryState> state = lifecycle.findState(tenantId, delivery.getId());
        if (state == null) {
            return Mono.empty();
        }
        return state.flatMap(s -> "AT_RELAY_HUB".equals(s.status()) && !s.atDestinationRelay()
                        ? Mono.<Void>error(RelayRetrievalException.conflict(RelayRetrievalException.NOT_DESTINATION_RELAY,
                                "Ce point relais n'est pas la destination du colis : le code de livraison du destinataire "
                                        + "n'y est pas accepté. Le livreur suivant reprend le colis avec le code de sortie.", null))
                        : Mono.<Void>empty())
                .onErrorResume(e -> e instanceof RelayRetrievalException ? Mono.error(e) : Mono.empty());
    }

    private Mono<Boolean> checkCode(UUID tenantId, UUID deliveryId, String code, String hash) {
        if (codeVerifier == null) {
            return Mono.fromCallable(() -> otpService.verifyOtp(code, hash)).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
        }
        return codeVerifier.verify(tenantId, deliveryId,
                com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep.RELAY_RETRIEVAL, code, hash);
    }

    /** Lot C-36 — in-app notifications of the journey (absent in narrow tests). */
    private InAppEvents inAppEvents;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setInAppEvents(InAppEvents inAppEvents) {
        this.inAppEvents = inAppEvents;
    }

    private Mono<Void> inApp(java.util.function.Function<InAppEvents, Mono<Void>> event) {
        return inAppEvents == null ? Mono.empty() : event.apply(inAppEvents);
    }

    /**
     * Hands a deposited parcel over to its client (the inventory entry is picked up).
     *
     * <p>D-190 — the delivery is found in <strong>its own tenant</strong> (the shipper's, lot C-56: the same
     * the same way as the status update), and the steps run <strong>in sequence</strong>:
     * <ol>
     *   <li>the recipient's code (OTP) is checked — missing or wrong: 422 {@code PICKUP_CODE_INVALID}, nothing changes;</li>
     *   <li>the delivery is closed in {@code tnt-delivery-core} ({@code DELIVERED});</li>
     *   <li>the inventory entry is picked up;</li>
     *   <li>the place of the hub is released (atomic, best-effort: logged, never fails an OTP-certified hand-over);</li>
     *   <li>then the best-effort tail: storage fee, custody anchoring, notifications.</li>
     * </ol>
     * If step 2 or 3 fails, nothing is released and the error propagates. Refusals are typed
     * ({@link RelayRetrievalException}: 422 / 404 / 409); any other failure is a 500 with a generic message.</p>
     *
     * <p>Everything after step 4 is best-effort: the retrieval already genuinely happened, so a
     * wallet/blockchain/notification hiccup must not turn an already-successful retrieval into an API error
     * (ADR-018 "trust-anchoring never blocks", extended to the whole post-retrieval tail). Failures are logged
     * loudly for manual reconciliation, never silently dropped.</p>
     */
    public Mono<RelayDeposit> markAsRetrieved(UUID id, String otpCode) {
        return markAsRetrieved(id, otpCode, null, null);
    }

    /**
     * D-374: as {@link #markAsRetrieved(UUID, String)}, refused with 409 {@code RELAY_CLOSED} (and the next opening)
     * when the relay is closed, unless the counter staff gives an {@code overrideReason}, logged with {@code actor}.
     */
    public Mono<RelayDeposit> markAsRetrieved(UUID id, String otpCode, String overrideReason, UUID actor) {
        UUID hubTenantId = TenantContextHolder.PLATFORM_TENANT;

        return findHubPackagesUseCase.findEntry(id)
                .switchIfEmpty(Mono.error(() -> RelayRetrievalException.notFound(
                        RelayRetrievalException.RELAY_DEPOSIT_NOT_FOUND, "Dépôt introuvable : " + id, null)))
                .flatMap(entry -> requireOpen(RelayDepositViews.of(entry).getRelayPointId(), "WITHDRAWAL",
                        overrideReason, actor).thenReturn(entry))
                .flatMap(entry -> {
                    RelayDeposit deposit = RelayDepositViews.of(entry);
                    if (otpCode == null || otpCode.isBlank()) {
                        return Mono.error(RelayRetrievalException.invalidCode(
                                "Un code OTP est requis pour récupérer le colis."));
                    }
                    if (entry.isPickedUp()) {
                        return Mono.error(RelayRetrievalException.conflict(RelayRetrievalException.ALREADY_RETRIEVED,
                                "Ce colis a déjà été retiré.", null));
                    }

                    // A deposit is keyed on the parcel id (the need's packet); older ones on the need id.
                    return deliveryRepository.findByDeliveryNeedId(deposit.getPacketId())
                            .switchIfEmpty(deliveryRepository.findByAnnouncementId(deposit.getPacketId()))
                            .switchIfEmpty(Mono.defer(() -> deliveryRepository.findByParcelId(deposit.getPacketId())))
                            .switchIfEmpty(Mono.error(() -> RelayRetrievalException.notFound(
                                    RelayRetrievalException.DELIVERY_NOT_FOUND,
                                    "Aucune livraison pour le colis " + deposit.getPacketId(), null)))
                            .flatMap(delivery -> requireDestination(hubTenantId, delivery)
                                    // 1. the recipient's code (counted, blocked after too many wrong ones)
                                    .then(Mono.defer(() -> checkCode(hubTenantId, delivery.getId(), otpCode,
                                            delivery.getDeliveryOtpHash())))
                                    .flatMap(codeOk -> {
                                if (!codeOk) {
                                    return Mono.error(RelayRetrievalException.invalidCode(
                                            "Code OTP incorrect pour le retrait."));
                                }

                                Instant retrievedTime = Instant.now();
                                // 2. close the delivery
                                return closeDelivery(hubTenantId, delivery)
                                        // 3. take the parcel out of the inventory
                                        .then(Mono.defer(() -> pickupHubPackageUseCase
                                                .pickupPackage(entry.trackingCode(), deposit.getClientId())
                                                .onErrorMap(e -> !(e instanceof RelayRetrievalException),
                                                        e -> inventoryRefusal(e, deposit))))
                                        // 4. free the place (best-effort, after 2 and 3 succeeded)
                                        .then(Mono.defer(() -> releasePlace(deposit.getRelayPointId(),
                                                "parcel retrieved")))
                                        .then(Mono.defer(() -> findHubPackagesUseCase.findEntry(id)))
                                        .map(RelayDepositViews::of)
                                        // 5. best-effort tail
                                        .flatMap(saved -> postRetrievalBestEffortTail(saved, retrievedTime)
                                                .thenReturn(saved))
                                        // Lot C-36 — sender, courier and relay: the parcel was handed over.
                                        .flatMap(saved -> inApp(n -> n.handedOver(
                                                delivery.getDeliveryNeedId() != null
                                                        ? delivery.getDeliveryNeedId() : saved.getPacketId(),
                                                delivery.getFreelancerId(), saved.getRelayPointId()))
                                                .thenReturn(saved));
                            }));
                })
                // typed refusals (RelayRetrievalException, the 429 of a blocked step) and access refusals stay as they are
                .onErrorMap(e -> !(e instanceof com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException)
                                && !(e instanceof org.springframework.security.access.AccessDeniedException)
                                // D-374: a closed relay is a 409 RELAY_CLOSED with the next opening, not a failure
                                && !(e instanceof com.yowyob.tiibntick.core.geo.domain.exception.RelayClosedException),
                        e -> {
                            log.error("Relay retrieval FAILED for deposit={} — answered 500", id, e);
                            return RelayRetrievalException.failed(e);
                        });
    }

    /**
     * Step 2 of the retrieval: {@code DELIVERED} in delivery-core, in the delivery's tenant. A delivery already
     * {@code DELIVERED} (a previous attempt closed it, then the inventory exit failed) is not closed again: the
     * retrieval is replayable and resumes at the inventory exit instead of ending in a 409 for ever.
     */
    private Mono<Void> closeDelivery(UUID tenantId,
                                     com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery delivery) {
        return alreadyDelivered(tenantId, delivery.getId()).flatMap(done -> {
            if (done) {
                log.info("Delivery {} is already DELIVERED (earlier retrieval attempt) — closing skipped, "
                        + "resuming at the inventory exit", delivery.getId());
                return Mono.<Void>empty();
            }
            return completeInCore(tenantId, delivery);
        });
    }

    /** True when delivery-core already holds the delivery as {@code DELIVERED}; any doubt means "not yet". */
    private Mono<Boolean> alreadyDelivered(UUID tenantId, UUID deliveryId) {
        Mono<IDeliveryLifecyclePort.CoreDeliveryState> state = lifecycle.findState(tenantId, deliveryId);
        if (state == null) {
            return Mono.just(Boolean.FALSE);
        }
        return state
                .map(s -> "DELIVERED".equals(s.status()))
                .defaultIfEmpty(Boolean.FALSE)
                .onErrorReturn(Boolean.FALSE);
    }

    private Mono<Void> completeInCore(UUID tenantId,
                                      com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery delivery) {
        return deliveryLifecycleUseCase.completeDelivery(
                                new CompleteDeliveryCommand(tenantId, delivery.getId(),
                                        delivery.getFreelancerId(), null, null, null, null, null, null, null, null,
                                        // D-371: the recipient's code at the counter is the proof, whatever the switch
                                        com.yowyob.tiibntick.core.delivery.application.service
                                                .CoreDeliveryProofService.SOURCE_RELAY_CODE))
                .doOnSuccess(d -> log.info(
                        "delivery-core completeDelivery (relay retrieval) ok delivery={} tenant={}",
                        delivery.getId(), tenantId))
                .onErrorMap(e -> {
                    log.error("delivery-core completeDelivery FAILED delivery={} tenant={} — propagating",
                            delivery.getId(), tenantId, e);
                    if (e instanceof com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException) {
                        return RelayRetrievalException.notFound(RelayRetrievalException.DELIVERY_NOT_FOUND,
                                "Livraison introuvable : " + delivery.getId(), e);
                    }
                    if (e instanceof com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryDomainException
                            || e instanceof IllegalStateException) {
                        return RelayRetrievalException.conflict(RelayRetrievalException.DELIVERY_NOT_AT_RELAY,
                                "La livraison n'est pas en attente au point relais : " + e.getMessage(), e);
                    }
                    return e;
                })
                .then();
    }

    /** Step 3 refusals: unknown entry → 404, already picked up → 409; anything else stays an internal failure. */
    private static Throwable inventoryRefusal(Throwable e, RelayDeposit deposit) {
        if (e instanceof com.yowyob.tiibntick.core.inventory.domain.exception.HubPackageNotFoundException) {
            return RelayRetrievalException.notFound(RelayRetrievalException.RELAY_DEPOSIT_NOT_FOUND,
                    "Colis introuvable dans l'inventaire du relais : " + deposit.getPacketId(), e);
        }
        if (e instanceof IllegalStateException) {
            return RelayRetrievalException.conflict(RelayRetrievalException.ALREADY_RETRIEVED,
                    "Ce colis a déjà été retiré.", e);
        }
        return e;
    }

    /**
     * Storage-fee collection + custody blockchain anchoring + evaluation notifications.
     * Runs only after the deposit is durably RETRIEVED — see {@link #markAsRetrieved}.
     * Best-effort: failures are logged at ERROR for reconciliation but never propagate.
     */
    private Mono<Void> postRetrievalBestEffortTail(RelayDeposit saved, Instant retrievedTime) {
        LocalDateTime retrievedLdt = LocalDateTime.ofInstant(retrievedTime, java.time.ZoneOffset.UTC);

        String pocHash = CustodyTransferRecord.computePocHash(
                saved.getPacketId().toString(),
                saved.getRelayPointId().toString(),
                saved.getClientId().toString(),
                CustodyTransferType.TRANSFER_TO_RECIPIENT.name(),
                retrievedLdt.toString(),
                null, null);

        CustodyTransferRecord record = new CustodyTransferRecord(
                UUID.randomUUID().toString(),
                saved.getPacketId().toString(),
                null,
                "default",
                saved.getRelayPointId().toString(),
                saved.getClientId().toString(),
                CustodyTransferType.TRANSFER_TO_RECIPIENT,
                null,
                retrievedLdt);
        record.setPocHash(pocHash);

        Mono<Void> blockchainRetrieval = custodyTransferUseCase.record(record)
                .doOnSuccess(txHash -> log.info(
                        "Blockchain: Relay deposit RETRIEVED — deposit={}, txHash={}", saved.getId(), txHash))
                .doOnError(e -> log.error(
                        "Blockchain: failed to anchor retrieval for deposit {} — best-effort, not blocking (ADR-018)",
                        saved.getId(), e))
                .onErrorResume(e -> Mono.empty())
                .then();

        Mono<String> paymentMethodMono = deliveryNeedRepository
                .findById(saved.getPacketId())
                .map(need -> need.getPaymentMethod() != null ? need.getPaymentMethod() : "UNKNOWN")
                .defaultIfEmpty("ORANGE_MONEY");

        Mono<Void> payment = paymentMethodMono
                .flatMap(paymentMethod -> processRelayPayment(saved, paymentMethod))
                .doOnError(e -> log.error(
                        "Storage-fee payment FAILED for already-retrieved deposit {} — "
                                + "requires manual reconciliation, not blocking the retrieval response",
                        saved.getId(), e))
                .onErrorResume(e -> Mono.empty());

        return Mono.when(blockchainRetrieval, payment)
                .then(triggerEvaluationNotifications(saved));
    }

    private Mono<GofpRelayPoint> resolveRelayPoint(UUID relayPointId) {
        return gofpRelayPointRepository.findByCoreRelayPointId(relayPointId)
                .switchIfEmpty(gofpRelayPointRepository.findById(relayPointId))
                .switchIfEmpty(Mono.error(new IllegalArgumentException(
                        "GofpRelayPoint not found for id/coreId: " + relayPointId)));
    }

    private Mono<Void> bumpDepositCounters(GofpRelayPoint rp) {
        rp.setTotalDeposits(rp.getTotalDeposits() == null ? 1 : rp.getTotalDeposits() + 1);
        rp.setDepositsUsed(rp.getDepositsUsed() == null ? 1 : rp.getDepositsUsed() + 1);
        rp.setUpdatedAt(Instant.now());
        return gofpRelayPointRepository.save(rp).then();
    }

    /**
     * Kernel wallet migration: the Core no longer moves the storage fee. It records the
     * settlement and the platform commission:
     * <ul>
     *   <li>CASH — the relay owner collected the fee in cash → {@code CASH_COLLECTED}, commission DUE;</li>
     *   <li>digital — the fee is <b>not</b> transferred by the Core (the relay owner has no stored
     *       Kernel receive code yet, see docs/audits/remediation/kernel-wallet-migration.md) →
     *       recorded {@code UNPAID} with a greppable {@code RELAY_FEE_NOT_TRANSFERRED} marker.</li>
     * </ul>
     */
    private Mono<Void> processRelayPayment(RelayDeposit deposit, String paymentMethod) {
        return gofpRelayPointRepository.findByCoreRelayPointId(deposit.getRelayPointId())
                .switchIfEmpty(gofpRelayPointRepository.findById(deposit.getRelayPointId()))
                .flatMap(rp -> {
                    boolean hasBase = deposit.getStorageFee() != null && deposit.getStorageFee() > 0;
                    if (rp.getCoreFreelancerId() == null) {
                        if (!hasBase && relayFees == null) {
                            return Mono.<Void>empty();
                        }
                        log.error("Relay point {} has no freelancer owner — cannot record storage fee",
                                rp.getId());
                        return Mono.error(new IllegalStateException(
                                "Relay point owner missing for settlement: " + rp.getId()));
                    }

                    UUID ownerId = rp.getCoreFreelancerId();
                    boolean cash = "CASH".equalsIgnoreCase(paymentMethod);

                    return amountDue(deposit, rp, ownerId, paymentMethod).flatMap(due -> {
                        if (due.signum() <= 0) {
                            return Mono.<Void>empty();
                        }
                        return relayPointSubscriptionRepository.findByRelayPointId(rp.getCoreRelayPointId())
                                .map(sub -> sub.getSubscriptionType().getCommissionPercent() / 100.0)
                                .defaultIfEmpty(RelayPointSubscriptionType.BASIC.getCommissionPercent() / 100.0)
                                .flatMap(commissionRate -> settlements.record(new RecordSettlementCommand(
                                                TenantContextHolder.PLATFORM_TENANT, "RELAY_DEPOSIT", deposit.getId(),
                                                deposit.getClientId(), ownerId, due,
                                                deposit.getCurrency() != null ? deposit.getCurrency() : "XAF",
                                                cash ? SettlementMethod.CASH : SettlementMethod.WALLET_TRANSFER,
                                                cash ? SettlementStatus.CASH_COLLECTED : SettlementStatus.UNPAID,
                                                null,
                                                java.math.BigDecimal.valueOf(commissionRate)))
                                        .doOnSuccess(st -> {
                                            if (cash) {
                                                log.info("Relay storage fee {} collected in cash by owner {} — "
                                                        + "commission {} due", deposit.getId(), ownerId,
                                                        st.getCommissionAmount());
                                            } else {
                                                log.warn("RELAY_FEE_NOT_TRANSFERRED deposit={} owner={} amount={} — "
                                                        + "digital storage fee is not moved by the Core any more; "
                                                        + "it is on the board of unpaid settlements",
                                                        deposit.getId(), ownerId, due);
                                            }
                                        })
                                        .doOnError(e -> log.error(
                                                "Settlement recording FAILED for deposit {} — propagating",
                                                deposit.getId(), e))
                                        .then());
                    });
                });
    }

    /**
     * D-367 — what the relay is owed for this deposit: the fee agreed at the deposit plus, from the relay's own tariff,
     * the custody beyond the grace period and the penalty for the days kept past the end of the storage. The breakdown is
     * kept by the wallet. Without the wallet bean, or when the tariff or the dates cannot be read, only the fee agreed
     * at the deposit.
     */
    private Mono<java.math.BigDecimal> amountDue(RelayDeposit deposit, GofpRelayPoint rp, UUID ownerId,
                                                 String paymentMethod) {
        java.math.BigDecimal base = deposit.getStorageFee() == null || deposit.getStorageFee() <= 0
                ? java.math.BigDecimal.ZERO
                : java.math.BigDecimal.valueOf(deposit.getStorageFee()).setScale(2, java.math.RoundingMode.HALF_UP);
        if (relayFees == null || pricing == null) {
            return Mono.just(base);
        }
        Mono<com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayPointPricingPolicy> policy =
                pricing.getPolicy(rp.getId())
                        .switchIfEmpty(Mono.defer(() -> rp.getCoreRelayPointId() == null ? Mono.empty()
                                : pricing.getPolicy(rp.getCoreRelayPointId())));
        Mono<java.util.Optional<IDeliveryLifecyclePort.CoreDeliveryState>> state = deliveryRepository
                .findByDeliveryNeedId(deposit.getPacketId())
                .switchIfEmpty(deliveryRepository.findByAnnouncementId(deposit.getPacketId()))
                .switchIfEmpty(Mono.defer(() -> deliveryRepository.findByParcelId(deposit.getPacketId())))
                .flatMap(d -> lifecycle.findStateAnyTenant(d.getId()))
                .map(java.util.Optional::of)
                .onErrorResume(e -> {
                    log.warn("Storage end of deposit {} unreadable: {}", deposit.getId(), e.toString());
                    return Mono.just(java.util.Optional.empty());
                })
                .defaultIfEmpty(java.util.Optional.empty());
        return Mono.zip(policy.map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()), state)
                .flatMap(t -> {
                    var pol = t.getT1();
                    Instant expires = t.getT2().map(IDeliveryLifecyclePort.CoreDeliveryState::relayStorageExpiresAt)
                            .orElse(null);
                    var tariff = pol.map(p -> new com.yowyob.tiibntick.core.billing.wallet.application.service
                            .RelayFeeService.Tariff(
                            p.getPricePerDay() == null ? null : java.math.BigDecimal.valueOf(p.getPricePerDay()),
                            p.getGracePeriodDays() == null ? 0 : p.getGracePeriodDays(),
                            p.getPenaltyPerDay() == null ? null : java.math.BigDecimal.valueOf(p.getPenaltyPerDay())))
                            .orElse(null);
                    Instant retrieved = deposit.getRetrievedAt() != null ? deposit.getRetrievedAt() : Instant.now();
                    return relayFees.record(TenantContextHolder.PLATFORM_TENANT, deposit.getId(),
                                    t.getT2().map(IDeliveryLifecyclePort.CoreDeliveryState::deliveryId).orElse(null),
                                    rp.getCoreRelayPointId() != null ? rp.getCoreRelayPointId() : rp.getId(), ownerId,
                                    deposit.getClientId(), deposit.getCreatedAt(), retrieved, expires, tariff, base,
                                    deposit.getCurrency(), paymentMethod)
                            .map(fee -> fee.total().setScale(2, java.math.RoundingMode.HALF_UP));
                })
                .onErrorResume(e -> {
                    log.error("Custody fee of deposit {} could not be computed — only the fee agreed at the deposit is "
                            + "settled: {}", deposit.getId(), e.toString());
                    return Mono.just(base);
                });
    }

    private Mono<Void> triggerEvaluationNotifications(RelayDeposit deposit) {
        Mono<GofpUser> clientMono = gofpUserRepository.findByCoreUserId(deposit.getClientId())
                .switchIfEmpty(gofpUserRepository.findById(deposit.getClientId()));

        Mono<GofpRelayPoint> rpMono = gofpRelayPointRepository.findByCoreRelayPointId(deposit.getRelayPointId())
                .switchIfEmpty(gofpRelayPointRepository.findById(deposit.getRelayPointId()));

        return Mono.zip(clientMono.defaultIfEmpty(new GofpUser()), rpMono.defaultIfEmpty(new GofpRelayPoint()))
                .flatMap(tuple -> {
                    GofpUser client = tuple.getT1();
                    GofpRelayPoint rp = tuple.getT2();

                    String rpName = (rp.getName() != null && !rp.getName().isBlank())
                            ? rp.getName() : "Point Relais";

                    Mono<Void> clientNotif = Mono.empty();
                    UUID clientPersonId = client.getCoreUserId() != null ? client.getCoreUserId() : client.getId();
                    if (clientPersonId != null) {
                        clientNotif = notificationService.sendEvaluationRequest(
                                clientPersonId,
                                client.getEmail(),
                                GofpNotificationTemplates.EVALUATION_CLIENT_PICKUP,
                                java.util.Map.of("relayName", rpName));
                    }

                    Mono<Void> rpNotif = Mono.empty();
                    if (rp.getCoreFreelancerId() != null) {
                        rpNotif = notificationService.sendEvaluationRequest(
                                rp.getCoreFreelancerId(),
                                rp.getOwnerEmail(),
                                GofpNotificationTemplates.EVALUATION_RELAY_HANDOVER,
                                java.util.Map.of());
                    }

                    return Mono.when(clientNotif, rpNotif)
                            .doOnError(e -> log.error(
                                    "Failed evaluation notifications after retrieval deposit={} — best-effort",
                                    deposit.getId(), e))
                            .onErrorResume(e -> Mono.empty());
                });
    }
}
