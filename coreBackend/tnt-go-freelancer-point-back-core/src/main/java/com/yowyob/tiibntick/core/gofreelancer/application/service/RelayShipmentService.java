package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryNeedRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.DeliveryNeedResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.SubscriptionResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AnnouncementUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.DeliveryNeedUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.dto.DeliveryPaymentDtos.SelectionChallengeResponse;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.dto.DeliveryPaymentDtos.SelectionConfirmRequest;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.dto.DeliveryPaymentDtos.SelectionConfirmResponse;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.RelayTeamException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.function.Predicate;

/**
 * Shipments taken at the counter of a relay point (decision D-230): the team creates them, the owner and the managers
 * pay. The <b>client and payer is always the owner's account</b> (never the employee's, never a body field), so the
 * shipment, its escrow and the confirmation code of the payment all belong to the owner; a manager starts the
 * payment, the owner reads out the code that the Kernel sends him. The caller's authority is checked on his
 * current relay point with {@code relay-point-shipment:create} (create, read) or {@code relay-point-shipment:select}
 * (read the applications, choose and pay a courier); the permissions are literals at the call sites.
 */
@Service
@RequiredArgsConstructor
public class RelayShipmentService {

    private final RelayPointAccessGuard guard;
    private final AnnouncementUseCase announcements;
    private final DeliveryNeedUseCase deliveryNeeds;
    private final SelectionPaymentService selection;

    /** The owner's account, once the caller holds {@code needed} on his current relay point. */
    private Mono<UUID> owner(TntSecurityContext ctx, Predicate<RelayPointAccessGuard.Authority> needed) {
        return guard.currentWith(ctx, needed)
                .switchIfEmpty(Mono.error(RelayTeamException.noRelayPoint()))
                .flatMap(guard::ownerUserId);
    }

    private static final Predicate<RelayPointAccessGuard.Authority> CAN_CREATE =
            a -> a.hasPermission("relay-point-shipment", "create");
    private static final Predicate<RelayPointAccessGuard.Authority> CAN_SELECT =
            a -> a.hasPermission("relay-point-shipment", "select");

    /** The shipments of the point: the announcements published for its owner. */
    public Flux<AnnouncementResponseDTO> list(TntSecurityContext ctx) {
        return owner(ctx, CAN_CREATE.or(CAN_SELECT)).flatMapMany(announcements::getAnnouncementsByClientId);
    }

    /** Quote mode: publishes an announcement whose client is the owner. */
    public Mono<AnnouncementResponseDTO> createAnnouncement(TntSecurityContext ctx, AnnouncementRequestDTO request) {
        return owner(ctx, CAN_CREATE).flatMap(owner -> {
            request.setClientId(owner);
            return announcements.createAnnouncementForRelayPoint(request);
        });
    }

    /** Fixed-price (Go) mode: creates a delivery need owned by the owner. */
    public Mono<DeliveryNeedResponseDTO> createDeliveryNeed(TntSecurityContext ctx, DeliveryNeedRequestDTO request) {
        return owner(ctx, CAN_CREATE).flatMap(owner -> deliveryNeeds.createDeliveryNeed(request, owner));
    }

    /** The applications to one shipment of the point. */
    public Flux<SubscriptionResponseDTO> responses(TntSecurityContext ctx, UUID announcementId) {
        return owner(ctx, CAN_SELECT).flatMap(owner -> ofOwner(owner, announcementId))
                .flatMapMany(a -> announcements.getSubscriptionsForAnnouncement(announcementId));
    }

    /** First step of the paid choice: the payment intent (the code goes to the owner). */
    public Mono<SelectionChallengeResponse> challenge(TntSecurityContext ctx, UUID announcementId, UUID responseId,
                                                      String paymentMode) {
        return owner(ctx, CAN_SELECT).flatMap(owner -> ofOwner(owner, announcementId)
                .then(Mono.defer(() -> selection.challenge(announcementId, responseId, owner, paymentMode))));
    }

    /** Second step: secures the price then elects the courier. */
    public Mono<SelectionConfirmResponse> confirm(TntSecurityContext ctx, UUID announcementId, UUID responseId,
                                                  SelectionConfirmRequest body) {
        return owner(ctx, CAN_SELECT).flatMap(owner -> ofOwner(owner, announcementId)
                .then(Mono.defer(() -> selection.confirm(announcementId, responseId, owner, body.intentId(),
                        body.challengeToken(), body.code(), body.guaranteeChallengeToken(), body.guaranteeCode()))));
    }

    /** The announcement, when it was published for this owner (403 otherwise, 404 when unknown). */
    private Mono<AnnouncementResponseDTO> ofOwner(UUID owner, UUID announcementId) {
        return announcements.getAnnouncement(announcementId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Shipment not found: " + announcementId)))
                .flatMap(a -> owner.equals(a.getClientId())
                        ? Mono.just(a)
                        : Mono.<AnnouncementResponseDTO>error(new AccessDeniedException(
                                "This shipment does not belong to this relay point")));
    }
}
