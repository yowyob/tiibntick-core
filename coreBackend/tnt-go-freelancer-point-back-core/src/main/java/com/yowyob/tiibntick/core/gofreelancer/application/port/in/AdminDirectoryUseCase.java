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

    Mono<List<Map<String, Object>>> freelancers(String status, int page, int size);

    Mono<Map<String, Object>> freelancer(UUID id);

    Mono<List<Map<String, Object>>> clients(String status, int page, int size);

    Mono<Map<String, Object>> client(UUID id);

    Mono<List<Map<String, Object>>> relayPoints(String status, int page, int size);

    Mono<Map<String, Object>> relayPoint(UUID id);
}
