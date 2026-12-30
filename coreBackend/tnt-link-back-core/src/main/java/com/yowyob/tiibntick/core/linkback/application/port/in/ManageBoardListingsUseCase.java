package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.delivery.application.port.in.command.CreateDeliveryAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.RespondToAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.SelectAnnouncementResponseCommand;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.DeliveryAnnouncement;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardAllocation;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListing;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardOffer;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleViolation;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * The Link board: transport entries (a delivery announcement of the delivery module, plus what Link adds: allocation,
 * lifetime, radius) and storage entries (kept by Link). Zone rules are checked at publication, warning first.
 */
public interface ManageBoardListingsUseCase {

    /** What a publication gives back: the entry, its announcement (transport only) and the rules it breaks (warnings). */
    record Publication(BoardListing listing, DeliveryAnnouncement announcement, List<DaoRuleViolation> warnings) {
    }

    Mono<Publication> publishTransport(CreateDeliveryAnnouncementCommand command, BoardAllocation allocation,
                                       Double radiusKm, Duration lifetime, String requiredVehicleType);

    Mono<Publication> publishStorage(UUID tenantId, UUID ownerId, String title, String description, BigDecimal price,
                                     String currency, BoardAllocation allocation, GeoPoint place, Double radiusKm,
                                     Duration lifetime, int storageDays);

    /** A bid on a transport entry. On a first-come entry the first bidder is chosen at once. */
    Mono<DeliveryAnnouncement> bidTransport(RespondToAnnouncementCommand command);

    Mono<DeliveryAnnouncement> electTransport(SelectAnnouncementResponseCommand command);

    Mono<Void> cancelTransport(UUID tenantId, UUID announcementId, UUID clientId);

    /** First come, first served storage: exactly one of several simultaneous takers gets it. */
    Mono<BoardListing> claimStorage(UUID tenantId, UUID listingId, UUID takerId);

    Mono<BoardOffer> offerOnStorage(UUID tenantId, UUID listingId, UUID offererId, BigDecimal amount, String note);

    Mono<BoardListing> acceptStorageOffer(UUID tenantId, UUID listingId, UUID ownerId, UUID offerId);

    Mono<BoardListing> cancelStorage(UUID tenantId, UUID listingId, UUID ownerId);

    /** Switches off every open entry whose lifetime is over (and withdraws its announcement); returns how many. */
    Mono<Long> expireDue(Instant now);
}
