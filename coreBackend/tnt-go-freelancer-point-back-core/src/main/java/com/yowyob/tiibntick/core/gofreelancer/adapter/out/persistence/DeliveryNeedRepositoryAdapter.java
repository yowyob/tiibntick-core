package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.service.DeliveryNeedStateService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.deliveryNeed.DeliveryNeedStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound adapter: bridges IDeliveryNeedRepository to the R2DBC Spring Data repository.
 */
@Component
@RequiredArgsConstructor
public class DeliveryNeedRepositoryAdapter implements IDeliveryNeedRepository {

    private final com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.DeliveryNeedRepository r2dbcRepository;
    private final DeliveryNeedStateService stateService;

    /**
     * The status, delivery and courier of a need are never stored: every need leaving this adapter has
     * them derived from delivery-core.
     */
    @Override
    public Mono<DeliveryNeed> save(DeliveryNeed deliveryNeed) {
        return r2dbcRepository.save(deliveryNeed).flatMap(stateService::hydrate);
    }

    @Override
    public reactor.core.publisher.Flux<DeliveryNeed> findRevealDue(java.time.Instant now, int limit) {
        return r2dbcRepository.findRevealDue(java.time.OffsetDateTime.ofInstant(now, java.time.ZoneOffset.UTC), limit);
    }

    @Override
    public Mono<DeliveryNeed> findByAnnouncementId(UUID announcementId) {
        return announcementId == null ? Mono.empty()
                : r2dbcRepository.findFirstByAnnouncementId(announcementId).flatMap(stateService::hydrate);
    }

    @Override
    public Mono<DeliveryNeed> findById(UUID id) {
        return r2dbcRepository.findById(id).flatMap(stateService::hydrate);
    }

    @Override
    public Flux<DeliveryNeed> findAll() {
        return hydrateInChunks(r2dbcRepository.findAllOrdered());
    }

    @Override
    public Flux<DeliveryNeed> findAllByUserId(UUID userId) {
        return stateService.hydrateAll(r2dbcRepository.findAllByUserId(userId));
    }

    /** Filters on the derived status, so every need is read then derived (no stored column to query). */
    @Override
    public Flux<DeliveryNeed> findAllByStatus(DeliveryNeedStatus status) {
        return hydrateInChunks(r2dbcRepository.findAllOrdered()).filter(n -> n.getStatus() == status);
    }

    /**
     * Derives the needs a chunk at a time, so that a caller who stops reading (a window of a list) stops the read of
     * the table too, instead of loading and deriving every need first (REA-017).
     */
    private Flux<DeliveryNeed> hydrateInChunks(Flux<DeliveryNeed> needs) {
        return needs.buffer(100).concatMap(chunk -> stateService.hydrateAll(Flux.fromIterable(chunk)), 1);
    }

    @Override
    public Flux<DeliveryNeed> findAllByTargetRelayPointIdIn(java.util.Collection<UUID> relayPointIds) {
        return stateService.hydrateAll(r2dbcRepository.findAllByTargetRelayPointIdIn(relayPointIds));
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return r2dbcRepository.deleteById(id);
    }
}
