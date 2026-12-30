package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageReputationUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.ChallengeRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoZoneRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkNotifier;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkReputationDeliveryPort;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.ReputationRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.ChallengeException;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZone;
import com.yowyob.tiibntick.core.linkback.domain.model.DeliveryReputationEvent;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.ReputationPolicy;
import com.yowyob.tiibntick.core.linkback.domain.model.ZoneChallenge;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A delivered parcel counts for the courier only if the hand-over happened where it should (within the validation
 * radius of the address, with a recent position). The same event feeds the zone ranking and the challenges, and a
 * replayed event changes nothing.
 */
@Slf4j
@Service
public class ReputationApplicationService implements ManageReputationUseCase {

    static final int MAX_LIST = 100;
    private static final Retry RETRY_ON_CONFLICT = Retry.max(3).filter(e -> e instanceof OptimisticLockingFailureException);

    private final ReputationRepository reputation;
    private final ChallengeRepository challenges;
    private final NetworkNodeRepository nodes;
    private final DaoZoneRepository zones;
    private final ILinkReputationDeliveryPort deliveries;
    private final ILinkNotifier notifier;
    private final ReputationPolicy policy;

    public ReputationApplicationService(ReputationRepository reputation, ChallengeRepository challenges,
                                        NetworkNodeRepository nodes, DaoZoneRepository zones,
                                        ILinkReputationDeliveryPort deliveries, ILinkNotifier notifier,
                                        @org.springframework.beans.factory.annotation.Value("${tnt.link-back.reputation.validation-radius-meters:500}") double radius,
                                        @org.springframework.beans.factory.annotation.Value("${tnt.link-back.reputation.max-position-age-seconds:1800}") long maxAge) {
        this.reputation = reputation;
        this.challenges = challenges;
        this.nodes = nodes;
        this.zones = zones;
        this.deliveries = deliveries;
        this.notifier = notifier;
        ReputationPolicy d = ReputationPolicy.defaults();
        this.policy = new ReputationPolicy(radius, maxAge, d.trustPerDelivery(), d.pointsPerDelivery());
    }

    // ── a parcel was delivered ──────────────────────────────────────────

    @Override
    public Mono<Outcome> onDelivered(UUID tenantId, UUID deliveryId) {
        return deliveries.facts(tenantId, deliveryId)
                .filter(f -> f.delivered() && f.courierId() != null)
                .flatMap(f -> nodes.findByRefId(tenantId, f.courierId())
                        .flatMap(node -> judge(tenantId, f, node)))
                .defaultIfEmpty(Outcome.NOT_RECORDED);
    }

    private Mono<Outcome> judge(UUID tenantId, ILinkReputationDeliveryPort.DeliveryFacts f, NetworkNode node) {
        Instant now = Instant.now();
        Double distance = null;
        if (f.destination() != null && node.getLastKnownLocation() != null && node.getLastSeenAt() != null
                && Duration.between(node.getLastSeenAt(), now).getSeconds() <= policy.maxPositionAgeSeconds()) {
            distance = ReputationPolicy.distanceMeters(node.getLastKnownLocation(), f.destination());
        }
        boolean verified = policy.isVerified(distance);
        Double finalDistance = distance;
        Mono<UUID> zone = f.destination() == null ? Mono.empty() : zoneOf(tenantId, f.destination());
        return zone.map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()).flatMap(z -> {
            UUID zoneId = z.orElse(null);
            int points = verified ? policy.pointsPerDelivery() : 0;
            return reputation.recordOnce(new DeliveryReputationEvent(f.deliveryId(), tenantId, node.getId(), zoneId,
                            verified, finalDistance, points, now))
                    .flatMap(first -> {
                        if (!first) {
                            return Mono.just(Outcome.NOT_RECORDED);
                        }
                        if (!verified) {
                            return Mono.just(Outcome.UNVERIFIED);
                        }
                        // audit 2026-12-25 (LMA-020): the delivery is written down before the award; when the award fails, the
                        // line is taken back so that the redelivery of the event is judged again instead of being dropped as
                        // "already recorded". A challenge that could not be completed is not lost either: the next verified
                        // delivery of the courier counts again (completion is decided on the count and recorded once).
                        return award(tenantId, node.getId())
                                .onErrorResume(ex -> reputation.forget(f.deliveryId())
                                        .onErrorResume(forgetFailure -> Mono.empty())
                                        .then(Mono.<NetworkNode>error(ex)))
                                .then(Mono.defer(() -> zoneId == null ? Mono.empty()
                                        : completeChallenges(tenantId, zoneId, node.getId(), node.getRefId(), now)
                                                .onErrorResume(ex -> Mono.empty())))
                                .thenReturn(Outcome.VERIFIED);
                    });
        });
    }

    private Mono<UUID> zoneOf(UUID tenantId, GeoPoint destination) {
        return zones.findActiveContaining(tenantId, destination.latitude(), destination.longitude())
                .filter(z -> z.contains(destination))
                .sort(java.util.Comparator.comparingDouble(DaoZone::getRadiusKm)) // the smallest zone is the most specific
                .next().map(DaoZone::getId);
    }

    /** Reads the node again at each try, so a concurrent update (a position, an endorsement) never loses the award. */
    private Mono<NetworkNode> award(UUID tenantId, UUID nodeId) {
        return Mono.defer(() -> nodes.findById(tenantId, nodeId).flatMap(n -> {
                    n.recordVerifiedDelivery(policy.trustPerDelivery(), policy.pointsPerDelivery());
                    return nodes.save(n);
                }))
                .retryWhen(RETRY_ON_CONFLICT);
    }

    private Mono<Void> completeChallenges(UUID tenantId, UUID zoneId, UUID nodeId, UUID courierActorId, Instant now) {
        return challenges.findActiveInZone(tenantId, zoneId, now).concatMap(c ->
                reputation.countVerified(tenantId, zoneId, nodeId, c.getStartsAt(), c.getEndsAt())
                        .filter(done -> done >= c.getTarget())
                        .flatMap(done -> challenges.markCompleted(c.getId(), nodeId, c.getRewardPoints(), now))
                        .filter(first -> first)
                        .flatMap(first -> (c.getRewardPoints() > 0 ? rewardPoints(tenantId, nodeId, c.getRewardPoints()) : Mono.empty())
                                .then(notifier.notify(tenantId, courierActorId, ILinkNotifier.CHALLENGE_COMPLETED,
                                        Map.of("title", c.getTitle(), "points", c.getRewardPoints()), false))))
                .then();
    }

    private Mono<NetworkNode> rewardPoints(UUID tenantId, UUID nodeId, int points) {
        return Mono.defer(() -> nodes.findById(tenantId, nodeId).flatMap(n -> {
                    n.awardPoints(points);
                    n.refreshBadges();
                    return nodes.save(n);
                }))
                .retryWhen(RETRY_ON_CONFLICT);
    }

    // ── rankings and challenges ─────────────────────────────────────────

    @Override
    public Flux<RankedNode> zoneRanking(UUID tenantId, UUID zoneId, Instant from, Instant to, int limit) {
        AtomicInteger rank = new AtomicInteger();
        return reputation.zoneRanking(tenantId, zoneId, from, to, clamp(limit))
                .concatMap(r -> nodes.findById(tenantId, r.nodeId())
                        // A courier held out of Link by a sanction is not ranked, and the ranks stay consecutive (D-320).
                        .filter(n -> !n.isHiddenByStanding())
                        .map(n -> new RankedNode(0, n, r.verifiedDeliveries())))
                .map(r -> new RankedNode(rank.incrementAndGet(), r.node(), r.verifiedDeliveries()));
    }

    @Override
    public Mono<ZoneChallenge> createChallenge(UUID tenantId, UUID zoneId, String title, String description, int target,
                                               int rewardPoints, Instant startsAt, Instant endsAt, UUID createdBy) {
        return zones.findById(tenantId, zoneId)
                .switchIfEmpty(Mono.error(new ChallengeException("Challenge zone not found: " + zoneId)))
                .map(zone -> ZoneChallenge.create(tenantId, zoneId, title, description, target, rewardPoints, startsAt,
                        endsAt, createdBy, Instant.now()))
                .flatMap(challenges::save);
    }

    @Override
    public Mono<ZoneChallenge> cancelChallenge(UUID tenantId, UUID challengeId) {
        return challenges.findById(tenantId, challengeId)
                .switchIfEmpty(Mono.error(new ChallengeException("Challenge not found: " + challengeId)))
                .flatMap(c -> {
                    c.cancel();
                    return challenges.save(c);
                });
    }

    @Override
    public Flux<ZoneChallenge> openChallenges(UUID tenantId, UUID zoneId, int limit) {
        return challenges.findOpen(tenantId, zoneId, Instant.now(), clamp(limit));
    }

    @Override
    public Mono<List<Progress>> myProgress(UUID tenantId, UUID actorId, UUID zoneId) {
        return nodes.findByRefId(tenantId, actorId).flatMap(node ->
                challenges.findOpen(tenantId, zoneId, Instant.now(), MAX_LIST).collectList().flatMap(open ->
                        challenges.completedBy(node.getId(), open.stream().map(ZoneChallenge::getId).toList())
                                .collect(java.util.stream.Collectors.toSet())
                                .flatMap(won -> Flux.fromIterable(open).concatMap(c ->
                                        reputation.countVerified(tenantId, c.getZoneId(), node.getId(), c.getStartsAt(), c.getEndsAt())
                                                .map(done -> new Progress(c, Math.min(done, c.getTarget()), won.contains(c.getId()))))
                                        .collectList())))
                .defaultIfEmpty(List.of());
    }

    @Override
    public Flux<RankedNode> challengeRanking(UUID tenantId, UUID challengeId, int limit) {
        return challenges.findById(tenantId, challengeId)
                .switchIfEmpty(Mono.error(new ChallengeException("Challenge not found: " + challengeId)))
                .flatMapMany(c -> zoneRanking(tenantId, c.getZoneId(), c.getStartsAt(), c.getEndsAt(), limit));
    }

    private static int clamp(int limit) {
        return Math.min(Math.max(limit, 1), MAX_LIST);
    }
}
