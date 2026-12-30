package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the administration directory asks of the database, filtered, searched, ordered and cut in SQL (audit
 * 2026-12-25, REA-017): never the whole table. Pages are newest first on {@code created_at}, then on the identifier,
 * so that two pages never overlap.
 */
public interface AdminDirectoryQueryPort {

    /** The identifiers of one page, in order, and the total behind the filters. */
    record IdPage(List<UUID> ids, long total) {
    }

    /**
     * @param status a freelancer's status is the one of its delivery person ({@code PENDING} when it has none)
     * @param q      case-insensitive text found in the commercial name or in the person's name, e-mail or phone
     */
    Mono<IdPage> freelancerIds(String status, String q, int page, int size);

    Mono<IdPage> clientIds(String status, String q, int page, int size);

    Mono<IdPage> relayPointIds(String status, String q, int page, int size);

    /** Number of rows by status, for the dashboard. */
    Mono<Map<String, Long>> freelancerCountsByStatus();

    Mono<Map<String, Long>> clientCountsByStatus();

    Mono<Map<String, Long>> relayPointCountsByStatus();
}
