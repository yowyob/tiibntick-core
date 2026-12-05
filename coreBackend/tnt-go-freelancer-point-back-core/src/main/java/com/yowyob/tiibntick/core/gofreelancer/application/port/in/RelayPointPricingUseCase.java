package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayPointPricingPolicy;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Storage and handling tariff of a relay point (table {@code logistics_pricing}, the one the price calculator
 * {@code POST /api/pricing/calculate/logistics/{id}} reads). The key is the id of the relay point.
 */
public interface RelayPointPricingUseCase {

    /** The tariff of the relay point, empty when none was set. */
    Mono<RelayPointPricingPolicy> getPolicy(UUID relayPointId);

    /**
     * Creates or updates the tariff. A field left {@code null} keeps its current value ({@code 0} and the default
     * currency for a first tariff).
     */
    Mono<RelayPointPricingPolicy> upsertPolicy(UUID relayPointId, RelayPointPricingPolicy changes);
}
