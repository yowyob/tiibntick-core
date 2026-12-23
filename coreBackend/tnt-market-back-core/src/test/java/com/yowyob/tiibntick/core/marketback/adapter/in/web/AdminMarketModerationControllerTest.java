package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketListingUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageProviderReviewUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketListingResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.ProviderReviewResponse;
import com.yowyob.tiibntick.core.marketback.domain.model.ListingStatus;
import com.yowyob.tiibntick.core.marketback.domain.model.ReviewStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Marketplace moderation with an administrator's session (found 2026-12-15: the platform-client routes answered 500
 * to an administrator's bearer token). The use cases are the same; what is proved here is the tenant choice, the
 * mandatory reason, the journal entry with the previous status, and the TNT_ADMIN guard on every route.
 */
class AdminMarketModerationControllerTest {

    private final UUID adminId = UUID.randomUUID();
    private final UUID adminTenant = UUID.randomUUID();
    private final UUID otherTenant = UUID.randomUUID();
    private final UUID listingId = UUID.randomUUID();

    private IManageMarketListingUseCase listings;
    private IManageProviderReviewUseCase reviews;
    private IAdminActionRecorder journal;
    private AdminMarketModerationController controller;
    private TntUserIdentity admin;

    @BeforeEach
    void setUp() {
        listings = mock(IManageMarketListingUseCase.class);
        reviews = mock(IManageProviderReviewUseCase.class);
        journal = mock(IAdminActionRecorder.class);
        when(journal.record(any())).thenReturn(Mono.empty());
        controller = new AdminMarketModerationController(listings, reviews);
        controller.setJournal(journal);
        admin = mock(TntUserIdentity.class);
        when(admin.userId()).thenReturn(adminId);
        when(admin.tenantId()).thenReturn(adminTenant);
    }

    private static MarketListingResponse listing(ListingStatus s) {
        MarketListingResponse r = mock(MarketListingResponse.class);
        when(r.status()).thenReturn(s);
        return r;
    }

    @Test
    void approvingModeratesTheSessionTenantByDefaultAndJournalsTheStatusChange() {
        MarketListingResponse before = listing(ListingStatus.PENDING_REVIEW);
        MarketListingResponse after = listing(ListingStatus.PUBLISHED);
        when(listings.getListing(listingId, adminTenant.toString())).thenReturn(Mono.just(before));
        when(listings.approveListing(listingId, adminId, adminTenant.toString())).thenReturn(Mono.just(after));

        StepVerifier.create(controller.approveListing(listingId, null, admin)).expectNextCount(1).verifyComplete();

        ArgumentCaptor<IAdminActionRecorder.AdminAction> c = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(c.capture());
        assertThat(c.getValue().action()).isEqualTo("MARKET_LISTING_APPROVE");
        assertThat(c.getValue().objectTenantId()).isEqualTo(adminTenant);
        assertThat(c.getValue().details()).containsEntry("previousStatus", "PENDING_REVIEW").containsEntry("newStatus", "PUBLISHED");
    }

    @Test
    void anExplicitTenantIsModeratedInsteadOfTheSessionOne() {
        MarketListingResponse pending = listing(ListingStatus.PENDING_REVIEW);
        when(listings.getListingsPendingModeration(otherTenant.toString())).thenReturn(Flux.just(pending));

        StepVerifier.create(controller.pendingListings(otherTenant, admin)).expectNextCount(1).verifyComplete();

        verify(listings, never()).getListingsPendingModeration(adminTenant.toString());
    }

    @Test
    void rejectingAndSuspendingNeedAReasonAndChangeNothingWithoutOne() {
        StepVerifier.create(controller.rejectListing(listingId, "  ", null, admin))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400)).verify();
        StepVerifier.create(controller.suspendListing(listingId, "", null, admin))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400)).verify();
        verify(listings, never()).rejectListing(any(), any(), any(), any());
        verify(listings, never()).suspendListing(any(), any(), any());
        verify(journal, never()).record(any());
    }

    @Test
    void aSuspensionIsJournalledWithItsReason() {
        MarketListingResponse before = listing(ListingStatus.PUBLISHED);
        MarketListingResponse after = listing(ListingStatus.SUSPENDED);
        when(listings.getListing(listingId, adminTenant.toString())).thenReturn(Mono.just(before));
        when(listings.suspendListing(listingId, "fake offer", adminTenant.toString())).thenReturn(Mono.just(after));

        StepVerifier.create(controller.suspendListing(listingId, " fake offer ", null, admin)).expectNextCount(1).verifyComplete();

        ArgumentCaptor<IAdminActionRecorder.AdminAction> c = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(c.capture());
        assertThat(c.getValue().action()).isEqualTo("MARKET_LISTING_SUSPEND");
        assertThat(c.getValue().reason()).isEqualTo("fake offer");
    }

    @Test
    void anUnknownListingIsNotModeratedNorJournalled() {
        when(listings.getListing(listingId, adminTenant.toString())).thenReturn(Mono.error(new IllegalStateException("not found")));

        StepVerifier.create(controller.approveListing(listingId, null, admin)).expectError(IllegalStateException.class).verify();

        verify(listings, never()).approveListing(any(), any(), any());
        verify(journal, never()).record(any());
    }

    @Test
    void aFailingJournalNeverFailsTheModeration() {
        when(journal.record(any())).thenReturn(Mono.error(new IllegalStateException("db down")));
        ProviderReviewResponse pending = mock(ProviderReviewResponse.class);
        when(pending.status()).thenReturn(ReviewStatus.PENDING_MODERATION);
        ProviderReviewResponse done = mock(ProviderReviewResponse.class);
        when(done.status()).thenReturn(ReviewStatus.PUBLISHED);
        UUID reviewId = UUID.randomUUID();
        when(reviews.getReview(reviewId, adminTenant.toString())).thenReturn(Mono.just(pending));
        when(reviews.approveReview(reviewId, adminId, adminTenant.toString())).thenReturn(Mono.just(done));

        StepVerifier.create(controller.approveReview(reviewId, null, admin)).expectNext(done).verifyComplete();
    }

    @Test
    void archivingAListingNeedsAReasonAndIsJournalledWithItsPreviousStatus() {
        MarketListingResponse before = listing(ListingStatus.PUBLISHED);
        when(listings.getListing(listingId, adminTenant.toString())).thenReturn(Mono.just(before));
        when(listings.deleteListing(listingId, adminTenant.toString())).thenReturn(Mono.empty());

        StepVerifier.create(controller.archiveListing(listingId, " ", null, admin)).expectError(ResponseStatusException.class).verify();
        verify(listings, never()).deleteListing(any(), any());

        StepVerifier.create(controller.archiveListing(listingId, "illegal goods", null, admin)).verifyComplete();
        ArgumentCaptor<IAdminActionRecorder.AdminAction> c = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(c.capture());
        assertThat(c.getValue().action()).isEqualTo("MARKET_LISTING_ARCHIVE");
        assertThat(c.getValue().details()).containsEntry("previousStatus", "PUBLISHED").containsEntry("newStatus", "ARCHIVED");
    }

    @Test
    void flaggingAReviewKeepsItsReasonInTheJournal() {
        ProviderReviewResponse before = mock(ProviderReviewResponse.class);
        when(before.status()).thenReturn(ReviewStatus.PUBLISHED);
        ProviderReviewResponse after = mock(ProviderReviewResponse.class);
        when(after.status()).thenReturn(ReviewStatus.FLAGGED);
        UUID reviewId = UUID.randomUUID();
        when(reviews.getReview(reviewId, adminTenant.toString())).thenReturn(Mono.just(before));
        when(reviews.flagReview(reviewId, "insult", adminTenant.toString())).thenReturn(Mono.just(after));

        StepVerifier.create(controller.flagReview(reviewId, "insult", null, admin)).expectNext(after).verifyComplete();

        ArgumentCaptor<IAdminActionRecorder.AdminAction> c = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(c.capture());
        assertThat(c.getValue().action()).isEqualTo("MARKET_REVIEW_FLAG");
        assertThat(c.getValue().reason()).isEqualTo("insult");
    }

    @Test
    void everyRouteIsReservedToTheAdministrator() {
        assertEveryRouteGuarded(AdminMarketModerationController.class, 13);
    }

    /**
     * Every public route carries {@code @RequirePermission} on a {@code *-admin} resource that no role but TNT_ADMIN
     * holds (its "*" satisfies it), so the route stays reserved to the administrator. The one exception is the
     * moderation of the Market, which the dedicated {@code MARKET_MODERATOR} role also holds (roles chantier of
     * 2026-12-22) — and no other role.
     */
    static void assertEveryRouteGuarded(Class<?> controller, int expectedRoutes) {
        long routes = Arrays.stream(controller.getDeclaredMethods())
                .filter(m -> java.lang.reflect.Modifier.isPublic(m.getModifiers()) && !m.isBridge() && !m.isSynthetic())
                .peek(m -> {
                    com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission guard =
                            m.getAnnotation(com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission.class);
                    assertThat(guard).as(m.getName()).isNotNull();
                    assertThat(guard.resource()).as(m.getName()).endsWith("-admin");
                    String permission = guard.resource() + ":" + guard.action();
                    for (com.yowyob.tiibntick.core.roles.domain.model.TntRole role
                            : com.yowyob.tiibntick.core.roles.domain.model.TntRole.values()) {
                        boolean moderator = role == com.yowyob.tiibntick.core.roles.domain.model.TntRole.MARKET_MODERATOR
                                && guard.resource().equals("market-moderation-admin");
                        if (role != com.yowyob.tiibntick.core.roles.domain.model.TntRole.TNT_ADMIN && !moderator) {
                            assertThat(role.defaultPermissions()).as(m.getName() + " / " + role).doesNotContain(permission);
                        }
                    }
                }).count();
        assertThat(routes).isEqualTo(expectedRoutes);
    }
}
