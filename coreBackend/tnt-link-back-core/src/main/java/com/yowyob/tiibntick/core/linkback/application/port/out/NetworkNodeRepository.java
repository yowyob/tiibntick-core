package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.UUID;

public interface NetworkNodeRepository {

    Mono<NetworkNode> save(NetworkNode node);

    Mono<NetworkNode> findById(UUID tenantId, UUID nodeId);

    Mono<NetworkNode> findByRefId(UUID tenantId, UUID refId);

    /** Batch lookup — single query for {@code /by-ref/batch} (Audit n6 S27). */
    Flux<NetworkNode> findByRefIds(UUID tenantId, Collection<UUID> refIds);

    Flux<NetworkNode> findWithinBoundingBox(UUID tenantId, double minLat, double minLng, double maxLat, double maxLng);

    /** Ranked by trust score then gamification points, descending. */
    /** Located nodes whose owner works under this Kernel organization or agency (D-255). */
    Flux<NetworkNode> findMembersWithinBoundingBox(UUID tenantId, com.yowyob.tiibntick.core.linkback.domain.model.KernelScope scope,
                                                   UUID contextId, double minLat, double minLng, double maxLat, double maxLng);

    /** Ranked by trust score then gamification points; a person held out by a sanction is not ranked (D-320). */
    Flux<NetworkNode> findTopRanked(UUID tenantId, int limit);

    /** Every node of one person, in every tenant (a sanction follows the person everywhere). */
    Flux<NetworkNode> findAllByRefId(UUID refId);

    /**
     * Sets the "owner suspended or banned" flag on every node of one person, in every tenant; returns how many nodes
     * changed (0 when the flag already had that value, or the person has no node).
     */
    Mono<Long> setHiddenByStanding(UUID refId, boolean hidden);

    /** Switches off every beacon whose time is over; returns how many were switched off. */
    Mono<Integer> deactivateExpiredBeacons(java.time.Instant now);

    /** Nodes of the given kinds whose name, city, zone or description contains the text (already escaped for LIKE). */
    Flux<NetworkNode> searchByText(UUID tenantId, String likePattern, Collection<String> refTypes, int limit);
}
