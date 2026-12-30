package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.DestinationChangeRequest;
import java.time.Instant;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** The requests to change where a parcel goes (D-342). At most one is pending per delivery need. */
public interface DestinationChangeRequestStore {

    /** Fails with a duplicate-key error when the need already has a pending request. */
    Mono<Void> insert(DestinationChangeRequest request);

    Mono<DestinationChangeRequest> findById(UUID id);

    /** Every request of a need, newest first. */
    Flux<DestinationChangeRequest> findByNeed(UUID deliveryNeedId);

    /** The requests waiting for this courier's answer, oldest first. */
    Flux<DestinationChangeRequest> findPendingForCourier(UUID courierUserId);

    /** Pending requests whose time to answer has run out, oldest first, at most {@code limit}. */
    Flux<DestinationChangeRequest> findLapsed(Instant now, int limit);

    /** Every request, newest first, optionally of one status: the administrator's read-only view. */
    Flux<DestinationChangeRequest> findRecent(String status, int limit, long offset);

    /** Moves a request from {@code from} to {@code to} once; {@code false} when it was no longer in {@code from}. */
    Mono<Boolean> move(UUID id, String from, String to, Instant at);
}
