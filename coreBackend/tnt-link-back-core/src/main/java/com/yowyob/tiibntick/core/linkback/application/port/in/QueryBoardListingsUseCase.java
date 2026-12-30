package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListing;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingKind;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardOffer;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.UUID;

public interface QueryBoardListingsUseCase {

    /**
     * Open entries whose visibility radius covers the point, nearest first; none kinds given means every kind. The entries
     * of a person held out by a sanction are left out, and a held viewer is offered none (D-320).
     */
    Flux<BoardListing> nearby(UUID tenantId, UUID viewerId, GeoPoint point, Set<BoardListingKind> kinds, int limit);

    Flux<BoardListing> mine(UUID tenantId, UUID ownerId, int limit);

    /** One entry; the entry of a held person is "not found" for everybody else (D-320). */
    Mono<BoardListing> get(UUID tenantId, UUID viewerId, UUID listingId);

    /** The offers on a storage entry, cheapest first; only its owner may read them. */
    Flux<BoardOffer> offersOf(UUID tenantId, UUID listingId, UUID ownerId);

    Mono<Long> offerCount(UUID listingId);
}
