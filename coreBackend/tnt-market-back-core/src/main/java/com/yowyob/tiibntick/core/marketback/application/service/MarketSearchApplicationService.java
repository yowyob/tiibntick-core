package com.yowyob.tiibntick.core.marketback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.marketback.application.port.in.IMarketSearchUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.CompareProvidersQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.MarketSearchQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.NearbySearchQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.PriceRangeSearchQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.RatingSearchQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.SearchOffersByTypeQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketListingResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.ProviderComparisonResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.ServiceOfferResponse;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketSearchIndexPort;
import com.yowyob.tiibntick.core.marketback.domain.exception.ListingNotFoundException;
import com.yowyob.tiibntick.core.marketback.domain.model.CoverageZone;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketListing;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketListingId;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.OfferSearchQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.OfferSort;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.OfferSearchPage;
import com.yowyob.tiibntick.core.marketback.application.port.out.IServiceOfferRepository;
import com.yowyob.tiibntick.core.marketback.domain.model.ListingStatus;
import com.yowyob.tiibntick.core.marketback.domain.model.OfferAvailability;
import com.yowyob.tiibntick.core.marketback.domain.model.OfferStatus;
import com.yowyob.tiibntick.core.marketback.domain.model.PricingContext;
import com.yowyob.tiibntick.core.marketback.domain.model.PricingRules;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceConstraints;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceOffer;
import com.yowyob.tiibntick.core.marketback.domain.service.OfferRanking;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Application service — Market discovery/search use cases.
 *
 * <p>Implements the listing-scoped members of {@link IMarketSearchUseCase} on top of
 * the same outbound ports {@link MarketListingApplicationService} already uses
 * ({@link IMarketListingRepository}, {@link IMarketSearchIndexPort}) — no new port
 * abstraction was introduced.</p>
 *
 * <p>{@link #findNearbyRelayPoints(NearbySearchQuery)} re-ranks the SQL-prefiltered
 * candidates with tnt-geo-core's {@link GeoPoint#haversineDistanceTo(GeoPoint)} rather
 * than trusting the R2DBC query's row order, since the repository's {@code findNearby}
 * only guarantees a coarse radius filter (see
 * {@code R2dbcMarketListingRepository#findNearby}).</p>
 *
 * <p>The offer searches and the comparison (D-383) read the offers through {@link IServiceOfferRepository}; their
 * order is stable and they are paged.</p>
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MarketSearchApplicationService implements IMarketSearchUseCase {

    private static final int MAX_PAGE_SIZE = 100;

    private final IMarketListingRepository listingRepository;
    private final IMarketSearchIndexPort searchIndexPort;
    private final IServiceOfferRepository offerRepository;

    @Override
    public Flux<MarketListingResponse> searchListings(MarketSearchQuery query) {
        return searchIndexPort.searchListings(query)
                .concatMap(listingId -> listingRepository.findById(MarketListingId.of(listingId), query.tenantId()))
                .filter(MarketListing::isVisible)
                .map(this::toResponse);
    }

    @Override
    public Flux<MarketListingResponse> findNearbyRelayPoints(NearbySearchQuery query) {
        return Flux.defer(() -> {
            GeoPoint origin = GeoPoint.of(query.lat(), query.lng());
            return listingRepository.findNearby(query.lat(), query.lng(), query.radiusKm(), null, query.tenantId())
                    .filter(MarketListing::isVisible)
                    .filter(listing -> listing.getCoverageZone() != null
                            && listing.getCoverageZone().centerLat() != null
                            && listing.getCoverageZone().centerLng() != null)
                    .map(listing -> {
                        CoverageZone zone = listing.getCoverageZone();
                        double distanceKm = origin.haversineDistanceTo(GeoPoint.of(zone.centerLat(), zone.centerLng()));
                        return Map.entry(listing, distanceKm);
                    })
                    .sort(Comparator.comparingDouble(entry -> entry.getValue()))
                    .take(Math.min(Math.max(query.limit(), 0), MAX_PAGE_SIZE))
                    .map(entry -> toResponse(entry.getKey()));
        });
    }

    /** Average speed (km/h) the indicative delivery time of a comparison is computed with. */
    static final double INDICATIVE_SPEED_KMH = 30.0;

    /**
     * Compares providers (D-383): for each listing asked for, the cheapest active offer that can carry the parcel,
     * cheapest provider first (ties by listing id). A listing that is unknown, not published or without a suitable offer
     * is left out. The delivery time is indicative: distance at {@value #INDICATIVE_SPEED_KMH} km/h.
     */
    @Override
    public Mono<ProviderComparisonResponse> compareProviders(CompareProvidersQuery query) {
        if (query.listingIds() == null || query.listingIds().isEmpty()) {
            return Mono.just(new ProviderComparisonResponse(List.of()));
        }
        return Flux.fromIterable(query.listingIds()).distinct()
                .concatMap(id -> listingRepository.findById(MarketListingId.of(id), query.tenantId()))
                .filter(MarketListing::isVisible)
                .concatMap(listing -> offerRepository.findActiveByListingId(listing.getId())
                        .filter(o -> o.getStatus() == OfferStatus.ACTIVE && canCarry(o, query.weightKg(), query.distanceKm())
                                && (!query.express() || o.getAvailability() == null || o.getAvailability().expressAvailable()))
                        .map(o -> Map.entry(o, priceOf(o, query.weightKg(), query.distanceKm(), query.fragile(),
                                query.express(), null, query.tenantId())))
                        .reduce((x, y) -> x.getValue() <= y.getValue() ? x : y)
                        .map(best -> new ProviderComparisonResponse.ProviderComparisonItem(
                                listing.getId().value(), listing.getVitrine().displayName(),
                                listing.getProviderType() == null ? null : listing.getProviderType().name(),
                                listing.getAverageRating(), listing.getTotalReviews(), best.getValue(),
                                query.distanceKm() / INDICATIVE_SPEED_KMH,
                                best.getKey().getAvailability() != null && best.getKey().getAvailability().expressAvailable(),
                                best.getKey().getAvailability() != null && best.getKey().getAvailability().sameDayAvailable(),
                                listing.getVitrine().logoKey())))
                .collectList()
                .map(items -> {
                    List<ProviderComparisonResponse.ProviderComparisonItem> sorted = new java.util.ArrayList<>(items);
                    sorted.sort(Comparator.comparingLong(ProviderComparisonResponse.ProviderComparisonItem::estimatedPriceXaf)
                            .thenComparing(i -> i.listingId().toString()));
                    return new ProviderComparisonResponse(sorted);
                });
    }

    @Override
    public Flux<ServiceOfferResponse> searchOffersByServiceType(SearchOffersByTypeQuery query) {
        return searchOffers(new OfferSearchQuery(query.tenantId(), query.serviceType(), query.city(), null, null, null,
                0, 0, OfferSort.PRICE_ASC, query.page(), query.size()))
                .flatMapMany(page -> Flux.fromIterable(page.items()).map(OfferSearchPage.Hit::offer));
    }

    @Override
    public Flux<ServiceOfferResponse> searchByPriceRange(PriceRangeSearchQuery query) {
        return searchOffers(new OfferSearchQuery(query.tenantId(), null, query.city(), query.minPriceXaf(),
                query.maxPriceXaf() <= 0 ? null : query.maxPriceXaf(), null, query.weightKg(), query.distanceKm(),
                OfferSort.PRICE_ASC, query.page(), query.size()))
                .flatMapMany(page -> Flux.fromIterable(page.items()).map(OfferSearchPage.Hit::offer));
    }

    /**
     * Searches the active offers of the published providers by service, zone, price and rating, in a stable order,
     * paged (D-383). The price of each offer is estimated for the weight and distance of the search.
     */
    @Override
    public Mono<OfferSearchPage> searchOffers(OfferSearchQuery query) {
        int size = query.pageSize();
        int page = query.pageNumber();
        return listingRepository.findByTenantId(query.tenantId())
                .filter(MarketListing::isVisible)
                .filter(l -> query.city() == null || query.city().isBlank()
                        || (l.getCoverageZone() != null && l.getCoverageZone().containsCity(query.city())))
                .filter(l -> query.minRating() == null || l.getAverageRating() >= query.minRating())
                .collectMap(MarketListing::getId, l -> l)
                .flatMap(listings -> offersOf(query, listings.keySet())
                        .filter(o -> o.getStatus() == OfferStatus.ACTIVE && listings.containsKey(o.getListingId())
                                && canCarry(o, query.weightKg(), query.distanceKm()))
                        .map(o -> {
                            MarketListing l = listings.get(o.getListingId());
                            long price = priceOf(o, query.weightKg(), query.distanceKm(), false, false, query.city(),
                                    query.tenantId());
                            return new Found(o, l, price);
                        })
                        .filter(f -> (query.minPriceXaf() == null || f.price >= query.minPriceXaf())
                                && (query.maxPriceXaf() == null || f.price <= query.maxPriceXaf()))
                        .collectList()
                        .map(found -> {
                            Comparator<Found> order = Comparator.comparing(
                                    f -> new OfferRanking.Ranked(f.offer.getId().value(), f.price,
                                            f.listing.getAverageRating(), f.listing.getTotalReviews()),
                                    OfferRanking.comparator(query.sortOrDefault()));
                            List<Found> sorted = new java.util.ArrayList<>(found);
                            sorted.sort(order);
                            List<OfferSearchPage.Hit> items = OfferRanking.page(sorted, page, size).stream()
                                    .map(f -> new OfferSearchPage.Hit(offerResponse(f.offer), f.listing.getId().value(),
                                            f.listing.getVitrine().displayName(), f.listing.getAverageRating(),
                                            f.listing.getTotalReviews(), f.price))
                                    .toList();
                            return new OfferSearchPage(items, page, size, sorted.size());
                        }));
    }

    private record Found(ServiceOffer offer, MarketListing listing, long price) {
    }

    private Flux<ServiceOffer> offersOf(OfferSearchQuery query, java.util.Set<MarketListingId> listings) {
        return query.serviceType() != null
                ? offerRepository.findByServiceType(query.serviceType(), query.tenantId())
                : Flux.fromIterable(listings).concatMap(offerRepository::findActiveByListingId);
    }

    private static boolean canCarry(ServiceOffer o, double weightKg, double distanceKm) {
        ServiceConstraints c = o.getServiceConstraints();
        return c == null
                || ((c.maxWeightKg() <= 0 || weightKg <= c.maxWeightKg())
                && (c.maxDistanceKm() <= 0 || distanceKm <= c.maxDistanceKm()));
    }

    private static long priceOf(ServiceOffer o, double weightKg, double distanceKm, boolean fragile, boolean express,
                                String city, String tenantId) {
        if (o.getPricingRules() == null) {
            return 0;
        }
        return o.getPricingRules().estimate(new PricingContext(distanceKm, weightKg, weightKg, 0, fragile, false,
                false, express, false, o.getServiceType(), city, tenantId)).amount();
    }

    private ServiceOfferResponse offerResponse(ServiceOffer o) {
        PricingRules pricing = o.getPricingRules();
        ServiceConstraints constraints = o.getServiceConstraints();
        OfferAvailability availability = o.getAvailability();
        return new ServiceOfferResponse(
                o.getId().value(), o.getListingId().value(), o.getProviderId(),
                o.getName(), o.getDescription(), o.getServiceType(), o.getStatus(),
                pricing != null && pricing.basePrice() != null ? pricing.basePrice().amount() : 0L,
                pricing != null && pricing.perKmRate() != null ? pricing.perKmRate().amount() : 0L,
                pricing != null && pricing.perKgRate() != null ? pricing.perKgRate().amount() : 0L,
                pricing != null && pricing.minimumPrice() != null ? pricing.minimumPrice().amount() : 0L,
                constraints != null ? constraints.maxWeightKg() : 0,
                constraints != null ? constraints.maxDistanceKm() : 0,
                constraints != null && constraints.acceptsFragile(),
                constraints != null && constraints.acceptsPerishable(),
                availability != null && availability.expressAvailable(),
                availability != null && availability.sameDayAvailable(),
                o.getCreatedAt(), o.getUpdatedAt());
    }

    @Override
    public Flux<MarketListingResponse> searchByRating(RatingSearchQuery query) {
        int size = Math.min(Math.max(query.size(), 0), MAX_PAGE_SIZE);
        return listingRepository.findByMinRating(query.minRating(), query.tenantId())
                .filter(MarketListing::isVisible)
                .filter(listing -> query.city() == null || query.city().isBlank()
                        || (listing.getCoverageZone() != null && listing.getCoverageZone().containsCity(query.city())))
                .collectList()
                .flatMapMany(all -> {
                    // stable order (rating, reviews, id) so that pages never repeat or skip a listing
                    List<MarketListing> sorted = new java.util.ArrayList<>(all);
                    sorted.sort(Comparator.comparingDouble(MarketListing::getAverageRating).reversed()
                            .thenComparing(Comparator.comparingInt(MarketListing::getTotalReviews).reversed())
                            .thenComparing(l -> l.getId().value().toString()));
                    return Flux.fromIterable(OfferRanking.page(sorted, Math.max(query.page(), 0), size));
                })
                .map(this::toResponse);
    }

    @Override
    public Flux<MarketListingResponse> getTopListingsByCity(String city, String tenantId, int limit) {
        // only what is published and visible: a draft, rejected or suspended listing and its contacts stay hidden
        return listingRepository.findByStatus(ListingStatus.PUBLISHED, tenantId)
                .filter(MarketListing::isVisible)
                .filter(listing -> listing.getCoverageZone() != null && listing.getCoverageZone().containsCity(city))
                .sort(Comparator.comparingDouble(MarketListing::getAverageRating).reversed())
                .take(Math.min(Math.max(limit, 0), MAX_PAGE_SIZE))
                .map(this::toResponse);
    }

    @Override
    public Mono<MarketListingResponse> findByQrCode(String qrCode, String tenantId) {
        return listingRepository.findByQrCode(qrCode, tenantId)
                .filter(MarketListing::isVisible)
                .switchIfEmpty(Mono.error(new ListingNotFoundException("qrCode=" + qrCode)))
                .map(this::toResponse);
    }

    // -------------------------------------------------------
    // Mapper (mirrors MarketListingApplicationService#toResponse)
    // -------------------------------------------------------

    private MarketListingResponse toResponse(MarketListing l) {
        CoverageZone zone = l.getCoverageZone();
        return new MarketListingResponse(
                l.getId().value(),
                l.getTenantId(),
                l.getProviderId(),
                l.getProviderType(),
                l.getStatus(),
                l.getVitrine().displayName(),
                l.getVitrine().tagline(),
                l.getVitrine().description(),
                l.getVitrine().logoKey(),
                l.getVitrine().bannerKey(),
                l.getVitrine().contactPhone(),
                l.getVitrine().contactEmail(),
                l.getVitrine().websiteUrl(),
                zone != null ? zone.cities() : List.of(),
                zone != null ? zone.radiusKm() : null,
                zone != null ? zone.centerLat() : null,
                zone != null ? zone.centerLng() : null,
                l.getSeoSlug(),
                l.getAverageRating(),
                l.getTotalReviews(),
                l.getViewCount(),
                l.getConversionCount(),
                l.getPublishedAt(),
                l.getCreatedAt(),
                l.getUpdatedAt());
    }
}
