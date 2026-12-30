package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;

public interface PoolingSuggestionRepository {

    /** Inserts or updates by id. A second live suggestion for the same delivery is refused by the database. */
    Mono<PoolingSuggestion> save(PoolingSuggestion suggestion);

    Mono<PoolingSuggestion> findById(UUID tenantId, UUID id);

    /** Suggestions where the person is the giver or the taker, newest first. */
    Flux<PoolingSuggestion> findInvolving(UUID tenantId, UUID actorId, int limit);

    /** Suggestions that go through a relay point and are in one of the given states (expected transfers). */
    Flux<PoolingSuggestion> findAtHub(UUID tenantId, UUID hubId, Collection<String> statuses, int limit);

    /** Deliveries that already have a live suggestion. */
    Flux<UUID> findLiveDeliveryIds(UUID tenantId, Collection<UUID> deliveryIds);

    Flux<PoolingSuggestion> findDueForExpiry(Instant now);
}
