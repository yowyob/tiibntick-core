package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.KernelScope;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Views by Kernel organization and by Kernel agency (D-255): everybody working under the same organization (or
 * agency) sees all the others on the map, at their exact position. The context always comes from the caller's own
 * token, never from a request: nobody can look into an organization they do not belong to.
 */
public interface KernelContextMapUseCase {

    /** Remembers under which organization and agency this person is working (only non-null ids are kept). */
    Mono<Void> claimKernelContext(UUID tenantId, UUID actorId, UUID organizationId, UUID agencyId);

    /** The located members of the caller's own organization or agency inside the box; empty when they have none. */
    Flux<NetworkNode> membersWithinBoundingBox(UUID tenantId, KernelScope scope, UUID contextId, double minLat,
                                               double minLng, double maxLat, double maxLng);
}
