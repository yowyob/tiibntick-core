package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.GofpRelayPointShipmentR2dbcRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointShipmentRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointShipment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Outbound adapter: the counter shipments of relay points on the R2DBC repository. */
@Component
@RequiredArgsConstructor
public class GofpRelayPointShipmentRepositoryAdapter implements GofpRelayPointShipmentRepository {

    private final GofpRelayPointShipmentR2dbcRepository repository;

    @Override
    public Mono<GofpRelayPointShipment> save(GofpRelayPointShipment shipment) {
        return repository.save(shipment);
    }

    @Override
    public Flux<GofpRelayPointShipment> findByRelayPointId(UUID relayPointId) {
        return repository.findByRelayPointIdOrderByCreatedAtDesc(relayPointId);
    }

    @Override
    public Flux<UUID> announcementIdsLinkedAmong(java.util.Collection<UUID> ids) {
        return ids == null || ids.isEmpty() ? Flux.empty()
                : repository.findByAnnouncementIdIn(ids).map(GofpRelayPointShipment::getAnnouncementId);
    }

    @Override
    public Flux<UUID> needIdsLinkedAmong(java.util.Collection<UUID> ids) {
        return ids == null || ids.isEmpty() ? Flux.empty()
                : repository.findByNeedIdIn(ids).map(GofpRelayPointShipment::getNeedId);
    }

    @Override
    public Mono<Boolean> existsAt(UUID relayPointId, UUID announcementId) {
        return repository.existsByRelayPointIdAndAnnouncementId(relayPointId, announcementId);
    }
}
