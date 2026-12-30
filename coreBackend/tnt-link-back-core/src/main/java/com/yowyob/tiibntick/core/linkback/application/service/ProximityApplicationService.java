package com.yowyob.tiibntick.core.linkback.application.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageProximityUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.HubPresenceRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkNotifier;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkReputationDeliveryPort;
import com.yowyob.tiibntick.core.linkback.application.port.out.PoolingSuggestionRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.ProximityAlertRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.ReputationPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Two things that follow a courier on the map: the sender is warned when the courier is near the delivery address
 * (once at 500 m, once at 150 m), and a courier entering a relay point is reminded of the pooling transfer waiting
 * there. Positions are never stored here and never sent to the sender: only the fact that the courier is near.
 */
@Slf4j
@Service
public class ProximityApplicationService implements ManageProximityUseCase {

    /** Distances, farthest first. */
    static final int[] THRESHOLDS_METERS = {500, 150};

    private final ILinkReputationDeliveryPort deliveries;
    private final ProximityAlertRepository alerts;
    private final ILinkNotifier notifier;
    private final HubPresenceRepository presence;
    private final PoolingSuggestionRepository pooling;

    /** Facts about the deliveries being followed: a position arrives every few seconds, the delivery changes rarely. */
    private final Cache<UUID, Optional<ILinkReputationDeliveryPort.DeliveryFacts>> factsCache =
            Caffeine.newBuilder().maximumSize(5_000).expireAfterWrite(Duration.ofMinutes(5)).build();
    /** Alerts already sent by this instance, so a position does not cost a database round trip. */
    private final Cache<String, Boolean> sentHere =
            Caffeine.newBuilder().maximumSize(20_000).expireAfterWrite(Duration.ofHours(6)).build();

    public ProximityApplicationService(ILinkReputationDeliveryPort deliveries, ProximityAlertRepository alerts,
                                       ILinkNotifier notifier, HubPresenceRepository presence,
                                       PoolingSuggestionRepository pooling) {
        this.deliveries = deliveries;
        this.alerts = alerts;
        this.notifier = notifier;
        this.presence = presence;
        this.pooling = pooling;
    }

    @Override
    public Mono<Void> onCourierPosition(UUID tenantId, UUID deliveryId, GeoPoint position) {
        Optional<ILinkReputationDeliveryPort.DeliveryFacts> known = factsCache.getIfPresent(deliveryId);
        Mono<Optional<ILinkReputationDeliveryPort.DeliveryFacts>> facts = known != null ? Mono.just(known)
                : deliveries.facts(tenantId, deliveryId).map(Optional::of).defaultIfEmpty(Optional.empty())
                .doOnNext(f -> factsCache.put(deliveryId, f));
        return facts.flatMap(opt -> {
            if (opt.isEmpty() || !opt.get().courierHoldsParcel() || opt.get().destination() == null || opt.get().senderId() == null) {
                return Mono.<Void>empty();
            }
            ILinkReputationDeliveryPort.DeliveryFacts f = opt.get();
            double distance = ReputationPolicy.distanceMeters(position, f.destination());
            // Only the closest threshold reached is announced: arriving at 150 m does not also send the 500 m message.
            int reached = -1;
            for (int t : THRESHOLDS_METERS) {
                if (distance <= t) {
                    reached = t;
                }
            }
            if (reached < 0 || sentHere.getIfPresent(deliveryId + ":" + reached) != null) {
                return Mono.<Void>empty();
            }
            int threshold = reached;
            sentHere.put(deliveryId + ":" + threshold, Boolean.TRUE);
            return alerts.markSent(deliveryId, threshold, Instant.now()).filter(first -> first).flatMap(first ->
                    notifier.notify(tenantId, f.senderId(), threshold <= 150 ? ILinkNotifier.COURIER_ARRIVING : ILinkNotifier.COURIER_NEAR,
                            Map.of("deliveryId", deliveryId.toString(), "meters", threshold), true));
        }).then();
    }

    @Override
    public Mono<Void> onHubCrossing(UUID tenantId, UUID hubId, UUID actorId, boolean entered) {
        if (!entered) {
            return presence.leave(hubId, actorId);
        }
        return presence.enter(tenantId, hubId, actorId, Instant.now())
                .then(pooling.findInvolving(tenantId, actorId, 20).concatMap(s -> {
                    if (!s.getHubId().equals(hubId)) {
                        return Mono.<Void>empty();
                    }
                    Map<String, Object> params = Map.of("suggestionId", s.getId().toString(), "hub", s.getHubName() == null ? "" : s.getHubName());
                    if (s.getStatus() == PoolingStatus.ACCEPTED && s.getGiverId().equals(actorId)) {
                        return notifier.notify(tenantId, actorId, ILinkNotifier.POOLING_CONFIRM_DEPOSIT, params, true);
                    }
                    if (s.getStatus() == PoolingStatus.DEPOSITED && s.getTakerId().equals(actorId)) {
                        return notifier.notify(tenantId, actorId, ILinkNotifier.POOLING_PARCEL_WAITING, params, true);
                    }
                    return Mono.<Void>empty();
                }).then());
    }

    @Override
    public Flux<HubPresenceRepository.Presence> presentAt(UUID tenantId, UUID hubId) {
        return presence.presentAt(tenantId, hubId);
    }
}
