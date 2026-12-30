package com.yowyob.tiibntick.core.marketback.application.port.in.query;

import com.yowyob.tiibntick.core.marketback.domain.model.ServiceType;

/**
 * Query — search the active service offers of the published providers (D-383).
 *
 * @param serviceType  {@code null} = any service
 * @param city         zone: the offer's provider covers this city; {@code null} = anywhere
 * @param minPriceXaf  lower bound of the estimated price, {@code null} = none
 * @param maxPriceXaf  upper bound of the estimated price, {@code null} = none
 * @param minRating    minimum average rating of the provider, {@code null} = none
 * @param weightKg     weight and distance the price is estimated for (0 = base price only); offers that cannot carry
 *                     this weight or distance are left out
 * @param sort         default {@link OfferSort#PRICE_ASC}
 * @param page         from 0
 * @param size         default 20, at most 100
 */
public record OfferSearchQuery(
        String tenantId,
        ServiceType serviceType,
        String city,
        Long minPriceXaf,
        Long maxPriceXaf,
        Double minRating,
        double weightKg,
        double distanceKm,
        OfferSort sort,
        int page,
        int size
) {
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public int pageSize() {
        return size <= 0 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
    }

    public int pageNumber() {
        return Math.max(page, 0);
    }

    public OfferSort sortOrDefault() {
        return sort == null ? OfferSort.PRICE_ASC : sort;
    }
}
