package com.yowyob.tiibntick.core.actor.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * First of the two welcome messages (D-262 Q6): a short, generic one, sent once to a person the very first time the
 * platform sees them (their {@code tnt_user} row is created). The second one, specific to each profile, is
 * {@link IProfileWelcomePort}. Owned by tnt-actor-core (L2); the notification module (L3) provides the implementation.
 */
public interface IAccountWelcomePort {

    /**
     * @param tenantId tenant of the token that registered the person
     * @param userId   the person (the JWT {@code sub})
     * @param platform the {@code X-Platform} header of the first request, may be {@code null}
     */
    record Registered(UUID tenantId, UUID userId, String platform) {
    }

    /** Never fails the caller. */
    Mono<Void> welcome(Registered registered);
}
