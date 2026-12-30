package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.linkback.domain.model.DeliveryReputationEvent;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

public interface ReputationRepository {

    /** Records the delivery; false when it was already recorded (a replayed event changes nothing). */
    Mono<Boolean> recordOnce(DeliveryReputationEvent event);

    /** Takes a recorded delivery back (compensation when its award failed), so that its event can be judged again. */
    Mono<Void> forget(UUID deliveryId);

    record ZoneRank(UUID nodeId, long verifiedDeliveries) { }

    /** The couriers of a zone with the most verified deliveries between two dates, best first. */
    Flux<ZoneRank> zoneRanking(UUID tenantId, UUID zoneId, Instant from, Instant to, int limit);

    /** Verified deliveries of one courier in a zone between two dates. */
    Mono<Long> countVerified(UUID tenantId, UUID zoneId, UUID nodeId, Instant from, Instant to);
}
