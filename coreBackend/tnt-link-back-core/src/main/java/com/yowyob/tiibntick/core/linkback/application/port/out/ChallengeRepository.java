package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.linkback.domain.model.ZoneChallenge;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;

public interface ChallengeRepository {

    Mono<ZoneChallenge> save(ZoneChallenge challenge);

    Mono<ZoneChallenge> findById(UUID tenantId, UUID id);

    /** Challenges of a zone (all zones when null) that are not cancelled and not yet over. */
    Flux<ZoneChallenge> findOpen(UUID tenantId, UUID zoneId, Instant now, int limit);

    /** Challenges running now in a zone. */
    Flux<ZoneChallenge> findActiveInZone(UUID tenantId, UUID zoneId, Instant now);

    /** Records the win; false when this courier had already won it. */
    Mono<Boolean> markCompleted(UUID challengeId, UUID nodeId, int rewardPoints, Instant now);

    /** The challenges among the given ones that this courier has won. */
    Flux<UUID> completedBy(UUID nodeId, Collection<UUID> challengeIds);
}
