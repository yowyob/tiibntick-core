package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.linkback.domain.model.DaoProposal;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface DaoProposalRepository {

    Mono<DaoProposal> save(DaoProposal proposal);

    Mono<DaoProposal> findById(UUID tenantId, UUID proposalId);

    Flux<DaoProposal> findByZone(UUID tenantId, UUID zoneId);

    Flux<DaoProposal> findOpenByZone(UUID tenantId, UUID zoneId);

    /**
     * Sets the counters of an open proposal from its recorded votes, in one statement (audit 2026-12-25, LMA-018): two
     * concurrent votes both count, and the counters cannot drift away from the vote register.
     */
    Mono<Void> refreshTally(UUID proposalId);

    /** Open proposals whose voting period is over, oldest first. */
    Flux<DaoProposal> findDueForClosing(java.time.Instant now);
}
