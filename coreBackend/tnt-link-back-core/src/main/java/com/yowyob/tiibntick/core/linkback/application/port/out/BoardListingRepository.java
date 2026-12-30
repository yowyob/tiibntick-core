package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.linkback.domain.model.BoardListing;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingKind;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardOffer;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;

public interface BoardListingRepository {

    /** Inserts or updates by id. */
    Mono<BoardListing> save(BoardListing listing);

    Mono<BoardListing> findById(UUID tenantId, UUID listingId);

    Mono<BoardListing> findByAnnouncementId(UUID tenantId, UUID announcementId);

    /** Open, unexpired entries whose visibility radius covers the point, nearest centre first. */
    Flux<BoardListing> findNearby(UUID tenantId, double latitude, double longitude, Collection<BoardListingKind> kinds,
                                  Instant now, int limit);

    Flux<BoardListing> findMine(UUID tenantId, UUID ownerId, int limit);

    /** Open entries whose lifetime is over, oldest first. */
    Flux<BoardListing> findDueForExpiry(Instant now);

    /**
     * Atomic: the entry goes to the taker only if it is still open and unexpired. True for exactly one of several
     * simultaneous takers.
     */
    Mono<Boolean> claim(UUID tenantId, UUID listingId, UUID takerId, Instant now);

    /** One offer per person and entry: a new one replaces the previous. */
    Mono<BoardOffer> saveOffer(BoardOffer offer);

    Flux<BoardOffer> findOffers(UUID tenantId, UUID listingId);

    Mono<Long> countOffers(UUID listingId);
}
