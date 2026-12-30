package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.linkback.application.port.out.StandingHoldRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Test double of the sanction hold: the held people and the level of their sanction. */
class InMemoryStandingHold implements StandingHoldRepository {

    final Map<UUID, String> held = new HashMap<>();

    @Override public Mono<Boolean> hold(UUID userId, String standing) { return Mono.just(held.put(userId, standing) == null); }
    @Override public Mono<Boolean> release(UUID userId) { return Mono.just(held.remove(userId) != null); }
    @Override public Mono<Boolean> isHeld(UUID userId) { return Mono.just(userId != null && held.containsKey(userId)); }
    @Override public Flux<UUID> heldAmong(Collection<UUID> userIds) { return Flux.fromIterable(userIds).filter(held::containsKey); }
}
