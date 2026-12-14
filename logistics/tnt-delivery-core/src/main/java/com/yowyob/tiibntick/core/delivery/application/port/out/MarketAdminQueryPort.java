package com.yowyob.tiibntick.core.delivery.application.port.out;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/**
 * Read side of the platform administration of the market (announcements and deliveries of every tenant). The
 * rows are compact maps: an administrator's list screen needs identifiers, states and amounts, not aggregates.
 */
public interface MarketAdminQueryPort {

    /** Announcements of every tenant, newest first; {@code null} filters are ignored. */
    Flux<Map<String, Object>> listAnnouncements(String status, UUID tenantId, UUID clientId, int limit, long offset);

    Mono<Map<String, Object>> getAnnouncement(UUID announcementId);

    /** Deliveries of every tenant, newest first; {@code null} filters are ignored. */
    Flux<Map<String, Object>> listDeliveries(String status, UUID tenantId, UUID senderId, UUID deliveryPersonId,
                                             String trackingCode, int limit, long offset);

    Mono<Map<String, Object>> getDelivery(UUID deliveryId);

    /** {@code status -> count} of the announcements of every tenant. */
    Mono<Map<String, Long>> countAnnouncementsByStatus();

    /** {@code status -> count} of the deliveries of every tenant. */
    Mono<Map<String, Long>> countDeliveriesByStatus();
}
