package com.yowyob.tiibntick.core.agency.org.adapter.out.clients;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Output port — the geo-core mirror of an agency relay point (D-224).
 *
 * <p>Agency keeps managing its relay points (stock, occupancy, operator, opening hours); the mirror only exists in
 * {@code tnt-geo-core} so that the point is found by the platform's hub search and by deposits. It is created under
 * the id of the Core {@code tnt_hub_relais} row ({@code coreHubId}), already approved, and owned by the Core branch
 * (or the Core agency when the point has no branch) so that it is never taken for a TiiBnTick POINT relay point.
 * Implemented in-process, like {@link OrganizationCorePort}.
 */
public interface GeoRelayHubPort {

    /** Creates the mirror, or resizes it when it already exists. Idempotent. */
    Mono<Void> registerAgencyHub(RegisterAgencyHubRequest request);

    record RegisterAgencyHubRequest(
            UUID hubId,
            UUID tenantId,
            UUID ownerId,
            double latitude,
            double longitude,
            String name,
            String cityCode,
            int capacitySlots,
            String operatorActorId
    ) {}
}
