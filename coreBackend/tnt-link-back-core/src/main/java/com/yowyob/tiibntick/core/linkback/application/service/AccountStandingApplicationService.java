package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.linkback.application.port.in.ApplyAccountStandingUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkTileEventPublisher;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkAlertRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.StandingHoldRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * What a suspension, a ban or the end of one does to Link (LA-3, D-292, D-320).
 *
 * <p>Held out (suspended or banned): the person's nodes leave the map, the searches and the rankings; their board
 * entries and alerts are masked (the queries skip what a held person owns), they are proposed no board entry and no
 * pooling, and the maps already open are told to drop the node and the alerts. Nothing is deleted: lifting the
 * sanction (or any standing that does not hold out) gives everything back and tells the open maps. Applying the same
 * standing twice changes nothing and sends no second "restored".
 *
 * <p>The tile events are best effort: a failure to publish is logged and never undoes the sanction, which the stored
 * flags and the hold row already enforce on every read.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountStandingApplicationService implements ApplyAccountStandingUseCase {

    private final NetworkNodeRepository nodes;
    private final NetworkAlertRepository alerts;
    private final StandingHoldRepository holds;
    private final ILinkTileEventPublisher tiles;

    @Override
    public Mono<Long> applyStanding(UUID userId, String standing) {
        if (userId == null || standing == null) {
            return Mono.just(0L);
        }
        boolean hide = ApplyAccountStandingUseCase.hides(standing);
        // The hold comes first: from then on every read already skips what the person owns, whatever happens next.
        Mono<Boolean> holdChanged = hide ? holds.hold(userId, standing) : holds.release(userId);
        return holdChanged.flatMap(changed -> applyToNodes(userId, hide)
                .flatMap(count -> applyToAlerts(userId, hide, changed).thenReturn(count)));
    }

    private Mono<Long> applyToNodes(UUID userId, boolean hide) {
        return nodes.findAllByRefId(userId)
                .filter(node -> node.isHiddenByStanding() != hide)
                .collectList()
                .flatMap(toChange -> nodes.setHiddenByStanding(userId, hide)
                        .flatMap(count -> Mono.fromRunnable(() -> toChange.forEach(node -> node.hideByStanding(hide)))
                                .then(announceNodes(toChange, hide))
                                .thenReturn(count)));
    }

    private Mono<Void> announceNodes(java.util.List<com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode> changed,
                                     boolean hide) {
        return reactor.core.publisher.Flux.fromIterable(changed)
                // Only what others could see leaves, and only what they may see again comes back.
                .filter(node -> hide ? node.isOnTheMapIgnoringStanding() : node.isOnTheMapForOthers())
                .concatMap(node -> (hide ? tiles.publishNodeRemoved(node) : tiles.publishNodeRestored(node))
                        .onErrorResume(ex -> {
                            log.warn("Link: tile event for node {} not published: {}", node.getId(), ex.getMessage());
                            return Mono.empty();
                        }))
                .then();
    }

    private Mono<Void> applyToAlerts(UUID userId, boolean hide, boolean holdChanged) {
        // A removal is idempotent for the maps, so it is sent again on a replay; a "restored" only when something was held.
        if (!hide && !holdChanged) {
            return Mono.empty();
        }
        return alerts.findActiveByReporter(userId)
                .concatMap(alert -> (hide ? tiles.publishAlertRemoved(alert) : tiles.publishAlertRestored(alert))
                        .onErrorResume(ex -> {
                            log.warn("Link: tile event for alert {} not published: {}", alert.getId(), ex.getMessage());
                            return Mono.empty();
                        }))
                .then();
    }
}
