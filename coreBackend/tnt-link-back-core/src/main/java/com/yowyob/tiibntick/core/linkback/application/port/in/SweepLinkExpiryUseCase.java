package com.yowyob.tiibntick.core.linkback.application.port.in;

import reactor.core.publisher.Mono;

import java.time.Instant;

/** Periodic housekeeping: alerts and beacons whose time is over leave the map by themselves. */
public interface SweepLinkExpiryUseCase {

    /** Returns how many alerts expired and how many beacons were switched off, as {@code [alerts, beacons]}. */
    Mono<long[]> sweep(Instant now);
}
