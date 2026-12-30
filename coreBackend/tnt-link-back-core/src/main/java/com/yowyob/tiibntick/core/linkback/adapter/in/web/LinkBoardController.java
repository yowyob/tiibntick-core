package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CreateDeliveryAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.RespondToAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.SelectAnnouncementResponseCommand;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.BidOnBoardEntryRequest;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.PublishBoardEntryRequest;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.BoardEntryResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.BoardEntryResponseMapper;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageLinkBoardUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryLinkBoardUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.BoardOfferRequest;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.request.PublishListingRequest;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.BoardListingResponse;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardAllocation;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingKind;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Generic Link business API for the delivery bulletin board — a thin façade over
 * tnt-delivery-core's {@code DeliveryAnnouncementUseCase}/{@code DeliveryQueryUseCase}.
 * The single entry point the Link BFF calls; must never be bypassed in favour of
 * calling tnt-delivery-core directly (see coreBackend architecture decision).
 *
 * @author Dilane PAFE
 */
@Tag(name = "Link Board", description = "Delivery bulletin board / bidding for the TiiBnTick Link network")
@RestController
@RequestMapping("/api/v1/platform/link/board")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class LinkBoardController {

    private final ManageLinkBoardUseCase manageUseCase;
    private final QueryLinkBoardUseCase queryUseCase;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.ManageBoardListingsUseCase listingsUseCase;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.QueryBoardListingsUseCase listingQueries;

    @Operation(summary = "Publish a new delivery announcement to the board")
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public Mono<BoardEntryResponse> publish(
            @Valid @RequestBody PublishBoardEntryRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        var command = new CreateDeliveryAnnouncementCommand(
                currentUser.tenantId(),
                resolveActorId(currentUser),
                request.title(),
                request.description(),
                request.offeredAmount(),
                request.currency(),
                request.packageSpec(),
                request.pickupAddress(),
                request.deliveryAddress(),
                request.recipient(),
                request.urgency());
        return listingsUseCase.publishTransport(command, null, null, null, null)
                .map(p -> BoardEntryResponseMapper.toResponse(p.announcement()));
    }

    @Operation(summary = "Bid on an open board entry")
    @PostMapping("/{announcementId}/bid")
    @PreAuthorize("isAuthenticated()")
    public Mono<BoardEntryResponse> bid(
            @PathVariable UUID announcementId,
            @Valid @RequestBody BidOnBoardEntryRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        var command = new RespondToAnnouncementCommand(
                currentUser.tenantId(), announcementId, resolveActorId(currentUser),
                request.estimatedArrivalTime(), request.note());
        return listingsUseCase.bidTransport(command).map(BoardEntryResponseMapper::toResponse);
    }

    @Operation(summary = "Elect a delivery person's bid, creating the delivery")
    @PostMapping("/{announcementId}/elect/{responseId}")
    @PreAuthorize("isAuthenticated()")
    public Mono<BoardEntryResponse> elect(
            @PathVariable UUID announcementId,
            @PathVariable UUID responseId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        var command = new SelectAnnouncementResponseCommand(
                currentUser.tenantId(), announcementId, resolveActorId(currentUser), responseId);
        return listingsUseCase.electTransport(command).map(BoardEntryResponseMapper::toResponse);
    }

    @Operation(summary = "Cancel a board entry")
    @DeleteMapping("/{announcementId}")
    @PreAuthorize("isAuthenticated()")
    public Mono<Void> cancel(
            @PathVariable UUID announcementId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return listingsUseCase.cancelTransport(currentUser.tenantId(), announcementId, resolveActorId(currentUser));
    }

    @Operation(summary = "Get a board entry by id")
    @GetMapping("/{announcementId}")
    public Mono<BoardEntryResponse> getById(
            @PathVariable UUID announcementId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return queryUseCase.findById(currentUser.tenantId(), announcementId)
                .map(BoardEntryResponseMapper::toResponse);
    }

    @Operation(summary = "List all open board entries")
    @GetMapping("/open")
    public Flux<BoardEntryResponse> open(@Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return queryUseCase.findOpen(currentUser.tenantId()).map(BoardEntryResponseMapper::toResponse);
    }

    @Operation(summary = "List my own published board entries")
    @GetMapping("/mine")
    public Flux<BoardEntryResponse> mine(@Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return queryUseCase.findMine(currentUser.tenantId(), resolveActorId(currentUser))
                .map(BoardEntryResponseMapper::toResponse);
    }

    // ── Listings: transport and storage with price, allocation, lifetime and radius ──

    @Operation(summary = "Publish a transport or storage entry (price, auction or first come, lifetime, visibility radius)")
    @PostMapping("/listings")
    @PreAuthorize("isAuthenticated()")
    public Mono<BoardListingResponse.Published> publishListing(
            @Valid @RequestBody PublishListingRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        UUID actor = resolveActorId(currentUser);
        BoardListingKind kind = enumOf(BoardListingKind.class, request.kind(), "kind");
        BoardAllocation allocation = request.allocation() == null || request.allocation().isBlank()
                ? BoardAllocation.AUCTION : enumOf(BoardAllocation.class, request.allocation(), "allocation");
        Duration lifetime = request.lifetimeMinutes() == null ? null : Duration.ofMinutes(request.lifetimeMinutes());
        if (kind == BoardListingKind.TRANSPORT) {
            if (request.packageSpec() == null || request.pickupAddress() == null || request.deliveryAddress() == null
                    || request.recipient() == null || request.urgency() == null) {
                return Mono.error(new IllegalArgumentException(
                        "A transport entry needs packageSpec, pickupAddress, deliveryAddress, recipient and urgency"));
            }
            var command = new CreateDeliveryAnnouncementCommand(currentUser.tenantId(), actor, request.title(),
                    request.description(), request.price(), request.currency(), request.packageSpec(),
                    request.pickupAddress(), request.deliveryAddress(), request.recipient(), request.urgency());
            return listingsUseCase.publishTransport(command, allocation, request.radiusKm(), lifetime, request.requiredVehicleType())
                    .map(p -> BoardListingResponse.Published.of(p.listing(), p.announcement(), p.warnings()));
        }
        if (request.latitude() == null || request.longitude() == null || request.storageDays() == null) {
            return Mono.error(new IllegalArgumentException("A storage entry needs latitude, longitude and storageDays"));
        }
        return listingsUseCase.publishStorage(currentUser.tenantId(), actor, request.title(), request.description(),
                        request.price(), request.currency(), allocation, GeoPoint.of(request.latitude(), request.longitude()),
                        request.radiusKm(), lifetime, request.storageDays())
                .map(p -> BoardListingResponse.Published.of(p.listing(), null, p.warnings()));
    }

    @Operation(summary = "Open entries visible from a point (their radius covers it), nearest first; kinds=TRANSPORT,STORAGE")
    @GetMapping("/listings/nearby")
    public Flux<BoardListingResponse> nearby(
            @RequestParam double lat, @RequestParam double lng,
            @RequestParam(value = "kinds", required = false) String kinds,
            @RequestParam(value = "limit", defaultValue = "50") int limit,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        Set<BoardListingKind> wanted = new HashSet<>();
        if (kinds != null && !kinds.isBlank()) {
            for (String k : kinds.split(",")) {
                wanted.add(enumOf(BoardListingKind.class, k, "kinds"));
            }
        }
        return listingQueries.nearby(currentUser.tenantId(), resolveActorId(currentUser), GeoPoint.of(lat, lng), wanted, limit).map(BoardListingResponse::of);
    }

    @Operation(summary = "My own board entries, newest first")
    @GetMapping("/listings/mine")
    public Flux<BoardListingResponse> myListings(
            @RequestParam(value = "limit", defaultValue = "50") int limit,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return listingQueries.mine(currentUser.tenantId(), resolveActorId(currentUser), limit).map(BoardListingResponse::of);
    }

    @Operation(summary = "A board entry")
    @GetMapping("/listings/{listingId}")
    public Mono<BoardListingResponse> listing(
            @PathVariable UUID listingId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return listingQueries.get(currentUser.tenantId(), resolveActorId(currentUser), listingId).map(BoardListingResponse::of);
    }

    @Operation(summary = "Take a first-come storage entry: exactly one taker gets it")
    @PostMapping("/listings/{listingId}/claim")
    @PreAuthorize("isAuthenticated()")
    public Mono<BoardListingResponse> claim(
            @PathVariable UUID listingId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return listingsUseCase.claimStorage(currentUser.tenantId(), listingId, resolveActorId(currentUser)).map(BoardListingResponse::of);
    }

    @Operation(summary = "Make (or replace) my offer on an auction storage entry")
    @PostMapping("/listings/{listingId}/offers")
    @PreAuthorize("isAuthenticated()")
    public Mono<BoardListingResponse.Offer> offer(
            @PathVariable UUID listingId,
            @Valid @RequestBody BoardOfferRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return listingsUseCase.offerOnStorage(currentUser.tenantId(), listingId, resolveActorId(currentUser),
                request.amount(), request.note()).map(BoardListingResponse.Offer::of);
    }

    @Operation(summary = "The offers on my storage entry, cheapest first (owner only)")
    @GetMapping("/listings/{listingId}/offers")
    public Flux<BoardListingResponse.Offer> offers(
            @PathVariable UUID listingId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return listingQueries.offersOf(currentUser.tenantId(), listingId, resolveActorId(currentUser)).map(BoardListingResponse.Offer::of);
    }

    @Operation(summary = "Accept one offer on my storage entry (owner only)")
    @PostMapping("/listings/{listingId}/accept/{offerId}")
    @PreAuthorize("isAuthenticated()")
    public Mono<BoardListingResponse> accept(
            @PathVariable UUID listingId, @PathVariable UUID offerId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return listingsUseCase.acceptStorageOffer(currentUser.tenantId(), listingId, resolveActorId(currentUser), offerId)
                .map(BoardListingResponse::of);
    }

    @Operation(summary = "Cancel my open storage entry (a transport entry is cancelled through its announcement)")
    @DeleteMapping("/listings/{listingId}")
    @PreAuthorize("isAuthenticated()")
    public Mono<BoardListingResponse> cancelListing(
            @PathVariable UUID listingId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return listingsUseCase.cancelStorage(currentUser.tenantId(), listingId, resolveActorId(currentUser)).map(BoardListingResponse::of);
    }

    private static <E extends Enum<E>> E enumOf(Class<E> type, String raw, String field) {
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Unknown " + field + ": " + raw);
        }
    }

    private UUID resolveActorId(TntUserIdentity currentUser) {
        return currentUser.userId();
    }
}
