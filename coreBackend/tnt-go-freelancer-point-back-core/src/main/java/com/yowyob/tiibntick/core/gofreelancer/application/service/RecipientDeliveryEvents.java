package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What happens to a parcel that cannot be handed over (D-315 Q5), from the events of the delivery core: it reaches its
 * destination relay (the recipient and the sender are told where and until when), reminders while it waits, and the
 * return to the sender when storage ended. Each event is handled once (Kafka delivers at least once).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecipientDeliveryEvents {

    private static final int REMEMBERED_EVENTS = 5_000;

    private final DeliveryRepository deliveries;
    private final IDeliveryNeedRepository needs;
    private final GofpRelayPointRepository relayPoints;
    private final RecipientNotificationService notifications;

    private final Set<UUID> handled = Collections.newSetFromMap(Collections.synchronizedMap(
            new LinkedHashMap<>() {
                @Override
                protected boolean removeEldestEntry(Map.Entry<UUID, Boolean> eldest) {
                    return size() > REMEMBERED_EVENTS;
                }
            }));

    /** The parcel entered its destination relay, or a reminder of its storage is due. */
    public Mono<Integer> onWaitingAtRelay(UUID eventId, UUID deliveryId, UUID tenantId, UUID relayHubId, Instant until,
                                          boolean reminder) {
        return once(eventId).flatMap(first -> !first ? Mono.just(0) : forgetOnFailure(eventId, needOf(deliveryId).flatMap(found -> {
            Mono<String> relayName = relayHubId == null ? Mono.just("")
                    : relayPoints.findByCoreRelayPointId(relayHubId).map(r -> r.getName() == null ? "" : r.getName())
                    .defaultIfEmpty("").onErrorReturn("");
            return relayName.flatMap(name -> notifications.onHeldAtRelay(scope(tenantId), found.need(), found.trackingCode(),
                    name, until, reminder)).thenReturn(1);
        }).defaultIfEmpty(0)));
    }

    /** The storage ended and the parcel goes back to its sender. */
    public Mono<Integer> onReturned(UUID eventId, UUID deliveryId, UUID tenantId) {
        return once(eventId).flatMap(first -> !first ? Mono.just(0) : forgetOnFailure(eventId, needOf(deliveryId).flatMap(found ->
                notifications.onAttemptResult(scope(tenantId), found.need(), found.trackingCode(), "FAILED").thenReturn(1))
                .defaultIfEmpty(0)));
    }

    private record Found(com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed need, String trackingCode) { }

    private Mono<Found> needOf(UUID deliveryId) {
        return deliveries.findById(deliveryId).filter(d -> d.getDeliveryNeedId() != null)
                .flatMap(d -> needs.findById(d.getDeliveryNeedId()).map(n -> new Found(n, d.getTrackingCode())));
    }

    /** An event that failed is not remembered: Kafka redelivers it and it must be handled then, not skipped as a duplicate. */
    private Mono<Integer> forgetOnFailure(UUID eventId, Mono<Integer> handling) {
        return handling.doOnError(e -> {
            if (eventId != null) {
                handled.remove(eventId);
            }
        });
    }

    private Mono<Boolean> once(UUID eventId) {
        return Mono.just(eventId == null || handled.add(eventId));
    }

    private static UUID scope(UUID tenantId) {
        return tenantId != null ? tenantId : TenantContextHolder.marketTenant();
    }
}
