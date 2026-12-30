package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Parcel pooling: nobody is forced, the system suggests and the two couriers answer. */
public interface ManagePoolingUseCase {

    /**
     * Looks for relay points where the caller could hand a parcel over to another courier, or take one on, and keeps
     * the best suggestions (at most three, none for a parcel that already has a live one).
     */
    Mono<List<PoolingSuggestion>> scan(UUID tenantId, UUID callerId);

    Mono<PoolingSuggestion> answer(UUID tenantId, UUID actorId, UUID suggestionId, boolean accept);

    /** The giver says the parcel is at the relay point; checked against the delivery itself. */
    Mono<PoolingSuggestion> confirmDeposit(UUID tenantId, UUID actorId, UUID suggestionId);

    /** The taker says they received the parcel: the delivery changes courier and the responsibility moves. */
    Mono<PoolingSuggestion> confirmReception(UUID tenantId, UUID actorId, UUID suggestionId);

    Mono<PoolingSuggestion> cancel(UUID tenantId, UUID actorId, UUID suggestionId);

    /** Expires the suggestions nobody answered in time; returns how many. */
    Mono<Long> expireDue(Instant now);

    Flux<PoolingSuggestion> mine(UUID tenantId, UUID actorId, int limit);

    Mono<PoolingSuggestion> get(UUID tenantId, UUID actorId, UUID suggestionId);

    /** Transfers expected at a relay point (accepted, or already deposited). */
    Flux<PoolingSuggestion> expectedAt(UUID tenantId, UUID hubId, int limit);
}
