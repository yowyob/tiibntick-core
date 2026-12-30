package com.yowyob.tiibntick.core.linkback.application.port.out;

import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

public interface ProximityAlertRepository {

    /** Marks the alert as sent; false when it had already been sent (so it is sent once per parcel and distance). */
    Mono<Boolean> markSent(UUID deliveryId, int thresholdMeters, Instant at);
}
