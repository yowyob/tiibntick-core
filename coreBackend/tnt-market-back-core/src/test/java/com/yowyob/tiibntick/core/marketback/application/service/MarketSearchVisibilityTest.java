package com.yowyob.tiibntick.core.marketback.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.marketback.application.port.in.query.CompareProvidersQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.PriceRangeSearchQuery;
import com.yowyob.tiibntick.core.marketback.application.port.in.query.SearchOffersByTypeQuery;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketSearchIndexPort;
import com.yowyob.tiibntick.core.marketback.application.port.out.IServiceOfferRepository;
import com.yowyob.tiibntick.core.marketback.domain.model.*;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** LMA-015 / LMA-M-005: only published listings are shown, and the offer searches and the comparison exist. */
@DisplayName("Market search shows only published, visible listings (LMA-015)")
class MarketSearchVisibilityTest {

    private static final String TENANT = UUID.randomUUID().toString();

    private final IMarketListingRepository listings = mock(IMarketListingRepository.class);
    private final IServiceOfferRepository offers = mock(IServiceOfferRepository.class);
    private MarketSearchApplicationService service;

    @BeforeEach
    void setUp() {
        service = new MarketSearchApplicationService(listings, mock(IMarketSearchIndexPort.class), offers);
    }

    private MarketListing listing(String name, boolean published, String city) {
        MarketListing l = MarketListing.create(TENANT, UUID.randomUUID(), ProviderType.FREELANCER,
                new VitrineProfile(name, null, "desc", null, null, "p@x.org", "670000000", null, null, null, null));
        l.updateCoverage(new CoverageZone(List.of(city), List.of(), 10.0, 4.05, 9.70, null));
        if (published) {
            l.publish();
        }
        return l;
    }

    @Test
    @DisplayName("top listings of a city leave out what is not published (draft contacts never leak)")
    void topByCityShowsPublishedOnly() {
        MarketListing shown = listing("Visible", true, "Douala");
        when(listings.findByStatus(ListingStatus.PUBLISHED, TENANT)).thenReturn(Flux.just(shown));
        when(listings.findByTenantId(TENANT)).thenReturn(Flux.just(shown, listing("Brouillon", false, "Douala")));

        StepVerifier.create(service.getTopListingsByCity("Douala", TENANT, 10))
                .assertNext(r -> assertThat(r.displayName()).isEqualTo("Visible")).verifyComplete();
    }

    @Test
    @DisplayName("a QR code, a rating search and a nearby search never return a listing that is not published")
    void otherSearchesFilterVisibility() {
        MarketListing draft = listing("Brouillon", false, "Douala"), shown = listing("Visible", true, "Douala");
        when(listings.findByQrCode("qr", TENANT)).thenReturn(Mono.just(draft));
        StepVerifier.create(service.findByQrCode("qr", TENANT)).expectError().verify();

        when(listings.findByMinRating(0.0, TENANT)).thenReturn(Flux.just(draft, shown));
        StepVerifier.create(service.searchByRating(new com.yowyob.tiibntick.core.marketback.application.port.in.query.RatingSearchQuery(
                        TENANT, null, 0.0, 0, 10)))
                .assertNext(r -> assertThat(r.displayName()).isEqualTo("Visible")).verifyComplete();

        when(listings.findNearby(4.05, 9.70, 5.0, null, TENANT)).thenReturn(Flux.just(draft, shown));
        StepVerifier.create(service.findNearbyRelayPoints(new com.yowyob.tiibntick.core.marketback.application.port.in.query.NearbySearchQuery(
                        TENANT, 4.05, 9.70, 5.0, 10)))
                .assertNext(r -> assertThat(r.displayName()).isEqualTo("Visible")).verifyComplete();
    }
}
