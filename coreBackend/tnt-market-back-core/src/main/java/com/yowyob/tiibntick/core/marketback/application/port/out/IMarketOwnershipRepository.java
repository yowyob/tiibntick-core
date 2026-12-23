package com.yowyob.tiibntick.core.marketback.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/** Who created each Market resource (D-233). */
public interface IMarketOwnershipRepository {

    /** The account (and organization) that created a resource. */
    record Owner(UUID userId, UUID organizationId) { }

    /** Records the creator; the first record wins, a second one is ignored. */
    Mono<Void> record(String resourceType, UUID resourceId, String tenantId, UUID userId, UUID organizationId);

    Mono<Owner> find(String resourceType, UUID resourceId);

    /** Whether this account created at least one resource of the type. */
    Mono<Boolean> ownsAny(String resourceType, UUID userId);
}
