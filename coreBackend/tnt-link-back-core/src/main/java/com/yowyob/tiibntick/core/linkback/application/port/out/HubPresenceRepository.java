package com.yowyob.tiibntick.core.linkback.application.port.out;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

public interface HubPresenceRepository {

    record Presence(UUID hubId, UUID actorId, Instant enteredAt) { }

    Mono<Void> enter(UUID tenantId, UUID hubId, UUID actorId, Instant at);

    Mono<Void> leave(UUID hubId, UUID actorId);

    Flux<Presence> presentAt(UUID tenantId, UUID hubId);
}
