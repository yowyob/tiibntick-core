package com.yowyob.tiibntick.core.actor.application.port.out;

import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import java.util.UUID;
import com.yowyob.tiibntick.core.actor.domain.model.SupportMessage;
import com.yowyob.tiibntick.core.actor.domain.model.TntUserHistoryEntry;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Instant;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Storage of the person registry ({@code tnt_actor.tnt_user}). */
public interface ITntUserRepository {

    /**
     * Records the person's presence and returns their row: creates it at the first request (concurrent creations are a
     * no-op), fills the Kernel actor id only while it is unknown, and refreshes the last-seen date at most once an hour.
     */
    Mono<TntUser> touch(UUID userId, UUID tenantId, UUID kernelActorId, String platform);

    /** The person's row and whether this very call created it (the first time the platform sees them). */
    record Touched(TntUser user, boolean created) { }

    /**
     * Same as {@link #touch} but tells whether the row was created by this call, so that the one request that
     * registers a person can welcome them. The default knows nothing about creation.
     */
    default Mono<Touched> touchReporting(UUID userId, UUID tenantId, UUID kernelActorId, String platform) {
        return touch(userId, tenantId, kernelActorId, platform).map(u -> new Touched(u, false));
    }

    Mono<TntUser> findById(UUID userId);

    /** The person whose Kernel actor id is {@code kernelActorId} (the {@code actor} claim of their token); empty when none connected yet. */
    Mono<TntUser> findByKernelActorId(UUID kernelActorId);

    /** What the administration lists: every filter is optional. */
    record Search(AccountStatus status, String identityKycStatus, UUID userId, int limit, int offset) { }

    /**
     * Changes the standing of the person and writes the history line in one statement. Empty when the person does not
     * exist or when {@code expectedVersion} is no longer the current one (another administrator acted first).
     */
    Mono<TntUser> changeStatus(UUID userId, AccountStatus to, String reason, Instant until, UUID decidedBy,
                               long expectedVersion);

    /** Suspensions whose end date has passed and that are not yet recorded as lifted. */
    Flux<TntUser> findElapsedSuspensions(Instant now, int limit);

    Flux<TntUser> search(Search search);

    Flux<TntUserHistoryEntry> history(UUID userId, int limit);

    Mono<SupportMessage> addSupportMessage(UUID userId, String body);

    /** Messages written by the person in the last {@code window}, to refuse flooding. */
    Mono<Long> countRecentSupportMessages(UUID userId, java.time.Duration window);

    Flux<SupportMessage> supportMessages(boolean onlyOpen, int limit, int offset);

    /** Marks a message handled; empty when unknown or already handled. */
    Mono<SupportMessage> markSupportMessageHandled(UUID messageId, UUID handledBy);

    /**
     * Moves the person's identity verification to {@code to} and writes the history line in one statement. Only rows
     * whose current value is one of {@code allowedFrom} change; empty when the person is unknown or the move does not
     * apply (e.g. approving someone already verified).
     */
    Mono<TntUser> changeIdentity(UUID userId, String to, java.util.Set<String> allowedFrom, UUID reviewer, String rejection);

    /**
     * The person accepts the terms of {@code version}: the row carries the version and the date, and a TERMS history
     * line is appended in the same statement (what was accepted, when, from which previous version). Accepting the
     * version already accepted changes nothing. Empty when the person is unknown (audit 2026-12-25, MET-011).
     */
    Mono<TntUser> acceptTerms(UUID userId, String version);

    /** Persons with a deliverer or freelancer profile in the tenant whose identity is not VERIFIED. */
    Mono<Long> countDeliverersWithoutVerifiedIdentity(UUID tenantId);

    /** Persons with a relay operator profile in the tenant whose identity is not VERIFIED. */
    Mono<Long> countRelayOperatorsWithoutVerifiedIdentity(UUID tenantId);
}
