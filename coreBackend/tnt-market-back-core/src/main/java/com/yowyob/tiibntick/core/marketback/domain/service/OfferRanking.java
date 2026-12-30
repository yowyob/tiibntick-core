package com.yowyob.tiibntick.core.marketback.domain.service;

import com.yowyob.tiibntick.core.marketback.application.port.in.query.OfferSort;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Order and paging of an offer search (D-383). Every order ends with the offer id, so the same search always gives the
 * same sequence and a page boundary never repeats or skips an offer.
 */
public final class OfferRanking {

    /** What is ranked: an offer with its price for the search and its provider's rating. */
    public record Ranked(UUID offerId, long priceXaf, double rating, int reviews) {
    }

    private OfferRanking() {
    }

    public static Comparator<Ranked> comparator(OfferSort sort) {
        Comparator<Ranked> byId = Comparator.comparing(r -> r.offerId().toString());
        return switch (sort) {
            case PRICE_ASC -> Comparator.comparingLong(Ranked::priceXaf)
                    .thenComparing(Comparator.comparingDouble(Ranked::rating).reversed()).thenComparing(byId);
            case PRICE_DESC -> Comparator.comparingLong(Ranked::priceXaf).reversed()
                    .thenComparing(Comparator.comparingDouble(Ranked::rating).reversed()).thenComparing(byId);
            case RATING_DESC -> Comparator.comparingDouble(Ranked::rating).reversed()
                    .thenComparing(Comparator.comparingInt(Ranked::reviews).reversed())
                    .thenComparingLong(Ranked::priceXaf).thenComparing(byId);
        };
    }

    /** The {@code page}-th slice of {@code size} elements of an already sorted list (empty past the end). */
    public static <T> List<T> page(List<T> sorted, int page, int size) {
        long from = (long) page * size;
        if (from >= sorted.size()) {
            return List.of();
        }
        return sorted.subList((int) from, (int) Math.min(sorted.size(), from + size));
    }
}
