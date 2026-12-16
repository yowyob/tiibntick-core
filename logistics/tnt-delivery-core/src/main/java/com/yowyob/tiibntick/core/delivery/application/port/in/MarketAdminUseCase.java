package com.yowyob.tiibntick.core.delivery.application.port.in;

import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort.ParcelFilter;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a platform administrator (TNT_ADMIN) reads of the market, whatever the tenant: the announcements, the
 * deliveries and the parcels are not an organisation's data. The actions (cancel) are the use cases of the lifecycle.
 * Every list answers a {@link Page}: the rows of the requested page and the total behind the filters.
 */
public interface MarketAdminUseCase {

    /** One page of an administrator's list. */
    record Page(List<Map<String, Object>> items, long total) {
    }

    Mono<Page> announcements(String status, UUID tenantId, UUID clientId, String q, int page, int size);

    Mono<Map<String, Object>> announcement(UUID announcementId);

    Mono<Page> deliveries(String status, UUID tenantId, UUID senderId, UUID deliveryPersonId, String trackingCode,
                          String q, int page, int size);

    Mono<Map<String, Object>> delivery(UUID deliveryId);

    /** Parcels, with the same filters as the read port. */
    Mono<Page> parcels(ParcelFilter filter, int page, int size);

    /** One parcel with its deliveries and the actions the administrator may take on it. */
    Mono<Map<String, Object>> parcel(UUID parcelId);

    /** Counts of parcels by status and the number of returns blocked after the failed-return limit. */
    Mono<Map<String, Object>> parcelStats();

    /** Support queue: {@code RETURN_BLOCKED}, {@code RETURN_GUARANTEE}, {@code UNPUBLISHED_RETURN_DRAFT}. */
    Mono<Page> supportQueue(String type, int page, int size);

    /**
     * An action on a parcel ({@code order_return}, {@code declare_lost}, {@code declare_damaged}); {@code reason} is
     * mandatory. The parcel's table moves it to those states only through the ruling of its open dispute: the call
     * answers 409 {@code RESOLVE_THROUGH_DISPUTE} naming the dispute (or 409 {@code TRANSITION_NOT_PERMITTED}).
     */
    Mono<Map<String, Object>> parcelAction(UUID parcelId, String action, String reason);

    /** Counts of announcements and deliveries by status, all tenants. */
    Mono<Map<String, Object>> stats();
}
