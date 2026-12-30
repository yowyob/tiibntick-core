package com.yowyob.tiibntick.core.marketback.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.marketback.application.port.in.query.CompareProvidersQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.OfferSearchQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.OfferSort;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.PriceRangeSearchQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.SearchOffersByTypeQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.OfferSearchPage;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.ProviderComparisonResponse;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketSearchIndexPort;
import com.yowyob.tiibntick.core.marketback.application.port.out.IServiceOfferRepository;
import com.yowyob.tiibntick.core.marketback.domain.model.CoverageZone;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketListing;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketListingId;
import com.yowyob.tiibntick.core.marketback.domain.model.Money;
import com.yowyob.tiibntick.core.marketback.domain.model.OfferAvailability;
import com.yowyob.tiibntick.core.marketback.domain.model.PricingRules;
import com.yowyob.tiibntick.core.marketback.domain.model.ProviderType;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceConstraints;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceOffer;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceType;
import com.yowyob.tiibntick.core.marketback.domain.model.VitrineProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

@DisplayName("Offer search and comparison (D-383)")
class MarketSearchApplicationServiceTest {

    private static final String T = "t1";

    private final IMarketListingRepository listings = mock(IMarketListingRepository.class);
    private final IServiceOfferRepository offers = mock(IServiceOfferRepository.class);
    private final MarketSearchApplicationService service =
            new MarketSearchApplicationService(listings, mock(IMarketSearchIndexPort.class), offers);

    private MarketListing douala;
    private MarketListing yaounde;
    private MarketListing draft;

    private MarketListing listing(String name, String city, double rating, boolean published) {
        MarketListing l = MarketListing.create(T, UUID.randomUUID(), ProviderType.AGENCY,
                new VitrineProfile(name, null, null, null, null, null, null, null, null, null, null));
        l.updateCoverage(new CoverageZone(List.of(city), List.of(), null, null, null, null));
        if (rating > 0) {
            l.updateRating(rating);
        }
        if (published) {
            l.publish();
        }
        return l;
    }

    private ServiceOffer offer(MarketListing l, ServiceType type, long base, long perKm, double maxWeight) {
        ServiceOffer o = ServiceOffer.create(T, l.getId(), l.getProviderId(), "offer " + base, type,
                new PricingRules(Money.ofXaf(base), Money.ofXaf(perKm), Money.ofXaf(0), Money.ofXaf(500), null, "XAF", null),
                new ServiceConstraints(maxWeight, 100, 100, 100, 1_000_000, true, true, false, false, 0),
                new OfferAvailability(null, null, null, null, true, false));
        o.activate();
        return o;
    }

    @BeforeEach
    void data() {
        douala = listing("Douala Express", "Douala", 4.5, true);
        yaounde = listing("Yaounde Cargo", "Yaounde", 3.0, true);
        draft = listing("Not published", "Douala", 5.0, false);
        when(listings.findByTenantId(T)).thenReturn(Flux.just(douala, yaounde, draft));
    }

    private void offersOf(MarketListing l, ServiceOffer... os) {
        when(offers.findActiveByListingId(l.getId())).thenReturn(Flux.just(os));
    }

    @Test
    @DisplayName("a draft listing is never searched; zone, rating and price bounds filter; default order is cheapest first")
    void filtersAndDefaultOrder() {
        ServiceOffer cheap = offer(douala, ServiceType.STANDARD_DELIVERY, 1000, 0, 50);
        ServiceOffer dear = offer(douala, ServiceType.EXPRESS_DELIVERY, 4000, 0, 50);
        ServiceOffer other = offer(yaounde, ServiceType.STANDARD_DELIVERY, 2000, 0, 50);
        ServiceOffer hidden = offer(draft, ServiceType.STANDARD_DELIVERY, 100, 0, 50);
        offersOf(douala, dear, cheap);
        offersOf(yaounde, other);
        offersOf(draft, hidden);

        OfferSearchPage all = service.searchOffers(new OfferSearchQuery(T, null, null, null, null, null, 0, 0, null, 0, 0)).block();
        assertThat(all.total()).isEqualTo(3);
        assertThat(all.items()).extracting(h -> h.offer().id()).containsExactly(cheap.getId().value(), other.getId().value(), dear.getId().value());
        assertThat(all.size()).isEqualTo(OfferSearchQuery.DEFAULT_SIZE);

        OfferSearchPage inDouala = service.searchOffers(new OfferSearchQuery(T, null, "douala", null, null, null, 0, 0, null, 0, 10)).block();
        assertThat(inDouala.items()).extracting(h -> h.offer().id()).containsExactly(cheap.getId().value(), dear.getId().value());

        OfferSearchPage rated = service.searchOffers(new OfferSearchQuery(T, null, null, null, null, 4.0, 0, 0, null, 0, 10)).block();
        assertThat(rated.items()).extracting(h -> h.listingId()).containsOnly(douala.getId().value());

        OfferSearchPage priced = service.searchOffers(new OfferSearchQuery(T, null, null, 1500L, 3000L, null, 0, 0, null, 0, 10)).block();
        assertThat(priced.items()).extracting(h -> h.offer().id()).containsExactly(other.getId().value());
    }

    @Test
    @DisplayName("offers that cannot carry the weight are left out; the price follows the weight and the distance")
    void weightAndDistance() {
        ServiceOffer light = offer(douala, ServiceType.STANDARD_DELIVERY, 1000, 100, 5);
        ServiceOffer heavy = offer(douala, ServiceType.HEAVY_CARGO, 3000, 50, 500);
        offersOf(douala, light, heavy);
        offersOf(yaounde);

        OfferSearchPage page = service.searchOffers(new OfferSearchQuery(T, null, null, null, null, null, 20, 10, OfferSort.PRICE_ASC, 0, 10)).block();
        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).offer().id()).isEqualTo(heavy.getId().value());
        assertThat(page.items().get(0).estimatedPriceXaf()).isEqualTo(3500);
    }

    @Test
    @DisplayName("sort by rating, then pages of 2 repeat or skip nothing")
    void ratingSortAndPaging() {
        List<ServiceOffer> all = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            all.add(offer(douala, ServiceType.STANDARD_DELIVERY, 1000L + i * 100, 0, 50));
        }
        all.add(offer(yaounde, ServiceType.STANDARD_DELIVERY, 900, 0, 50));
        when(offers.findActiveByListingId(douala.getId())).thenReturn(Flux.fromIterable(all.subList(0, 5)));
        when(offers.findActiveByListingId(yaounde.getId())).thenReturn(Flux.just(all.get(5)));

        List<UUID> seen = new ArrayList<>();
        for (int p = 0; p < 4; p++) {
            OfferSearchPage page = service.searchOffers(new OfferSearchQuery(T, null, null, null, null, null, 0, 0, OfferSort.RATING_DESC, p, 2)).block();
            assertThat(page.total()).isEqualTo(6);
            page.items().forEach(h -> seen.add(h.offer().id()));
            if (p == 0) {
                assertThat(page.items()).extracting(h -> h.listingId()).containsOnly(douala.getId().value());
            }
        }
        assertThat(seen).hasSize(6).doesNotHaveDuplicates();
        assertThat(seen).containsExactlyInAnyOrderElementsOf(all.stream().map(o -> o.getId().value()).toList());
    }

    @Test
    @DisplayName("by service type goes to the typed query and by price range respects the bounds (the old methods no longer throw)")
    void legacyMethods() {
        ServiceOffer standard = offer(douala, ServiceType.STANDARD_DELIVERY, 1000, 0, 50);
        ServiceOffer express = offer(yaounde, ServiceType.STANDARD_DELIVERY, 3000, 0, 50);
        when(offers.findByServiceType(ServiceType.STANDARD_DELIVERY, T)).thenReturn(Flux.just(express, standard));
        offersOf(douala, standard);
        offersOf(yaounde, express);

        assertThat(service.searchOffersByServiceType(new SearchOffersByTypeQuery(T, ServiceType.STANDARD_DELIVERY, null, 0, 10))
                .collectList().block()).extracting(o -> o.id()).containsExactly(standard.getId().value(), express.getId().value());
        assertThat(service.searchByPriceRange(new PriceRangeSearchQuery(T, null, 2000, 0, 0, 0, 0, 10))
                .collectList().block()).extracting(o -> o.id()).containsExactly(express.getId().value());
    }

    @Test
    @DisplayName("comparison: the cheapest suitable offer of each published listing, cheapest provider first, unknown listings left out")
    void comparison() {
        ServiceOffer a1 = offer(douala, ServiceType.STANDARD_DELIVERY, 2000, 0, 50);
        ServiceOffer a2 = offer(douala, ServiceType.EXPRESS_DELIVERY, 1500, 0, 50);
        ServiceOffer b1 = offer(yaounde, ServiceType.STANDARD_DELIVERY, 1000, 0, 50);
        offersOf(douala, a1, a2);
        offersOf(yaounde, b1);
        when(listings.findById(any(MarketListingId.class), org.mockito.ArgumentMatchers.eq(T))).thenAnswer(i -> {
            MarketListingId id = i.getArgument(0);
            MarketListing found = id.equals(douala.getId()) ? douala : id.equals(yaounde.getId()) ? yaounde
                    : id.equals(draft.getId()) ? draft : null;
            return found == null ? reactor.core.publisher.Mono.empty() : reactor.core.publisher.Mono.just(found);
        });

        ProviderComparisonResponse r = service.compareProviders(new CompareProvidersQuery(T,
                List.of(douala.getId().value(), yaounde.getId().value(), draft.getId().value(), UUID.randomUUID()),
                2, 60, false, false)).block();
        assertThat(r.providers()).extracting(p -> p.listingId())
                .containsExactly(yaounde.getId().value(), douala.getId().value());
        assertThat(r.providers().get(1).estimatedPriceXaf()).isEqualTo(1500);
        assertThat(r.providers().get(0).etaHours()).isEqualTo(2.0);
    }
}
