package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageDaoRulesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManagePoolingUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.IPoolingDeliveryPort;
import com.yowyob.tiibntick.core.linkback.application.port.out.IPoolingDeliveryPort.ActiveDelivery;
import com.yowyob.tiibntick.core.linkback.application.port.out.IRoadRoutePort;
import com.yowyob.tiibntick.core.linkback.application.port.out.LinkHubSource;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.PoolingEventPublisher;
import com.yowyob.tiibntick.core.linkback.application.port.out.PoolingSuggestionRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.StandingHoldRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import com.yowyob.tiibntick.core.linkback.domain.exception.PoolingException;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingPlanner;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingPolicy;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PoolingApplicationService implements ManagePoolingUseCase {

    static final int MAX_NEW_PER_SCAN = 3;
    static final int MAX_LIST = 100;

    private final PoolingSuggestionRepository suggestions;
    private final IPoolingDeliveryPort deliveries;
    private final NetworkNodeRepository nodes;
    private final LinkHubSource hubs;
    private final ManageDaoRulesUseCase rules;
    private final PoolingEventPublisher events;
    private final IRoadRoutePort roads;
    private final String roadMode;
    private final PoolingPolicy basePolicy;
    private final StandingHoldRepository holds;

    public PoolingApplicationService(PoolingSuggestionRepository suggestions, IPoolingDeliveryPort deliveries,
                                     NetworkNodeRepository nodes, LinkHubSource hubs, ManageDaoRulesUseCase rules,
                                     PoolingEventPublisher events, IRoadRoutePort roads,
                                     @Value("${tnt.link-back.pooling.road-mode:MOTORCYCLE}") String roadMode,
                                     @Value("${tnt.link-back.pooling.high-value-amount:100000}") BigDecimal highValueAmount,
                                     StandingHoldRepository holds) {
        this.suggestions = suggestions;
        this.deliveries = deliveries;
        this.nodes = nodes;
        this.hubs = hubs;
        this.rules = rules;
        this.events = events;
        this.roads = roads;
        this.roadMode = roadMode;
        this.basePolicy = PoolingPolicy.defaults(highValueAmount);
        this.holds = holds;
    }

    // ── Detection ───────────────────────────────────────────────────────

    /** A giver's parcel delivery paired with the taker's own delivery (their route). */
    private record Pair(ActiveDelivery parcel, ActiveDelivery route) { }

    private record Candidate(Pair pair, LinkHubSource.HubView hub, PoolingPlanner.Plan plan, PoolingPolicy policy,
                             GeoPoint giverPos, GeoPoint takerPos, boolean roadChecked) { }

    @Override
    public Mono<List<PoolingSuggestion>> scan(UUID tenantId, UUID callerId) {
        // A courier held out of Link by a sanction is proposed nothing, and is proposed to nobody (D-320).
        return holds.isHeld(callerId).flatMap(held -> held ? Mono.just(List.<PoolingSuggestion>of()) : scanFor(tenantId, callerId));
    }

    private Mono<List<PoolingSuggestion>> scanFor(UUID tenantId, UUID callerId) {
        return deliveries.activeDeliveries(tenantId).collectList().flatMap(all -> {
            List<ActiveDelivery> parcels = all.stream()
                    .filter(d -> !d.sensitive() && !basePolicy.isHighValue(d.amount())).toList();
            List<Pair> pairs = new ArrayList<>();
            for (ActiveDelivery p : parcels) {
                for (ActiveDelivery q : all) {
                    boolean involvesCaller = callerId.equals(p.courierId()) || callerId.equals(q.courierId());
                    if (involvesCaller && !p.courierId().equals(q.courierId()) && !p.deliveryId().equals(q.deliveryId())) {
                        pairs.add(new Pair(p, q));
                    }
                }
            }
            if (pairs.isEmpty()) {
                return Mono.just(List.<PoolingSuggestion>of());
            }
            Set<UUID> couriers = pairs.stream().flatMap(p -> java.util.stream.Stream.of(p.parcel().courierId(), p.route().courierId()))
                    .collect(Collectors.toSet());
            return holds.heldAmong(couriers).collect(Collectors.toSet()).flatMap(heldCouriers -> {
                List<Pair> allowed = pairs.stream()
                        .filter(p -> !heldCouriers.contains(p.parcel().courierId()) && !heldCouriers.contains(p.route().courierId()))
                        .toList();
                return allowed.isEmpty() ? Mono.just(List.<PoolingSuggestion>of()) : suggestFor(tenantId, allowed);
            });
        });
    }

    private Mono<List<PoolingSuggestion>> suggestFor(UUID tenantId, List<Pair> pairs) {
        Set<UUID> parcelIds = pairs.stream().map(p -> p.parcel().deliveryId()).collect(Collectors.toSet());
        return suggestions.findLiveDeliveryIds(tenantId, parcelIds).collect(Collectors.toSet())
                .zipWith(hubs.findActiveHubs(tenantId).filter(h -> h.status() == NodeStatus.ONLINE).collectList())
                .flatMap(t -> {
                    List<Pair> fresh = pairs.stream().filter(p -> !t.getT1().contains(p.parcel().deliveryId())).toList();
                    return candidates(tenantId, fresh, t.getT2()).flatMap(found -> keep(tenantId, found));
                });
    }

    private Mono<List<Candidate>> candidates(UUID tenantId, List<Pair> pairs, List<LinkHubSource.HubView> hubList) {
        if (pairs.isEmpty() || hubList.isEmpty()) {
            return Mono.just(List.of());
        }
        Instant now = Instant.now();
        Map<UUID, Mono<Optional<GeoPoint>>> positions = new HashMap<>();
        Map<UUID, Mono<PoolingPolicy>> policies = new HashMap<>();
        java.util.function.Function<UUID, Mono<Optional<GeoPoint>>> where = courier -> positions.computeIfAbsent(courier,
                id -> nodes.findByRefId(tenantId, id)
                        .filter(n -> n.getLastKnownLocation() != null && n.effectiveStatus(now) != NodeStatus.OFFLINE)
                        .map(n -> Optional.of(n.getLastKnownLocation())).defaultIfEmpty(Optional.empty()).cache());
        java.util.function.Function<LinkHubSource.HubView, Mono<PoolingPolicy>> policyAt = hub -> policies.computeIfAbsent(hub.hubId(),
                id -> rules.parametersAt(tenantId, hub.location()).map(basePolicy::with).cache());
        return Flux.fromIterable(pairs).concatMap(pair -> Mono.zip(where.apply(pair.parcel().courierId()),
                        where.apply(pair.route().courierId()))
                .flatMapMany(pos -> pos.getT1().isEmpty() || pos.getT2().isEmpty() ? Flux.empty()
                        : Flux.fromIterable(hubList).concatMap(hub -> policyAt.apply(hub).flatMapMany(policy ->
                                Mono.justOrEmpty(PoolingPlanner.evaluate(policy, pos.getT1().get(), pair.parcel().destination(),
                                                pos.getT2().get(), pair.route().destination(), hub.location()))
                                        .map(plan -> new Candidate(pair, hub, plan, policy, pos.getT1().get(), pos.getT2().get(), false)).flux()))))
                .collectList();
    }

    /** Best hub per parcel, best parcels first, at most three; the database refuses a second live suggestion per delivery. */
    private Mono<List<PoolingSuggestion>> keep(UUID tenantId, List<Candidate> found) {
        Map<UUID, Candidate> best = new HashMap<>();
        for (Candidate c : found) {
            best.merge(c.pair().parcel().deliveryId(), c,
                    (a, b) -> b.plan().netSavedKm() > a.plan().netSavedKm() ? b : a);
        }
        Instant now = Instant.now();
        // The straight line picks the few best; the road (routing service) then confirms or rejects each of them.
        return Flux.fromIterable(best.values().stream()
                        .sorted(Comparator.comparingDouble((Candidate c) -> c.plan().netSavedKm()).reversed())
                        .limit(MAX_NEW_PER_SCAN).toList())
                .concatMap(this::checkByRoad)
                .concatMap(c -> suggestions.save(PoolingSuggestion.suggest(tenantId, c.pair().parcel().deliveryId(),
                                c.pair().parcel().courierId(), c.pair().route().courierId(), c.pair().route().deliveryId(),
                                c.hub().hubId(), c.hub().name(), c.hub().location(), c.plan(), c.policy(), now, c.roadChecked()))
                        .doOnNext(s -> events.publish("PoolingSuggested", s))
                        // Another scan was faster for the same parcel: not an error.
                        .onErrorResume(DataIntegrityViolationException.class, e -> Mono.empty()))
                .collectList();
    }

    /**
     * Re-evaluates a candidate with the real roads (MAAS routing). When the routing service cannot answer, the straight-line
     * plan stays (marked as an estimate); when the roads say the transfer is not worth it, the candidate is dropped.
     */
    private Mono<Candidate> checkByRoad(Candidate c) {
        List<GeoPoint[]> legs = PoolingPlanner.legs(c.giverPos(), c.pair().parcel().destination(), c.takerPos(),
                c.pair().route().destination(), c.hub().location());
        return Flux.fromIterable(legs).concatMap(leg -> roads.route(leg[0], leg[1], roadMode)
                        .map(link -> Map.entry(key(leg[0], leg[1]), link.distanceMeters() / 1000.0)))
                .collectMap(Map.Entry::getKey, Map.Entry::getValue)
                .flatMap(km -> Mono.justOrEmpty(PoolingPlanner.evaluate(c.policy(), c.giverPos(), c.pair().parcel().destination(),
                                c.takerPos(), c.pair().route().destination(), c.hub().location(),
                                (a, b) -> km.getOrDefault(key(a, b), a.haversineDistanceTo(b))))
                        .map(plan -> new Candidate(c.pair(), c.hub(), plan, c.policy(), c.giverPos(), c.takerPos(), true)))
                .onErrorResume(e -> {
                    log.debug("Roads unavailable for pooling, straight-line estimate kept: {}", e.toString());
                    return Mono.just(c);
                });
    }

    private static String key(GeoPoint a, GeoPoint b) {
        return a.latitude() + "," + a.longitude() + ">" + b.latitude() + "," + b.longitude();
    }

    // ── Answers and steps ───────────────────────────────────────────────

    @Override
    public Mono<PoolingSuggestion> answer(UUID tenantId, UUID actorId, UUID suggestionId, boolean accept) {
        return load(tenantId, suggestionId).flatMap(s -> {
            s.answerBy(actorId, accept, Instant.now());
            return suggestions.save(s).doOnNext(saved -> events.publish(saved.getStatus() == PoolingStatus.DECLINED
                    ? "PoolingDeclined" : saved.getStatus() == PoolingStatus.ACCEPTED ? "PoolingAccepted" : "PoolingAnswered", saved));
        });
    }

    @Override
    public Mono<PoolingSuggestion> confirmDeposit(UUID tenantId, UUID actorId, UUID suggestionId) {
        return load(tenantId, suggestionId).flatMap(s -> {
            if (!s.getGiverId().equals(actorId)) {
                return Mono.error(new LinkAccessDeniedException("Only the courier who gives the parcel confirms the deposit"));
            }
            return deliveries.relayState(tenantId, s.getDeliveryId())
                    .filter(state -> s.getHubId().equals(state.relayHubId()))
                    .switchIfEmpty(Mono.error(new PoolingException("The parcel is not at the relay point yet")))
                    .flatMap(state -> {
                        s.markDeposited(actorId, Instant.now());
                        return suggestions.save(s).doOnNext(saved -> events.publish("PoolingDeposited", saved));
                    });
        });
    }

    @Override
    public Mono<PoolingSuggestion> confirmReception(UUID tenantId, UUID actorId, UUID suggestionId) {
        return load(tenantId, suggestionId).flatMap(s -> {
            s.complete(actorId, Instant.now());
            // The delivery changes courier first: only when it did is the responsibility moved and the step saved.
            return deliveries.handOver(tenantId, s.getDeliveryId(), s.getHubId(), s.getHubPoint(), actorId)
                    .then(Mono.defer(() -> suggestions.save(s)))
                    .doOnNext(saved -> events.publish("PoolingCompleted", saved));
        });
    }

    @Override
    public Mono<PoolingSuggestion> cancel(UUID tenantId, UUID actorId, UUID suggestionId) {
        return load(tenantId, suggestionId).flatMap(s -> {
            s.cancelBy(actorId, Instant.now());
            return suggestions.save(s).doOnNext(saved -> events.publish("PoolingCancelled", saved));
        });
    }

    @Override
    public Mono<Long> expireDue(Instant now) {
        return suggestions.findDueForExpiry(now).concatMap(s -> {
            s.expire(now);
            return suggestions.save(s).doOnNext(saved -> events.publish("PoolingExpired", saved));
        }).count();
    }

    // ── Queries ─────────────────────────────────────────────────────────

    @Override
    public Flux<PoolingSuggestion> mine(UUID tenantId, UUID actorId, int limit) {
        return suggestions.findInvolving(tenantId, actorId, Math.min(Math.max(limit, 1), MAX_LIST));
    }

    @Override
    public Mono<PoolingSuggestion> get(UUID tenantId, UUID actorId, UUID suggestionId) {
        return load(tenantId, suggestionId).flatMap(s -> s.involves(actorId) ? Mono.just(s)
                : Mono.error(new LinkAccessDeniedException("This suggestion does not concern you")));
    }

    @Override
    public Flux<PoolingSuggestion> expectedAt(UUID tenantId, UUID hubId, int limit) {
        return suggestions.findAtHub(tenantId, hubId, List.of("ACCEPTED", "DEPOSITED"), Math.min(Math.max(limit, 1), MAX_LIST));
    }

    private Mono<PoolingSuggestion> load(UUID tenantId, UUID id) {
        return suggestions.findById(tenantId, id)
                .switchIfEmpty(Mono.error(new PoolingException("Pooling suggestion not found: " + id)));
    }
}
