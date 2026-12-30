package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryAnnouncementUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CreateDeliveryAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.RespondToAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.SelectAnnouncementResponseCommand;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.DeliveryAnnouncement;
import com.yowyob.tiibntick.core.delivery.domain.model.entity.AnnouncementResponse;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.AnnouncementDetails;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageBoardListingsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageDaoRulesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryBoardListingsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.BoardListingRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.StandingHoldRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.BoardListingException;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardAllocation;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListing;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingKind;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardOffer;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BoardListingService implements ManageBoardListingsUseCase, QueryBoardListingsUseCase {

    static final int MAX_LIST = 100;

    private final BoardListingRepository listings;
    private final DeliveryAnnouncementUseCase announcements;
    private final ManageDaoRulesUseCase rules;
    private final StandingHoldRepository holds;

    // ── Publication ─────────────────────────────────────────────────────

    @Override
    public Mono<Publication> publishTransport(CreateDeliveryAnnouncementCommand c, BoardAllocation allocation,
                                              Double radiusKm, Duration lifetime, String requiredVehicleType) {
        var coords = c.pickupAddress() == null ? null : c.pickupAddress().coordinates();
        if (coords == null) {
            return Mono.error(new BoardListingException("The pickup address needs coordinates to be shown on the map"));
        }
        GeoPoint place = GeoPoint.of(coords.latitude(), coords.longitude());
        String vehicle = requiredVehicleType == null || requiredVehicleType.isBlank() ? null : requiredVehicleType.trim().toUpperCase();
        Instant now = Instant.now();
        // Checked before anything is published: an enforcing zone refuses without leaving an announcement behind.
        return rules.enforce(c.tenantId(), place, new DaoRuleContext(vehicle,
                        c.packageSpec() == null ? null : c.packageSpec().weightKg(), now, null))
                .flatMap(warnings -> {
                    AnnouncementDetails base = c.details() == null ? AnnouncementDetails.EMPTY : c.details();
                    AnnouncementDetails details = vehicle == null ? base : base.merge(new AnnouncementDetails(
                            vehicle, null, null, null, null, null, null, null, null, null));
                    var command = new CreateDeliveryAnnouncementCommand(c.tenantId(), c.clientId(), c.title(), c.description(),
                            c.offeredAmount(), c.currency(), c.pricingMode(), c.packageSpec(), c.pickupAddress(),
                            c.deliveryAddress(), c.recipient(), c.urgency(), c.existingParcel(), c.sender(), details);
                    return announcements.publishAnnouncement(command).flatMap(announcement -> {
                        BoardListing listing = BoardListing.publish(c.tenantId(), c.clientId(), BoardListingKind.TRANSPORT,
                                announcement.getId(), c.title(), c.description(), c.offeredAmount(), c.currency(),
                                allocation, place, radiusKm, lifetime, null, now);
                        return listings.save(listing)
                                .map(saved -> new Publication(saved, announcement, warnings))
                                // The announcement must not outlive a listing that could not be kept.
                                .onErrorResume(ex -> announcements.cancelAnnouncement(c.tenantId(), announcement.getId(), c.clientId())
                                        .onErrorResume(e -> Mono.empty()).then(Mono.error(ex)));
                    });
                });
    }

    @Override
    public Mono<Publication> publishStorage(UUID tenantId, UUID ownerId, String title, String description, BigDecimal price,
                                            String currency, BoardAllocation allocation, GeoPoint place, Double radiusKm,
                                            Duration lifetime, int storageDays) {
        Instant now = Instant.now();
        BoardListing listing;
        try {
            listing = BoardListing.publish(tenantId, ownerId, BoardListingKind.STORAGE, null, title, description, price,
                    currency, allocation, place, radiusKm, lifetime, storageDays, now);
        } catch (BoardListingException e) {
            return Mono.error(e);
        }
        BoardListing toSave = listing;
        return rules.enforce(tenantId, place, new DaoRuleContext(null, null, now, null))
                .flatMap(warnings -> listings.save(toSave).map(saved -> new Publication(saved, null, warnings)));
    }

    // ── Transport: bids, election, cancellation ─────────────────────────

    @Override
    public Mono<DeliveryAnnouncement> bidTransport(RespondToAnnouncementCommand command) {
        UUID bidder = command.deliveryPersonId();
        return listings.findByAnnouncementId(command.tenantId(), command.announcementId())
                .flatMap(this::unlessOwnerHeld)
                .flatMap(listing -> {
                    listing.assertTakableBy(bidder, Instant.now());
                    return announcements.respondToAnnouncement(command)
                            .flatMap(announcement -> listing.getAllocation() == BoardAllocation.FIRST_COME
                                    ? takeFirstCome(listing, announcement, bidder)
                                    : Mono.just(announcement));
                })
                // An announcement that was not published through the board keeps working as before.
                .switchIfEmpty(Mono.defer(() -> announcements.respondToAnnouncement(command)));
    }

    private Mono<DeliveryAnnouncement> takeFirstCome(BoardListing listing, DeliveryAnnouncement announcement, UUID bidder) {
        UUID responseId = announcement.getResponses().stream()
                .filter(r -> bidder.equals(r.getDeliveryPersonId()))
                .max(Comparator.comparing(AnnouncementResponse::getCreatedAt))
                .map(AnnouncementResponse::getId).orElse(null);
        if (responseId == null) {
            return Mono.just(announcement);
        }
        return listings.claim(listing.getTenantId(), listing.getId(), bidder, Instant.now()).flatMap(won -> {
            if (!won) {
                // Somebody was faster: this bid stays a plain bid.
                return Mono.just(announcement);
            }
            return announcements.selectResponse(new SelectAnnouncementResponseCommand(
                            listing.getTenantId(), announcement.getId(), listing.getOwnerId(), responseId))
                    .onErrorResume(ex -> listings.save(listing.toBuilder().status(BoardListingStatus.OPEN).takerId(null).build())
                            .then(Mono.error(ex)));
        });
    }

    @Override
    public Mono<DeliveryAnnouncement> electTransport(SelectAnnouncementResponseCommand command) {
        return announcements.selectResponse(command).flatMap(announcement ->
                listings.findByAnnouncementId(command.tenantId(), command.announcementId())
                        .filter(l -> l.getStatus() == BoardListingStatus.OPEN)
                        .flatMap(l -> {
                            UUID taker = announcement.getResponses().stream()
                                    .filter(r -> r.getId().equals(announcement.getSelectedResponseId()))
                                    .map(AnnouncementResponse::getDeliveryPersonId).findFirst().orElse(null);
                            return taker == null ? Mono.empty()
                                    : listings.claim(l.getTenantId(), l.getId(), taker, Instant.now());
                        })
                        .then(Mono.just(announcement)));
    }

    @Override
    public Mono<Void> cancelTransport(UUID tenantId, UUID announcementId, UUID clientId) {
        return announcements.cancelAnnouncement(tenantId, announcementId, clientId)
                .then(listings.findByAnnouncementId(tenantId, announcementId)
                        .filter(l -> l.getStatus() == BoardListingStatus.OPEN)
                        .flatMap(l -> {
                            l.cancelBy(clientId, Instant.now());
                            return listings.save(l);
                        }).then());
    }

    // ── Storage ─────────────────────────────────────────────────────────

    @Override
    public Mono<BoardListing> claimStorage(UUID tenantId, UUID listingId, UUID takerId) {
        return storage(tenantId, listingId).flatMap(l -> {
            l.assertTakableBy(takerId, Instant.now());
            if (l.getAllocation() != BoardAllocation.FIRST_COME) {
                return Mono.error(new BoardListingException("This entry is by offers: make an offer"));
            }
            return listings.claim(tenantId, listingId, takerId, Instant.now()).flatMap(won -> won
                    ? listings.findById(tenantId, listingId)
                    : Mono.error(new BoardListingException("This entry is already taken")));
        });
    }

    @Override
    public Mono<BoardOffer> offerOnStorage(UUID tenantId, UUID listingId, UUID offererId, BigDecimal amount, String note) {
        if (amount == null || amount.signum() <= 0) {
            return Mono.error(new BoardListingException("An offer needs an amount above 0"));
        }
        return storage(tenantId, listingId).flatMap(this::unlessOwnerHeld).flatMap(l -> {
            l.assertTakableBy(offererId, Instant.now());
            if (l.getAllocation() != BoardAllocation.AUCTION) {
                return Mono.error(new BoardListingException("This entry is first come, first served: claim it"));
            }
            return listings.saveOffer(new BoardOffer(UUID.randomUUID(), listingId, tenantId, offererId, amount, note, Instant.now()));
        });
    }

    @Override
    public Mono<BoardListing> acceptStorageOffer(UUID tenantId, UUID listingId, UUID ownerId, UUID offerId) {
        return storage(tenantId, listingId).flatMap(l -> {
            if (!l.isOwnedBy(ownerId)) {
                return Mono.error(new LinkAccessDeniedException("Only the owner can accept an offer"));
            }
            l.assertOpen(Instant.now());
            return listings.findOffers(tenantId, listingId).filter(o -> o.id().equals(offerId)).next()
                    .switchIfEmpty(Mono.error(new BoardListingException("No such offer on this entry")))
                    .flatMap(offer -> listings.claim(tenantId, listingId, offer.offererId(), Instant.now())
                            .flatMap(won -> won ? listings.findById(tenantId, listingId)
                                    : Mono.error(new BoardListingException("This entry is no longer open"))));
        });
    }

    @Override
    public Mono<BoardListing> cancelStorage(UUID tenantId, UUID listingId, UUID ownerId) {
        return storage(tenantId, listingId).flatMap(l -> {
            l.cancelBy(ownerId, Instant.now());
            return listings.save(l);
        });
    }

    /** The entry of a person held out by a sanction cannot be answered: it reads as missing (D-320). */
    private Mono<BoardListing> unlessOwnerHeld(BoardListing listing) {
        return holds.isHeld(listing.getOwnerId()).flatMap(held -> held
                ? Mono.<BoardListing>error(new BoardListingException("Board entry not found: " + listing.getId()))
                : Mono.just(listing));
    }

    private Mono<BoardListing> storage(UUID tenantId, UUID listingId) {
        return listings.findById(tenantId, listingId)
                .switchIfEmpty(Mono.error(new BoardListingException("Board entry not found: " + listingId)))
                .flatMap(l -> l.getKind() == BoardListingKind.STORAGE ? Mono.just(l)
                        : Mono.error(new BoardListingException("A transport entry is answered through its announcement")));
    }

    // ── Expiry ──────────────────────────────────────────────────────────

    @Override
    public Mono<Long> expireDue(Instant now) {
        return listings.findDueForExpiry(now).concatMap(l -> {
            l.expire(now);
            Mono<Void> withdraw = l.getKind() == BoardListingKind.TRANSPORT && l.getAnnouncementId() != null
                    ? announcements.cancelAnnouncement(l.getTenantId(), l.getAnnouncementId(), l.getOwnerId())
                            .onErrorResume(ex -> {
                                log.debug("Announcement {} not withdrawn at expiry: {}", l.getAnnouncementId(), ex.getMessage());
                                return Mono.empty();
                            })
                    : Mono.empty();
            return listings.save(l).then(withdraw).thenReturn(1);
        }).count();
    }

    // ── Queries ─────────────────────────────────────────────────────────

    @Override
    public Flux<BoardListing> nearby(UUID tenantId, UUID viewerId, GeoPoint point, Set<BoardListingKind> kinds, int limit) {
        Set<BoardListingKind> wanted = kinds == null || kinds.isEmpty() ? Set.of(BoardListingKind.values()) : kinds;
        // A person held out by a sanction is offered nothing; the entries of such a person are skipped by the query (D-320).
        return holds.isHeld(viewerId).flatMapMany(held -> held ? Flux.<BoardListing>empty()
                : listings.findNearby(tenantId, point.latitude(), point.longitude(), wanted, Instant.now(),
                        Math.min(Math.max(limit, 1), MAX_LIST)));
    }

    @Override
    public Flux<BoardListing> mine(UUID tenantId, UUID ownerId, int limit) {
        return listings.findMine(tenantId, ownerId, Math.min(Math.max(limit, 1), MAX_LIST));
    }

    @Override
    public Mono<BoardListing> get(UUID tenantId, UUID viewerId, UUID listingId) {
        return listings.findById(tenantId, listingId)
                .flatMap(l -> l.isOwnedBy(viewerId) ? Mono.just(l)
                        : holds.isHeld(l.getOwnerId()).flatMap(held -> held ? Mono.<BoardListing>empty() : Mono.just(l)))
                .switchIfEmpty(Mono.error(new BoardListingException("Board entry not found: " + listingId)));
    }

    @Override
    public Flux<BoardOffer> offersOf(UUID tenantId, UUID listingId, UUID ownerId) {
        return get(tenantId, ownerId, listingId).flatMapMany(l -> l.isOwnedBy(ownerId)
                ? listings.findOffers(tenantId, listingId)
                : Flux.error(new LinkAccessDeniedException("Only the owner can read the offers")));
    }

    @Override
    public Mono<Long> offerCount(UUID listingId) {
        return listings.countOffers(listingId);
    }
}
