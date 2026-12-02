package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.GofpRelayPointPricingDTO;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface GofpRelayPointPricingUseCase {

    Mono<GofpRelayPointPricingDTO> getPricing(UUID relayPointId);

    Mono<GofpRelayPointPricingDTO> upsertPricing(UUID relayPointId, GofpRelayPointPricingDTO request);
}
