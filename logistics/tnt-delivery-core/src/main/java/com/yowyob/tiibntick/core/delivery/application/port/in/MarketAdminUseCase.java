package com.yowyob.tiibntick.core.delivery.application.port.in;

import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a platform administrator (TNT_ADMIN) reads of the market, whatever the tenant: the announcements and the
 * deliveries are not an organisation's data. The actions (cancel) are the use cases of the lifecycle.
 */
public interface MarketAdminUseCase {

    Mono<List<Map<String, Object>>> announcements(String status, UUID tenantId, UUID clientId, int page, int size);

    Mono<Map<String, Object>> announcement(UUID announcementId);

    Mono<List<Map<String, Object>>> deliveries(String status, UUID tenantId, UUID senderId, UUID deliveryPersonId,
                                               String trackingCode, int page, int size);

    Mono<Map<String, Object>> delivery(UUID deliveryId);

    /** Counts of announcements and deliveries by status, all tenants. */
    Mono<Map<String, Object>> stats();
}
