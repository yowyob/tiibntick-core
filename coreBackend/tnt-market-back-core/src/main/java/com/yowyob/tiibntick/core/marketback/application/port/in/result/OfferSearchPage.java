package com.yowyob.tiibntick.core.marketback.application.port.in.result;

import java.util.List;
import java.util.UUID;

/** A page of offers found (D-383); {@code total} counts every offer found, not only this page. */
public record OfferSearchPage(List<Hit> items, int page, int size, long total) {

    /**
     * @param estimatedPriceXaf the price of this offer for the weight and distance of the search
     */
    public record Hit(ServiceOfferResponse offer, UUID listingId, String providerName, double averageRating,
                      int totalReviews, long estimatedPriceXaf) {
    }
}
