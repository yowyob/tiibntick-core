package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.GofpRelayPointPricingR2dbcRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointPricingRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointPricing;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class GofpRelayPointPricingRepositoryAdapter implements GofpRelayPointPricingRepository {

    private final GofpRelayPointPricingR2dbcRepository r2dbcRepository;

    @Override
    public Mono<GofpRelayPointPricing> findByRelayPointId(UUID relayPointId) {
        return r2dbcRepository.findByRelayPointId(relayPointId);
    }

    @Override
    public Mono<GofpRelayPointPricing> save(GofpRelayPointPricing pricing) {
        return r2dbcRepository.save(pricing);
    }
}
