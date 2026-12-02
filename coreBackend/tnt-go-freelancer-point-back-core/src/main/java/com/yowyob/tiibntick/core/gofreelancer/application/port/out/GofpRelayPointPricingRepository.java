package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointPricing;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface GofpRelayPointPricingRepository {

    Mono<GofpRelayPointPricing> findByRelayPointId(UUID relayPointId);

    Mono<GofpRelayPointPricing> save(GofpRelayPointPricing pricing);
}
