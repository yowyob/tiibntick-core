package com.yowyob.tiibntick.core.auth.application.port.in;

import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * The identity verification of the PERSON ({@code tnt_user}), as profile modules see it (decision D-364, audit
 * IDF-M-004, IDF-001, SEC-009). A profile file (actor, third party) feeds this one value instead of keeping a state of
 * its own, and reads it to know whether the person has to be asked at all. Declared here so that a profile module can use
 * it without depending on {@code tnt-actor-core}, which implements it.
 */
public interface IPersonIdentity {

    /** A profile of the person submitted a file: the person goes under review unless already verified. Never fails the caller. */
    Mono<Void> onSubmitted(UUID userId);

    /**
     * A reviewer decided the profile file ({@code VERIFIED} or {@code REJECTED}). The reviewer must differ from the
     * person; a verified person is never un-verified by the rejection of a profile file.
     */
    Mono<Void> onProfileDecided(UUID userId, String status, UUID reviewer, String rejection);

    /** Whether the person's identity is already verified: a profile then needs no second proof of who the person is. */
    Mono<Boolean> isVerified(UUID userId);
}
