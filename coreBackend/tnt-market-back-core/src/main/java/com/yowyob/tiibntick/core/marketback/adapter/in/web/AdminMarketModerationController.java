package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketListingUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageProviderReviewUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketListingResponse;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.ProviderReviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Marketplace moderation for a platform administrator (TNT_ADMIN), with the administrator's own session.
 *
 * <p>The routes under {@code /api/v1/platform/market/**} sit behind the platform-client security chain
 * ({@code X-Client-Id}/{@code X-Api-Key}), which ignores the administrator's bearer token: from an administration
 * console they answered 500 (no user identity) — found 2026-12-15. These routes live under the JWT chain instead
 * and reuse the same use cases.</p>
 *
 * <p>Moderation is tenant-scoped in the use cases. The administrator moderates the tenant of their session by
 * default, or any tenant through the explicit {@code tenantId} parameter (a narrow, audited cross-tenant action, like
 * the other administrator routes of decision D-201/D-207). Every state change is written to the immutable
 * administrator journal with its reason and the previous state.</p>
 */
@Tag(name = "Market moderation (administrator)", description = "TNT_ADMIN: approve, reject or suspend listings and reviews")
@RestController
@RequestMapping("/api/v1/admin/market")
@SecurityRequirement(name = "bearerAuth")
public class AdminMarketModerationController extends AdminMarketSupport {

    private final IManageMarketListingUseCase listings;
    private final IManageProviderReviewUseCase reviews;

    public AdminMarketModerationController(IManageMarketListingUseCase listings, IManageProviderReviewUseCase reviews) {
        this.listings = listings;
        this.reviews = reviews;
    }

    // ── listings ─────────────────────────────────────────────────────────────

    @Operation(summary = "Listings waiting for moderation (TNT_ADMIN)")
    @GetMapping("/listings/pending-moderation")
    @RequirePermission(resource = "market-moderation-admin", action = "read")
    public Flux<MarketListingResponse> pendingListings(
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return listings.getListingsPendingModeration(tenantOf(tenantId, admin));
    }

    @Operation(summary = "Approve a listing pending review: generates its SEO slug and publishes it (TNT_ADMIN)")
    @PostMapping("/listings/{id}/approve")
    @RequirePermission(resource = "market-moderation-admin", action = "manage")
    public Mono<MarketListingResponse> approveListing(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return change(admin, "MARKET_LISTING_APPROVE", "MARKET_LISTING", id, tenant, null,
                listings.getListing(id, tenant), MarketListingResponse::status,
                () -> listings.approveListing(id, admin.userId(), tenant));
    }

    @Operation(summary = "Reject a listing pending review, with a reason (TNT_ADMIN)")
    @PostMapping("/listings/{id}/reject")
    @RequirePermission(resource = "market-moderation-admin", action = "manage")
    public Mono<MarketListingResponse> rejectListing(
            @PathVariable UUID id,
            @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_LISTING_REJECT", "MARKET_LISTING", id,
                tenant, reason, listings.getListing(id, tenant), MarketListingResponse::status,
                () -> listings.rejectListing(id, admin.userId(), reason.trim(), tenant))));
    }

    @Operation(summary = "Suspend a listing for a policy violation, with a reason (TNT_ADMIN)")
    @PostMapping("/listings/{id}/suspend")
    @RequirePermission(resource = "market-moderation-admin", action = "manage")
    public Mono<MarketListingResponse> suspendListing(
            @PathVariable UUID id,
            @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_LISTING_SUSPEND", "MARKET_LISTING", id,
                tenant, reason, listings.getListing(id, tenant), MarketListingResponse::status,
                () -> listings.suspendListing(id, reason.trim(), tenant))));
    }


    @Operation(summary = "One listing, whatever its status (TNT_ADMIN)")
    @GetMapping("/listings/{id}")
    @RequirePermission(resource = "market-moderation-admin", action = "read")
    public Mono<MarketListingResponse> listing(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return listings.getListing(id, tenantOf(tenantId, admin));
    }

    @Operation(summary = "The listings of one provider, whatever their status (TNT_ADMIN)")
    @GetMapping("/listings/by-provider/{providerId}")
    @RequirePermission(resource = "market-moderation-admin", action = "read")
    public Flux<MarketListingResponse> listingsOfProvider(
            @PathVariable UUID providerId,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return listings.getListingsByProvider(providerId, tenantOf(tenantId, admin));
    }

    @Operation(summary = "Take a published listing off the public site, with a reason (TNT_ADMIN)")
    @PostMapping("/listings/{id}/unpublish")
    @RequirePermission(resource = "market-moderation-admin", action = "manage")
    public Mono<MarketListingResponse> unpublishListing(
            @PathVariable UUID id,
            @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_LISTING_UNPUBLISH", "MARKET_LISTING", id,
                tenant, reason, listings.getListing(id, tenant), MarketListingResponse::status,
                () -> listings.unpublishListing(id, tenant))));
    }

    @Operation(summary = "Archive a listing and remove it from the search index, with a reason (TNT_ADMIN)")
    @DeleteMapping("/listings/{id}")
    @RequirePermission(resource = "market-moderation-admin", action = "manage")
    public Mono<Void> archiveListing(
            @PathVariable UUID id,
            @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> listings.getListing(id, tenant)
                .flatMap(before -> listings.deleteListing(id, tenant)
                        .then(Mono.defer(() -> record(admin, "MARKET_LISTING_ARCHIVE", "MARKET_LISTING", id, tenant,
                                reason.trim(), before.status(), "ARCHIVED"))))));
    }

    // ── reviews ──────────────────────────────────────────────────────────────

    @Operation(summary = "Reviews waiting for moderation (TNT_ADMIN)")
    @GetMapping("/reviews/pending")
    @RequirePermission(resource = "market-moderation-admin", action = "read")
    public Flux<ProviderReviewResponse> pendingReviews(
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return reviews.getPendingModerationReviews(tenantOf(tenantId, admin));
    }

    @Operation(summary = "Approve (publish) a pending review (TNT_ADMIN)")
    @PostMapping("/reviews/{id}/approve")
    @RequirePermission(resource = "market-moderation-admin", action = "manage")
    public Mono<ProviderReviewResponse> approveReview(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return change(admin, "MARKET_REVIEW_APPROVE", "MARKET_REVIEW", id, tenant, null,
                reviews.getReview(id, tenant), ProviderReviewResponse::status,
                () -> reviews.approveReview(id, admin.userId(), tenant));
    }

    @Operation(summary = "Reject a pending review, with a reason (TNT_ADMIN)")
    @PostMapping("/reviews/{id}/reject")
    @RequirePermission(resource = "market-moderation-admin", action = "manage")
    public Mono<ProviderReviewResponse> rejectReview(
            @PathVariable UUID id,
            @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_REVIEW_REJECT", "MARKET_REVIEW", id,
                tenant, reason, reviews.getReview(id, tenant), ProviderReviewResponse::status,
                () -> reviews.rejectReview(id, admin.userId(), reason.trim(), tenant))));
    }

    @Operation(summary = "One review, whatever its status (TNT_ADMIN)")
    @GetMapping("/reviews/{id}")
    @RequirePermission(resource = "market-moderation-admin", action = "read")
    public Mono<ProviderReviewResponse> review(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return reviews.getReview(id, tenantOf(tenantId, admin));
    }

    @Operation(summary = "Send a published review back to moderation, with a reason (TNT_ADMIN)")
    @PostMapping("/reviews/{id}/flag")
    @RequirePermission(resource = "market-moderation-admin", action = "manage")
    public Mono<ProviderReviewResponse> flagReview(
            @PathVariable UUID id,
            @RequestParam String reason,
            @RequestParam(required = false) UUID tenantId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        String tenant = tenantOf(tenantId, admin);
        return requireReason(reason).then(Mono.defer(() -> change(admin, "MARKET_REVIEW_FLAG", "MARKET_REVIEW", id, tenant,
                reason, reviews.getReview(id, tenant), ProviderReviewResponse::status,
                () -> reviews.flagReview(id, reason.trim(), tenant))));
    }
}
