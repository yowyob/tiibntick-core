package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointPricing;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface GofpRelayPointPricingR2dbcRepository extends ReactiveCrudRepository<GofpRelayPointPricing, UUID> {

    Mono<GofpRelayPointPricing> findByRelayPointId(UUID relayPointId);
}
