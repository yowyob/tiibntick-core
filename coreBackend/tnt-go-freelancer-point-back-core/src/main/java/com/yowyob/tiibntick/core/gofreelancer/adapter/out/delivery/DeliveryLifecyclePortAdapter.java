package com.yowyob.tiibntick.core.gofreelancer.adapter.out.delivery;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryLifecycleUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CancelDeliveryCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CompleteDeliveryCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.ConfirmPickupCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.DepositAtRelayHubCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.StartFinalLegCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.RecordFailedAttemptCommand;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryFailureReason;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.RecordAgreedTermsCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.ResumeFromRelayHubCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.StartTransitCommand;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort;
import com.yowyob.tiibntick.core.gofreelancer.application.service.TenantContextHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.UUID;

/**
 * Drives {@code tnt-delivery-core}'s lifecycle use cases on behalf of gofp. The core validates each
 * transition against its state machine (an illegal one surfaces as an
 * {@code InvalidDeliveryStateTransitionException}) and publishes the resulting mission events.
 */
@Component
@RequiredArgsConstructor
public class DeliveryLifecyclePortAdapter implements IDeliveryLifecyclePort {

    private final DeliveryLifecycleUseCase lifecycle;
    private final DeliveryQueryUseCase query;

    /**
     * A delivery is addressed by its own id, which is unique across the platform: the tenant the caller computed (the
     * market tenant, D-208) only decides where a NEW row goes. For a delivery that already exists, its real tenant
     * wins, so a row left in another tenant (older data, a mission mirrored from an agency) is still found and driven
     * instead of answering « not found ».
     */
    private Mono<UUID> tenantFor(UUID passed, UUID deliveryId) {
        UUID fallback = passed != null ? passed : TenantContextHolder.marketTenant();
        return query.findDeliveryTenantId(deliveryId).defaultIfEmpty(fallback);
    }

    @Override
    public Mono<CoreDeliveryState> findState(UUID tenantId, UUID deliveryId) {
        return tenantFor(tenantId, deliveryId).flatMap(t -> query.findDeliveryById(t, deliveryId))
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Mono<CoreDeliveryState> findStateAnyTenant(UUID deliveryId) {
        return query.findDeliveryByIdAnyTenant(deliveryId).map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Flux<CoreDeliveryState> findStatesByParcelAnyTenant(UUID parcelId) {
        return query.findDeliveriesByParcelIdAnyTenant(parcelId).map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Flux<CoreDeliveryState> findByDeliveryPerson(UUID tenantId, UUID deliveryPersonId) {
        // A courier's missions are the courier's, whatever the tenant each one was created in.
        return findByDeliveryPersonAnyTenant(deliveryPersonId);
    }

    @Override
    public Flux<CoreDeliveryState> findByDeliveryPersonAnyTenant(UUID deliveryPersonId) {
        return query.findDeliveriesByDeliveryPersonAnyTenant(deliveryPersonId)
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Flux<CoreDeliveryState> findByStatus(UUID tenantId, DeliveryStatus status) {
        return query.findDeliveriesByStatus(tenantId, status).map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Mono<Long> countUnfinished(UUID tenantId, Collection<UUID> deliveryPersonIds) {
        return Flux.fromIterable(deliveryPersonIds)
                .distinct()
                // A courier's load is the same whatever the tenant of the deliveries: one working for a client of
                // another tenant is just as busy.
                .flatMap(id -> query.findDeliveriesByDeliveryPersonAnyTenant(id)
                        .filter(d -> d.getStatus() != null && !d.getStatus().isTerminal())
                        .count())
                .reduce(0L, Long::sum);
    }

    @Override
    public Mono<Long> countDelivered(UUID tenantId, Collection<UUID> deliveryPersonIds) {
        return Flux.fromIterable(deliveryPersonIds)
                .distinct()
                .flatMap(id -> query.findDeliveriesByDeliveryPersonAnyTenant(id)
                        .filter(d -> d.getStatus() == DeliveryStatus.DELIVERED)
                        .count())
                .reduce(0L, Long::sum);
    }

    @Override
    public Mono<CoreDeliveryState> recordAgreedTerms(UUID tenantId, UUID deliveryId, BigDecimal amount,
                                                     String currency, Instant pickupWindowStart,
                                                     Instant pickupWindowEnd, Instant deliveryWindowStart,
                                                     Instant deliveryWindowEnd) {
        return tenantFor(tenantId, deliveryId).flatMap(t -> lifecycle.recordAgreedTerms(
                        new RecordAgreedTermsCommand(t, deliveryId, amount, currency, pickupWindowStart,
                                pickupWindowEnd, deliveryWindowStart, deliveryWindowEnd)))
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Mono<CoreDeliveryState> redirect(UUID tenantId, UUID deliveryId, com.yowyob.tiibntick.common.vo.Address newAddress) {
        return tenantFor(tenantId, deliveryId).flatMap(t -> lifecycle.redirect(
                        new com.yowyob.tiibntick.core.delivery.application.port.in.command.RedirectDeliveryCommand(t, deliveryId,
                                DeliveryAnnouncementPortAdapter.toDeliveryAddress(newAddress, "Delivery"))))
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Mono<CoreDeliveryState> confirmPickup(UUID tenantId, UUID deliveryId, UUID deliveryPersonId) {
        return tenantFor(tenantId, deliveryId)
                .flatMap(t -> lifecycle.confirmPickup(new ConfirmPickupCommand(t, deliveryId, deliveryPersonId)))
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Mono<CoreDeliveryState> startOrResumeTransit(UUID tenantId, UUID deliveryId, UUID deliveryPersonId) {
        return tenantFor(tenantId, deliveryId).flatMap(t -> query.findDeliveryById(t, deliveryId)
                        .flatMap(current -> current.getStatus() == DeliveryStatus.AT_RELAY_HUB
                                ? lifecycle.resumeFromRelayHub(
                                        new ResumeFromRelayHubCommand(t, deliveryId, deliveryPersonId))
                                : lifecycle.startTransit(
                                        new StartTransitCommand(t, deliveryId, deliveryPersonId, null))))
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Mono<CoreDeliveryState> depositAtRelayHub(UUID tenantId, UUID deliveryId, UUID deliveryPersonId,
                                                     UUID relayHubId, Integer requestedStorageDays) {
        return tenantFor(tenantId, deliveryId).flatMap(t -> lifecycle.depositAtRelayHub(
                        new DepositAtRelayHubCommand(t, deliveryId, deliveryPersonId, relayHubId, null,
                                requestedStorageDays)))
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Mono<CoreDeliveryState> startFinalLeg(UUID tenantId, UUID deliveryId, UUID deliveryPersonId) {
        return tenantFor(tenantId, deliveryId)
                .flatMap(t -> lifecycle.startFinalLeg(new StartFinalLegCommand(t, deliveryId, deliveryPersonId)))
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Mono<CoreDeliveryState> complete(UUID tenantId, UUID deliveryId, UUID deliveryPersonId) {
        return complete(tenantId, deliveryId, deliveryPersonId, ProofInput.none());
    }

    /** D-371 — the proof of the hand-over (files, position) goes to the Core with the closure, source {@code GO}. */
    @Override
    public Mono<CoreDeliveryState> complete(UUID tenantId, UUID deliveryId, UUID deliveryPersonId, ProofInput proof) {
        ProofInput p = proof == null ? ProofInput.none() : proof;
        boolean position = p.latitude() != null && p.longitude() != null;
        return tenantFor(tenantId, deliveryId).flatMap(t -> lifecycle.completeDelivery(new CompleteDeliveryCommand(
                        t, deliveryId, deliveryPersonId, null, null, null,
                        position ? p.latitude() : null, position ? p.longitude() : null,
                        p.photoFileId(), null, p.signatureFileId(), "GO")))
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Mono<CoreDeliveryState> recordFailedAttempt(UUID tenantId, UUID deliveryId, UUID deliveryPersonId,
                                                       DeliveryFailureReason reason) {
        return tenantFor(tenantId, deliveryId).flatMap(t -> lifecycle.recordFailedAttempt(
                        new RecordFailedAttemptCommand(t, deliveryId, deliveryPersonId, reason)))
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    @Override
    public Mono<CoreDeliveryState> cancel(UUID tenantId, UUID deliveryId, UUID requesterId, String reason) {
        return tenantFor(tenantId, deliveryId)
                .flatMap(t -> lifecycle.cancelDelivery(new CancelDeliveryCommand(t, deliveryId, requesterId, reason)))
                .map(DeliveryLifecyclePortAdapter::toState);
    }

    private static CoreDeliveryState toState(Delivery d) {
        var parcel = d.getParcel();
        var spec = parcel != null ? parcel.getSpecification() : null;
        Double volumeM3 = spec != null
                ? spec.widthCm() * spec.heightCm() * spec.lengthCm() / 1_000_000.0 : null;
        return new CoreDeliveryState(d.getId(), d.getStatus().name(), d.getTrackingCode(),
                d.getDeliveryPersonId(), d.getActualPickupTime(), d.getActualDeliveryTime(),
                d.getAgreedAmount(), d.getAgreedCurrency(),
                d.getPickupWindowStart(), d.getPickupWindowEnd(),
                d.getDeliveryWindowStart(), d.getDeliveryWindowEnd(),
                d.getAnnouncementId(), parcel != null ? parcel.getId() : null, volumeM3,
                d.getRelayStorageDays(), d.getRelayStorageExpiresAt(), d.isAtDestinationHub(),
                new CoreDeliveryState.StorageReminders(d.getFirstEarlyReminderAt(), d.getSecondEarlyReminderAt(),
                        d.getStorageEarlyReminders(), d.getStorageReminderAt(), d.getStorageReminderSentAt()));
    }
}
