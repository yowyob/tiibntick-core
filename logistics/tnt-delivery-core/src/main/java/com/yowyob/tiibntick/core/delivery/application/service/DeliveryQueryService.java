package com.yowyob.tiibntick.core.delivery.application.service;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryAnnouncementRepository;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryPersonRepository;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.delivery.domain.exception.AnnouncementNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.DeliveryAnnouncement;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Application service for delivery and announcement read operations.
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryQueryService implements DeliveryQueryUseCase {

    private final DeliveryRepository deliveryRepository;
    private final DeliveryAnnouncementRepository announcementRepository;
    private final DeliveryPersonRepository deliveryPersonRepository;

    @Override
    public Mono<UUID> findDeliveryTenantId(UUID deliveryId) {
        return deliveryRepository.findByIdNoTenant(deliveryId).map(Delivery::getTenantId);
    }

    @Override
    public Mono<Delivery> findDeliveryById(UUID tenantId, UUID deliveryId) {
        return deliveryRepository.findById(tenantId, deliveryId)
                .switchIfEmpty(Mono.error(new DeliveryNotFoundException(deliveryId)));
    }

    @Override
    public Mono<Delivery> findDeliveryByIdAnyTenant(UUID deliveryId) {
        return deliveryRepository.findByIdNoTenant(deliveryId);
    }

    @Override
    public Flux<Delivery> findDeliveriesByParcelIdAnyTenant(UUID parcelId) {
        return parcelId == null ? Flux.empty() : deliveryRepository.findByParcelIdNoTenant(parcelId);
    }

    @Override
    public Mono<Delivery> findByTrackingCode(String trackingCode) {
        return deliveryRepository.findByTrackingCode(trackingCode)
                .switchIfEmpty(Mono.error(new DeliveryNotFoundException(trackingCode)));
    }

    /** Optional so that the service stays constructible without it; Spring always injects it. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.yowyob.tiibntick.core.delivery.application.port.out.ParcelRepository parcelRepository;

    @Override
    public Mono<com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Parcel> findParcelByTrackingCode(
            String trackingCode) {
        return parcelRepository == null ? Mono.empty() : parcelRepository.findByTrackingCode(
                com.yowyob.tiibntick.core.delivery.domain.model.valueobject.TrackingCode.normalize(trackingCode));
    }

    @Override
    public reactor.core.publisher.Flux<Delivery> findHistoryByTrackingCode(String trackingCode) {
        return deliveryRepository.findHistoryByTrackingCode(
                com.yowyob.tiibntick.core.delivery.domain.model.valueobject.TrackingCode.normalize(trackingCode));
    }

    @Override
    public Flux<Delivery> findDeliveriesBySender(UUID tenantId, UUID senderId) {
        return deliveryRepository.findBySenderId(tenantId, senderId);
    }

    @Override
    public Flux<Delivery> findDeliveriesByDeliveryPerson(UUID tenantId, UUID deliveryPersonId) {
        return deliveryRepository.findByDeliveryPersonId(tenantId, deliveryPersonId);
    }

    @Override
    public Flux<Delivery> findDeliveriesByDeliveryPersonAnyTenant(UUID deliveryPersonId) {
        return deliveryPersonId == null ? Flux.empty()
                : deliveryRepository.findByDeliveryPersonIdAnyTenant(deliveryPersonId);
    }

    @Override
    public Mono<Long> countDeliveriesByDeliveryPerson(UUID tenantId, UUID deliveryPersonId) {
        return deliveryRepository.countByDeliveryPersonId(tenantId, deliveryPersonId);
    }

    @Override
    public Mono<Long> countNonTerminalDeliveriesByDeliveryPerson(UUID tenantId, UUID deliveryPersonId) {
        return deliveryRepository.countNonTerminalByDeliveryPersonId(tenantId, deliveryPersonId);
    }

    @Override
    public Mono<Long> countDeliveriesByDeliveryPersonAndStatus(UUID tenantId, UUID deliveryPersonId,
                                                                DeliveryStatus status) {
        return deliveryRepository.countByDeliveryPersonIdAndStatus(tenantId, deliveryPersonId, status);
    }

    @Override
    public Flux<Delivery> findDeliveriesByStatus(UUID tenantId, DeliveryStatus status) {
        return deliveryRepository.findByStatus(tenantId, status);
    }

    @Override
    public Flux<DeliveryAnnouncement> findAnnouncementsByClient(UUID tenantId, UUID clientId) {
        return announcementRepository.findByClientId(tenantId, clientId);
    }

    @Override
    public Mono<UUID> findAnnouncementTenantId(UUID announcementId) {
        return announcementRepository.findTenantIdOf(announcementId);
    }

    @Override
    public Mono<DeliveryAnnouncement> findAnnouncementById(UUID tenantId, UUID announcementId) {
        return announcementRepository.findById(tenantId, announcementId)
                .switchIfEmpty(Mono.error(
                    new AnnouncementNotFoundException(announcementId)));
    }

    @Override
    public Flux<DeliveryAnnouncement> findOpenAnnouncements(UUID tenantId) {
        return announcementRepository.findOpenAnnouncements(tenantId);
    }

    @Override
    public Flux<DeliveryAnnouncement> findOpenAnnouncementsNear(UUID tenantId,
            com.yowyob.tiibntick.core.delivery.application.port.in.query.NearbyAnnouncementQuery query) {
        if (query.knowsNothing()) {
            return announcementRepository.findOpenAnnouncements(tenantId);
        }
        return announcementRepository.findOpenAnnouncementsNear(tenantId, query);
    }

    @Override
    public Mono<Boolean> hasFreelancerResponded(UUID announcementId, UUID freelancerId) {
        return announcementRepository.hasResponse(announcementId, freelancerId);
    }

    @Override
    public Flux<Delivery> listByFreelancerOrgId(String freelancerOrgId) {
        log.debug("Listing deliveries for FreelancerOrg={}", freelancerOrgId);
        return deliveryRepository.findByFreelancerOrgId(freelancerOrgId);
    }

    @Override
    public Mono<UUID> resolveActorIdForDeliveryPerson(UUID tenantId, UUID deliveryPersonId) {
        // The courier of a delivery may belong to another tenant than the delivery's (the Go marketplace elects
        // couriers across tenants): the tenant of the request first, then the courier's own tenant by its
        // globally unique id, as the response to an announcement already does.
        return deliveryPersonRepository.findById(tenantId, deliveryPersonId)
                .switchIfEmpty(Mono.defer(() -> deliveryPersonRepository.findByIdInAnyTenant(deliveryPersonId)))
                .switchIfEmpty(Mono.error(DeliveryNotFoundException.ofDeliveryPerson(
                        "Delivery person not found: " + deliveryPersonId + " — cannot resolve actorId for wallet lookup")))
                .flatMap(dp -> {
                    if (dp.getActorId() == null) {
                        return Mono.error(DeliveryNotFoundException.ofDeliveryPerson(
                                "Delivery person " + deliveryPersonId + " has no actor_id — row exists but actor_id"
                                + " column is NULL; wallet lookup requires a non-null actor_id"));
                    }
                    return Mono.just(dp.getActorId());
                });
    }
}