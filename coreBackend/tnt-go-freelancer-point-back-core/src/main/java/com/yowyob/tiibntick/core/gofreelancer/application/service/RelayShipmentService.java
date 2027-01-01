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
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointShipmentRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointShipment;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Collectors;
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
    private final GofpRelayPointShipmentRepository links;

    /** The caller's current point and its owner's account, once the caller holds {@code needed} on that point. */
    private record Scope(GofpRelayPoint point, UUID owner) {}

    private Mono<Scope> scope(TntSecurityContext ctx, Predicate<RelayPointAccessGuard.Authority> needed) {
        return guard.currentWith(ctx, needed)
                .switchIfEmpty(Mono.error(RelayTeamException.noRelayPoint()))
                .flatMap(rp -> guard.ownerUserId(rp).map(owner -> new Scope(rp, owner)));
    }

    private static final Predicate<RelayPointAccessGuard.Authority> CAN_CREATE =
            a -> a.hasPermission("relay-point-shipment", "create");
    private static final Predicate<RelayPointAccessGuard.Authority> CAN_SELECT =
            a -> a.hasPermission("relay-point-shipment", "select");

    /**
     * The shipments of the point (D-415): the announcements taken at <em>this</em> point. The owner's other announcements
     * (his Go ones, or another of his points') share the client account but are not linked here, so they are not listed.
     */
    public Flux<AnnouncementResponseDTO> list(TntSecurityContext ctx) {
        return scope(ctx, CAN_CREATE.or(CAN_SELECT)).flatMapMany(s -> links.findByRelayPointId(s.point().getId())
                .map(GofpRelayPointShipment::getAnnouncementId).collect(Collectors.toSet())
                .flatMapMany(linked -> linked.isEmpty() ? Flux.<AnnouncementResponseDTO>empty()
                        : announcements.getAnnouncementsByClientId(s.owner()).filter(a -> linked.contains(a.getId()))));
    }

    /** Quote mode: publishes an announcement whose client is the owner, and links it to this point. */
    public Mono<AnnouncementResponseDTO> createAnnouncement(TntSecurityContext ctx, AnnouncementRequestDTO request) {
        return scope(ctx, CAN_CREATE).flatMap(s -> {
            request.setClientId(s.owner());
            return announcements.createAnnouncementForRelayPoint(request)
                    .flatMap(created -> link(s, ctx, created.getId(), null).thenReturn(created));
        });
    }

    /** Fixed-price (Go) mode: creates a delivery need owned by the owner; its announcement is linked to this point. */
    public Mono<DeliveryNeedResponseDTO> createDeliveryNeed(TntSecurityContext ctx, DeliveryNeedRequestDTO request) {
        return scope(ctx, CAN_CREATE).flatMap(s -> deliveryNeeds.createDeliveryNeed(request, s.owner())
                .flatMap(created -> created.getAnnouncementId() == null ? Mono.just(created)
                        : link(s, ctx, created.getAnnouncementId(), created.getId()).thenReturn(created)));
    }

    private Mono<GofpRelayPointShipment> link(Scope s, TntSecurityContext ctx, UUID announcementId, UUID needId) {
        return links.save(GofpRelayPointShipment.builder().relayPointId(s.point().getId()).announcementId(announcementId)
                .needId(needId).createdBy(ctx == null ? null : ctx.userId()).createdAt(Instant.now()).build());
    }

    /** The applications to one shipment of the point. */
    public Flux<SubscriptionResponseDTO> responses(TntSecurityContext ctx, UUID announcementId) {
        return scope(ctx, CAN_SELECT).flatMap(s -> ofPoint(s, announcementId))
                .flatMapMany(a -> announcements.getSubscriptionsForAnnouncement(announcementId));
    }

    /** First step of the paid choice: the payment intent (the code goes to the owner). */
    public Mono<SelectionChallengeResponse> challenge(TntSecurityContext ctx, UUID announcementId, UUID responseId,
                                                      String paymentMode) {
        return scope(ctx, CAN_SELECT).flatMap(s -> ofPoint(s, announcementId)
                .then(Mono.defer(() -> selection.challenge(announcementId, responseId, s.owner(), paymentMode))));
    }

    /** Second step: secures the price then elects the courier. */
    public Mono<SelectionConfirmResponse> confirm(TntSecurityContext ctx, UUID announcementId, UUID responseId,
                                                  SelectionConfirmRequest body) {
        return scope(ctx, CAN_SELECT).flatMap(s -> ofPoint(s, announcementId)
                .then(Mono.defer(() -> selection.confirm(announcementId, responseId, s.owner(), body.intentId(),
                        body.challengeToken(), body.code(), body.guaranteeChallengeToken(), body.guaranteeCode()))));
    }

    /**
     * The announcement, when it was taken at this relay point (403 otherwise, 404 when unknown): published for the
     * owner <em>and</em> linked to the point, so the owner's Go announcements cannot be read or paid from here.
     */
    private Mono<AnnouncementResponseDTO> ofPoint(Scope s, UUID announcementId) {
        return announcements.getAnnouncement(announcementId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Shipment not found: " + announcementId)))
                .flatMap(a -> s.owner().equals(a.getClientId())
                        ? links.existsAt(s.point().getId(), announcementId).flatMap(here -> here
                                ? Mono.just(a)
                                : Mono.<AnnouncementResponseDTO>error(new AccessDeniedException(
                                        "This shipment does not belong to this relay point")))
                        : Mono.<AnnouncementResponseDTO>error(new AccessDeniedException(
                                "This shipment does not belong to this relay point")));
    }
}
