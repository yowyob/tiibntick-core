package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.deliveryNeed.DeliveryNeedStatus;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outgoing port — persistence for DeliveryNeed (implemented by R2DBC adapter).
 */
public interface IDeliveryNeedRepository {

    Mono<DeliveryNeed> save(DeliveryNeed deliveryNeed);

    Mono<DeliveryNeed> findById(UUID id);

    Flux<DeliveryNeed> findAll();

    Flux<DeliveryNeed> findAllByUserId(UUID userId);

    Flux<DeliveryNeed> findAllByStatus(DeliveryNeedStatus status);

    /** Delivery needs whose destination relay point is one of the given ids. */
    Flux<DeliveryNeed> findAllByTargetRelayPointIdIn(java.util.Collection<UUID> relayPointIds);

    /** The need an announcement was published for (D-314: the election of a need goes through its announcement). */
    Mono<DeliveryNeed> findByAnnouncementId(UUID announcementId);

    /** Discreet surprises whose reveal date has come and who were not told yet, oldest date first (D-314). */
    reactor.core.publisher.Flux<DeliveryNeed> findRevealDue(java.time.Instant now, int limit);

    Mono<Void> deleteById(UUID id);
}
