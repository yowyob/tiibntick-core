package com.yowyob.tiibntick.core.delivery.application.port.out;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/**
 * Read side of the platform administration of the market (announcements, deliveries and parcels of every tenant). The
 * rows are compact maps: an administrator's list screen needs identifiers, states and amounts, not aggregates. Every
 * list has its {@code count...} twin (same filters) for the {@code X-Total-Count} header.
 */
public interface MarketAdminQueryPort {

    /** Filters of the parcel list; every one is optional. {@code blockedReturn} is the failed-return limit. */
    record ParcelFilter(String status, String trackingCode, String q, UUID tenantId, UUID custodyHubId,
                        Boolean disputed, Integer blockedReturn) {
        public ParcelFilter withBlockedReturn(Integer limit) {
            return new ParcelFilter(status, trackingCode, q, tenantId, custodyHubId, disputed, limit);
        }
    }

    /** Announcements of every tenant, newest first; {@code null} filters are ignored. */
    Flux<Map<String, Object>> listAnnouncements(String status, UUID tenantId, UUID clientId, String q, int limit,
                                                long offset);

    Mono<Long> countAnnouncements(String status, UUID tenantId, UUID clientId, String q);

    Mono<Map<String, Object>> getAnnouncement(UUID announcementId);

    /**
     * Deliveries of every tenant, newest first; {@code null} filters are ignored. The tracking code is the parcel's
     * (the legacy delivery code still resolves); {@code q} also searches it partially.
     */
    Flux<Map<String, Object>> listDeliveries(String status, UUID tenantId, UUID senderId, UUID deliveryPersonId,
                                             String trackingCode, String q, int limit, long offset);

    Mono<Long> countDeliveries(String status, UUID tenantId, UUID senderId, UUID deliveryPersonId,
                               String trackingCode, String q);

    Mono<Map<String, Object>> getDelivery(UUID deliveryId);

    /** Parcels of every tenant, newest first (the tenant is the one of the current or latest delivery). */
    Flux<Map<String, Object>> listParcels(ParcelFilter filter, int limit, long offset);

    Mono<Long> countParcels(ParcelFilter filter);

    Mono<Map<String, Object>> getParcel(UUID parcelId);

    /** The deliveries of one parcel (outbound, return, redelivery), newest first. */
    Flux<Map<String, Object>> deliveriesOfParcel(UUID parcelId);

    /**
     * Incidents linked to the parcel (id, type, severity, status, description, created_at), newest first. Empty when the
     * incident tables are not part of the deployment.
     */
    Flux<Map<String, Object>> incidentsOfParcel(UUID parcelId);

    /**
     * Disputes raised on the parcel (id, reference, status, category, priority, created_at), newest first. Empty when
     * the dispute tables are not part of the deployment.
     */
    Flux<Map<String, Object>> disputesOfParcel(UUID parcelId);

    /** {@code status -> count} of the parcels. */
    Mono<Map<String, Long>> countParcelsByStatus();

    /** Parcels waiting for a return that reached the limit of failed returns. */
    Mono<Long> countBlockedReturns(int maxFailedReturns);

    /** Deliveries whose return guarantee is {@code NOT_HANDLED} or {@code FAILED}. */
    Flux<Map<String, Object>> returnGuaranteeQueue(int limit, long offset);

    /** Return drafts ({@code kind = RETURN}, {@code DRAFT}) still unpublished by their payer. */
    Flux<Map<String, Object>> unpublishedReturnDrafts(int limit, long offset);

    /** {@code status -> count} of the announcements of every tenant. */
    Mono<Map<String, Long>> countAnnouncementsByStatus();

    /** {@code status -> count} of the deliveries of every tenant. */
    Mono<Map<String, Long>> countDeliveriesByStatus();
}
