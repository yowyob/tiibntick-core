package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.DaoProposal;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface CloseDaoProposalUseCase {
    /** Closes the vote by the tally; before its deadline only an administrator may ({@code administrator} true). */
    Mono<DaoProposal> close(UUID tenantId, UUID proposalId, boolean administrator);

    /** Closes every vote whose deadline has passed; returns how many. */
    Mono<Long> closeDueProposals(java.time.Instant now);
}
