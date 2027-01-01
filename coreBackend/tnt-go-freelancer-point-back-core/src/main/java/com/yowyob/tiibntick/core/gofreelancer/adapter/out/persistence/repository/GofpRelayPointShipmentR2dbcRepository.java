package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointShipment;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Reactive R2DBC repository of the counter shipments of relay points. */
public interface GofpRelayPointShipmentR2dbcRepository extends ReactiveCrudRepository<GofpRelayPointShipment, UUID> {

    Flux<GofpRelayPointShipment> findByRelayPointIdOrderByCreatedAtDesc(UUID relayPointId);

    Flux<GofpRelayPointShipment> findByAnnouncementIdIn(java.util.Collection<UUID> announcementIds);

    Flux<GofpRelayPointShipment> findByNeedIdIn(java.util.Collection<UUID> needIds);

    Mono<Boolean> existsByRelayPointIdAndAnnouncementId(UUID relayPointId, UUID announcementId);
}
