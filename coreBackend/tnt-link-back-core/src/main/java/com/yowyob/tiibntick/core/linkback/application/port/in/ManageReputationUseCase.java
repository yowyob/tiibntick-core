package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.application.port.out.ReputationRepository.ZoneRank;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.ZoneChallenge;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Reputation from verified deliveries, geographic challenges and the zone ranking. */
public interface ManageReputationUseCase {

    /** What a delivered parcel did for its courier. */
    enum Outcome { NOT_RECORDED, UNVERIFIED, VERIFIED }

    /** A delivery was completed: counts for the courier's reputation when the hand-over was verified in place. Idempotent. */
    Mono<Outcome> onDelivered(UUID tenantId, UUID deliveryId);

    /** A courier's progress in a challenge. */
    record Progress(ZoneChallenge challenge, long done, boolean completed) { }

    record RankedNode(int rank, NetworkNode node, long verifiedDeliveries) { }

    Flux<RankedNode> zoneRanking(UUID tenantId, UUID zoneId, Instant from, Instant to, int limit);

    Mono<ZoneChallenge> createChallenge(UUID tenantId, UUID zoneId, String title, String description, int target,
                                        int rewardPoints, Instant startsAt, Instant endsAt, UUID createdBy);

    Mono<ZoneChallenge> cancelChallenge(UUID tenantId, UUID challengeId);

    Flux<ZoneChallenge> openChallenges(UUID tenantId, UUID zoneId, int limit);

    /** My progress in the challenges still open (all zones, or one). */
    Mono<List<Progress>> myProgress(UUID tenantId, UUID actorId, UUID zoneId);

    /** Ranking of a challenge: who has the most verified deliveries in its zone and window. */
    Flux<RankedNode> challengeRanking(UUID tenantId, UUID challengeId, int limit);
}
