package com.yowyob.tiibntick.core.marketback.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.billing.pricing.domain.port.in.IPricingUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IServiceOfferRepository;
import com.yowyob.tiibntick.core.marketback.application.security.MarketOwnership;
import com.yowyob.tiibntick.core.marketback.domain.exception.ServiceOfferNotFoundException;
import com.yowyob.tiibntick.core.marketback.domain.model.*;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** LMA-005: an offer is reached through its listing in the caller's tenant; a missing listing is a refusal, not a skipped check. */
@DisplayName("Market offers — tenant and owner")
class MarketServiceOfferTenantTest {

    private static final String TENANT_A = UUID.randomUUID().toString();
    private static final String TENANT_B = UUID.randomUUID().toString();

    private final MarketOwnership ownership = mock(MarketOwnership.class);
    private final IServiceOfferRepository offers = mock(IServiceOfferRepository.class);
    private final IMarketListingRepository listings = mock(IMarketListingRepository.class);
    private MarketServiceOfferApplicationService service;
    private MarketListing listingOfB;
    private ServiceOffer offerOfB;

    @BeforeEach
    void setUp() {
        service = new MarketServiceOfferApplicationService(ownership, offers, listings, mock(IPricingUseCase.class));
        listingOfB = MarketListing.create(TENANT_B, UUID.randomUUID(), ProviderType.FREELANCER,
                new VitrineProfile("B", null, "d", null, null, "b@x.org", "670000000", null, null, null, null));
        offerOfB = ServiceOffer.create(TENANT_B, listingOfB.getId(), listingOfB.getProviderId(), "Offre B", ServiceType.STANDARD_DELIVERY,
                new PricingRules(Money.ofXaf(1000), Money.ofXaf(100), Money.ofXaf(0), Money.ofXaf(1000), null, "XAF", null),
                new ServiceConstraints(50, 100, 100, 100, 1_000_000, true, true, false, false, 0),
                new OfferAvailability(Set.of(DayOfWeek.values()), null, null, List.of(), true, false));
        when(offers.findById(offerOfB.getId())).thenReturn(Mono.just(offerOfB));
        when(listings.findById(listingOfB.getId(), TENANT_B)).thenReturn(Mono.just(listingOfB));
        when(listings.findById(listingOfB.getId(), TENANT_A)).thenReturn(Mono.empty());
        when(ownership.requireOwner(any(), any(), any())).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("a user of tenant A can neither read, activate nor archive the offer of tenant B")
    void otherTenantCannotTouchTheOffer() {
        UUID id = offerOfB.getId().value();
        StepVerifier.create(service.getOffer(id, TENANT_A)).expectError(ServiceOfferNotFoundException.class).verify();
        StepVerifier.create(service.activateOffer(id, TENANT_A)).expectError(ServiceOfferNotFoundException.class).verify();
        StepVerifier.create(service.archiveOffer(id, TENANT_A)).expectError(ServiceOfferNotFoundException.class).verify();
        verify(offers, never()).save(any());
        verify(ownership, never()).requireOwner(any(), any(), any());
    }

    @Test
    @DisplayName("in its own tenant the offer is read, and a change goes through the ownership check of its listing")
    void ownTenantPassesThroughOwnership() {
        UUID id = offerOfB.getId().value();
        StepVerifier.create(service.getOffer(id, TENANT_B)).assertNext(o -> assertThat(o.id()).isEqualTo(id)).verifyComplete();

        when(offers.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        StepVerifier.create(service.activateOffer(id, TENANT_B)).expectNextCount(1).verifyComplete();
        verify(ownership).requireOwner(MarketOwnership.LISTING, listingOfB.getId().value(), listingOfB.getProviderId());
    }
}
