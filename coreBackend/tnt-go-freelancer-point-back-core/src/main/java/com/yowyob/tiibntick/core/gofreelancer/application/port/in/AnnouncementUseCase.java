package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.RespondAnnouncementRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.SubscriptionResponseDTO;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Inbound port for announcement management use cases.
 * Orchestrates {@code DeliveryAnnouncementUseCase} / {@code DeliveryQueryUseCase}
 * (tnt-delivery-core) — GOFP does not own a second announcement lifecycle.
 *
 * @author MANFOUO BRAUN
 */
public interface AnnouncementUseCase {

    /** Publishes via delivery-core ({@code publishAnnouncement}). */
    Mono<AnnouncementResponseDTO> createAnnouncement(AnnouncementRequestDTO request);

    /**
     * Same as {@link #createAnnouncement} for a shipment taken at a relay point's counter on behalf of its owner. The
     * caller's authority is NOT checked here with a global role: {@code RelayShipmentService} has already checked
     * {@code relay-point-shipment:create} on that relay point, which is the only thing that lets an employee do this.
     */
    Mono<AnnouncementResponseDTO> createAnnouncementForRelayPoint(AnnouncementRequestDTO request);

    Flux<AnnouncementResponseDTO> getAllAnnouncements();

    /** Annonces ouvertes visibles d'un livreur situé par {@code criteria}. */
    Flux<AnnouncementResponseDTO> getNearbyAnnouncements(
            com.yowyob.tiibntick.core.gofreelancer.application.port.in.query.NearbyCriteria criteria);

    /**
     * Lot C-54 — the same, minus the announcements that require a vehicle category the viewer (core
     * user id of the courier) does not drive. Default: no filter.
     */
    default Flux<AnnouncementResponseDTO> getNearbyAnnouncementsFor(
            com.yowyob.tiibntick.core.gofreelancer.application.port.in.query.NearbyCriteria criteria,
            UUID viewerUserId) {
        return getNearbyAnnouncements(criteria);
    }

    Mono<AnnouncementResponseDTO> getAnnouncement(UUID id);

    /**
     * Candidate-asymmetric view: other freelancers' proposed prices are redacted.
     */
    Mono<AnnouncementResponseDTO> getAnnouncementForCandidate(UUID id, UUID viewerFreelancerId);

    Flux<AnnouncementResponseDTO> getAnnouncementsByClientId(UUID clientId);

    /** @deprecated Local update path — prefer cancel + republish via delivery-core. */
    @Deprecated
    Mono<AnnouncementResponseDTO> updateAnnouncement(UUID id, AnnouncementRequestDTO request);

    Mono<Void> deleteAnnouncement(UUID id);

    /**
     * Idempotent re-publish hook (announcement already created as published by create).
     * Kept for REST compatibility — returns current delivery-core state.
     */
    Mono<AnnouncementResponseDTO> publishAnnouncement(UUID id);

    /**
     * Freelancer responds / subscribes via delivery-core {@code respondToAnnouncement}.
     * Enforces quota via {@code FreelancerQuotaService}.
     */
    Mono<AnnouncementResponseDTO> respondToAnnouncement(UUID announcementId, RespondAnnouncementRequestDTO request);

    /** @deprecated Prefer {@link #respondToAnnouncement}. */
    @Deprecated
    Mono<Void> initiateSubscription(UUID announcementId, UUID freelancerId);

    Flux<SubscriptionResponseDTO> getSubscriptionsForAnnouncement(UUID announcementId);

    /**
     * Client selects a response via delivery-core {@code selectResponse} (by responseId). Without payment: the
     * client pays afterwards ({@code /api/v1/deliveries/{id}/payment}); the paid selection is
     * {@code SelectionPaymentService} (lot L5).
     */
    Mono<AnnouncementResponseDTO> assignResponse(UUID announcementId, UUID clientId, UUID responseId);

    /**
     * Same, the delivery being created with {@code deliveryId} (lot L5: chosen when the payment was secured at
     * selection, see {@code SelectionPaymentService}).
     */
    Mono<AnnouncementResponseDTO> assignResponse(UUID announcementId, UUID clientId, UUID responseId,
                                                 UUID deliveryId);

    /** @deprecated Prefer {@link #assignResponse} with responseId. */
    @Deprecated
    Mono<AnnouncementResponseDTO> assignFreelancer(UUID announcementId, UUID freelancerId);

    Flux<AnnouncementResponseDTO> getSubscriptionsByFreelancerId(UUID freelancerId);
}
