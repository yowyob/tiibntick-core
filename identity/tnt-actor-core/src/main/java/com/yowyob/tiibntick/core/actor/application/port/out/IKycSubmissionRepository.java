package com.yowyob.tiibntick.core.actor.application.port.out;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/** Storage of the KYC files actors submit and of the decisions taken on them (audit 2026-12-25, IDF-008). */
public interface IKycSubmissionRepository {

    /** One submitted file; {@code decision} is null while the file is under review. */
    record Submission(UUID id, UUID tenantId, UUID actorId, String actorType, String documentType,
                      String documentRef, Instant submittedAt, String decision, UUID decidedBy, Instant decidedAt,
                      String rejectionReason) {
    }

    Mono<Void> record(UUID tenantId, UUID actorId, String actorType, String documentType, String documentRef);

    /** The submissions of an actor, newest first. */
    Flux<Submission> findByActor(UUID tenantId, UUID actorId);

    /** Closes the open submissions of the actor with the decision (VERIFIED, REJECTED, FLAGGED). */
    Mono<Void> markDecided(UUID tenantId, UUID actorId, String decision, UUID decidedBy, String rejectionReason);
}
