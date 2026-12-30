package com.yowyob.tiibntick.core.marketback.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketCampaignRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketEventPublisher;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMerchantContractRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IProviderReviewRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IQuoteRequestRepository;
import com.yowyob.tiibntick.core.marketback.application.security.MarketOwnership;
import com.yowyob.tiibntick.core.marketback.domain.exception.MarketDomainException;
import com.yowyob.tiibntick.core.marketback.domain.model.*;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** LMA-003 / LMA-002: reads by identifier are scoped to the tenant and to the parties of the resource. */
@DisplayName("Market reads — tenant and parties")
class MarketReadScopeTest {

    private static final String TENANT = UUID.randomUUID().toString();
    private static final String OTHER_TENANT = UUID.randomUUID().toString();

    private final MarketOwnership ownership = mock(MarketOwnership.class);
    private final IMerchantContractRepository contracts = mock(IMerchantContractRepository.class);
    private final IMarketCampaignRepository campaigns = mock(IMarketCampaignRepository.class);
    private final IProviderReviewRepository reviews = mock(IProviderReviewRepository.class);

    private MerchantContractApplicationService contractService;
    private MarketCampaignApplicationService campaignService;
    private ProviderReviewApplicationService reviewService;

    private final UUID merchant = UUID.randomUUID(), provider = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        contractService = new MerchantContractApplicationService(ownership, contracts, mock(IMarketEventPublisher.class));
        campaignService = new MarketCampaignApplicationService(ownership, campaigns, mock(IMarketEventPublisher.class),
                mock(com.yowyob.tiibntick.core.marketback.application.security.MarketAccess.class),
                mock(com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository.class));
        reviewService = new ProviderReviewApplicationService(null, ownership, reviews, null, mock(IMarketEventPublisher.class), null);
        when(ownership.requireAny(any(), any(), any(), any(UUID[].class))).thenReturn(Mono.empty());
        when(ownership.requireActor(any(), any())).thenReturn(Mono.empty());
        when(ownership.requireOwner(any(), any(), any())).thenReturn(Mono.empty());
    }

    private MerchantContract contract(String tenant) {
        return MerchantContract.negotiate(tenant, merchant, provider, MarketListingId.generate(),
                new ContractTerms(5.0, 100, 1, 30, null, null), List.of(), LocalDate.now(), LocalDate.now().plusMonths(3));
    }

    @Test
    @DisplayName("a contract of another tenant reads as unknown, whoever asks")
    void contractOfAnotherTenantIsUnknown() {
        MerchantContract foreign = contract(OTHER_TENANT);
        when(contracts.findById(foreign.getId())).thenReturn(Mono.just(foreign));

        StepVerifier.create(contractService.getContract(foreign.getId().value(), TENANT))
                .expectError(MarketDomainException.class).verify();
        verify(ownership, never()).requireAny(any(), any(), any(), any(UUID[].class));
    }

    @Test
    @DisplayName("a contract is read through the ownership check of its two parties")
    void contractReadChecksTheParties() {
        MerchantContract mine = contract(TENANT);
        when(contracts.findById(mine.getId())).thenReturn(Mono.just(mine));

        StepVerifier.create(contractService.getContract(mine.getId().value(), TENANT)).expectNextCount(1).verifyComplete();
        verify(ownership).requireAny(eq(MarketOwnership.CONTRACT), eq(mine.getId().value()), eq(TENANT), eq(merchant), eq(provider));

        when(ownership.requireAny(any(), any(), any(), any(UUID[].class)))
                .thenReturn(Mono.error(new TntRoleException("ROLE_FORBIDDEN", "not yours")));
        StepVerifier.create(contractService.getContract(mine.getId().value(), TENANT))
                .expectError(TntRoleException.class).verify();
    }

    @Test
    @DisplayName("the contracts of a merchant or of a provider are listed only for that party")
    void contractListsAreScopedToTheParty() {
        when(ownership.requireActor(eq(merchant), any())).thenReturn(Mono.error(new TntRoleException("ROLE_FORBIDDEN", "no")));
        StepVerifier.create(contractService.getMerchantContracts(merchant, TENANT)).expectError(TntRoleException.class).verify();
        verify(contracts, never()).findByMerchantId(any(), anyString());

        when(contracts.findByProviderId(provider, TENANT)).thenReturn(Flux.just(contract(TENANT)));
        StepVerifier.create(contractService.getProviderContracts(provider, TENANT)).expectNextCount(1).verifyComplete();
    }

    private MarketCampaign campaign(String tenant, boolean active) {
        MarketCampaign c = MarketCampaign.create(tenant, UUID.randomUUID(), "Promo", CampaignType.PROMO_CODE,
                new DiscountRule(DiscountType.PERCENTAGE, 10, 2000, 0),
                new CampaignScope(true, List.of(), List.of(), List.of()),
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(30), 50, "CODE-" + UUID.randomUUID());
        if (active) {
            c.activate();
        }
        return c;
    }

    @Test
    @DisplayName("a campaign of another tenant reads as unknown")
    void campaignOfAnotherTenantIsUnknown() {
        MarketCampaign foreign = campaign(OTHER_TENANT, true);
        when(campaigns.findById(foreign.getId())).thenReturn(Mono.just(foreign));
        StepVerifier.create(campaignService.getCampaign(foreign.getId().value(), TENANT))
                .expectError(MarketDomainException.class).verify();
    }

    @Test
    @DisplayName("an active campaign is public to the tenant; a draft one (and its promo code) only to its owner")
    void draftCampaignNeedsItsOwner() {
        MarketCampaign active = campaign(TENANT, true), draft = campaign(TENANT, false);
        when(campaigns.findById(active.getId())).thenReturn(Mono.just(active));
        when(campaigns.findById(draft.getId())).thenReturn(Mono.just(draft));

        StepVerifier.create(campaignService.getCampaign(active.getId().value(), TENANT)).expectNextCount(1).verifyComplete();
        verify(ownership, never()).requireOwner(any(), any(), any());

        StepVerifier.create(campaignService.getCampaign(draft.getId().value(), TENANT)).expectNextCount(1).verifyComplete();
        verify(ownership).requireOwner(eq(MarketOwnership.CAMPAIGN), eq(draft.getId().value()), eq(draft.getAdminId()));

        when(ownership.requireOwner(any(), any(), any())).thenReturn(Mono.error(new TntRoleException("ROLE_FORBIDDEN", "no")));
        StepVerifier.create(campaignService.getCampaign(draft.getId().value(), TENANT)).expectError(TntRoleException.class).verify();
    }

    private ProviderReview review(ReviewStatusPlan plan) {
        ProviderReview r = ProviderReview.create(TENANT, MarketOrderId.of(UUID.randomUUID()), UUID.randomUUID(), MarketListingId.generate(),
                UUID.randomUUID(), new Rating(5, 5, 5, 5, 5), "bien", List.of());
        if (plan == ReviewStatusPlan.PUBLISHED) {
            r.approve(UUID.randomUUID());
        }
        return r;
    }

    private enum ReviewStatusPlan { PENDING, PUBLISHED }

    @Test
    @DisplayName("a published review is public; a pending one is read by its author, the provider or an administrator only")
    void pendingReviewIsNotPublic() {
        ProviderReview published = review(ReviewStatusPlan.PUBLISHED), pending = review(ReviewStatusPlan.PENDING);
        when(reviews.findById(published.getId())).thenReturn(Mono.just(published));
        when(reviews.findById(pending.getId())).thenReturn(Mono.just(pending));

        StepVerifier.create(reviewService.getReview(published.getId().value(), TENANT)).expectNextCount(1).verifyComplete();
        verify(ownership, never()).requireAny(any(), any(), any(), any(UUID[].class));

        StepVerifier.create(reviewService.getReview(pending.getId().value(), TENANT)).expectNextCount(1).verifyComplete();
        verify(ownership).requireAny(eq(null), eq(null), eq(TENANT), eq(pending.getClientId()), eq(pending.getProviderId()));

        when(ownership.requireAny(any(), any(), any(), any(UUID[].class)))
                .thenReturn(Mono.error(new TntRoleException("ROLE_FORBIDDEN", "no")));
        StepVerifier.create(reviewService.getReview(pending.getId().value(), TENANT)).expectError(TntRoleException.class).verify();
    }

    @Test
    @DisplayName("the reviews written by a client are listed only for that client")
    void reviewsByClientAreScoped() {
        UUID client = UUID.randomUUID();
        when(ownership.requireActor(eq(client), any())).thenReturn(Mono.error(new TntRoleException("ROLE_FORBIDDEN", "no")));
        StepVerifier.create(reviewService.getReviewsByClient(client, TENANT)).expectError(TntRoleException.class).verify();
        verify(reviews, never()).findByClientId(any(), anyString());
    }
}
