package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a platform administrator (TNT_ADMIN) reads of the Go-Freelancer population: couriers, clients and relay
 * points are people and businesses of the market, not an organisation's data, so the lists are not tenant-scoped.
 * The actions (validate, suspend, revoke) are {@link AdminFreelancerUseCase}, {@link AdminRelayPointUseCase}.
 */
public interface AdminDirectoryUseCase {

    /** Counts by status of couriers, clients and relay points. */
    Mono<Map<String, Object>> stats();

    /** One page of an administrator's list: the rows and the total behind the filters ({@code X-Total-Count}). */
    record Page(List<Map<String, Object>> items, long total) {
    }

    /**
     * @param q free text, case-insensitive: name (commercial or personal), e-mail and phone of the person (the owner
     *          for a relay point); a relay point is also found by its name. The city is not searched here: addresses
     *          are not held by Go-Freelancer.
     */
    Mono<Page> freelancers(String status, String q, int page, int size);

    Mono<Map<String, Object>> freelancer(UUID id);

    Mono<Page> clients(String status, String q, int page, int size);

    Mono<Map<String, Object>> client(UUID id);

    Mono<Page> relayPoints(String status, String q, int page, int size);

    Mono<Map<String, Object>> relayPoint(UUID id);
}
