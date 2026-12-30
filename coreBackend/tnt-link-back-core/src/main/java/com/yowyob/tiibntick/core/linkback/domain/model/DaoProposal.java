package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.linkback.domain.exception.DaoZoneDomainException;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * A governance proposal submitted to a {@link DaoZone} — members vote for or
 * against until the voting deadline, then the proposal is closed.
 *
 * @author Dilane PAFE
 */
@Getter
@Builder
public class DaoProposal {

    private final UUID id;
    private final UUID zoneId;
    private final UUID tenantId;
    private final String title;
    private final String description;
    private final UUID proposerId;
    /** The rule put to the vote, or null for a proposal that is only a discussion. */
    private final DaoRuleType ruleType;
    private final String ruleValue;
    private DaoProposalStatus status;
    private int votesFor;
    private int votesAgainst;
    private final Instant votingDeadline;
    private final Instant createdAt;
    private Instant updatedAt;

    public static DaoProposal propose(UUID zoneId, UUID tenantId, String title, String description,
                                       UUID proposerId, Instant votingDeadline) {
        return propose(zoneId, tenantId, title, description, proposerId, votingDeadline, null, null);
    }

    public static DaoProposal propose(UUID zoneId, UUID tenantId, String title, String description,
                                       UUID proposerId, Instant votingDeadline, DaoRuleType ruleType, String ruleValue) {
        if ((ruleType == null) != (ruleValue == null || ruleValue.isBlank())) {
            throw new DaoZoneDomainException("A rule needs both its type and its value");
        }
        String value = ruleType == null ? null : ruleType.normalise(ruleValue);
        if (title == null || title.isBlank()) {
            throw new DaoZoneDomainException("A proposal requires a title");
        }
        if (votingDeadline == null || !votingDeadline.isAfter(Instant.now())) {
            throw new DaoZoneDomainException("Voting deadline must be in the future");
        }
        Instant now = Instant.now();
        return DaoProposal.builder()
                .id(UUID.randomUUID())
                .zoneId(zoneId)
                .tenantId(tenantId)
                .title(title)
                .description(description)
                .proposerId(proposerId)
                .ruleType(ruleType)
                .ruleValue(value)
                .status(DaoProposalStatus.OPEN)
                .votesFor(0)
                .votesAgainst(0)
                .votingDeadline(votingDeadline)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    /** Records a vote. Caller must have already enforced one-vote-per-member. */
    public void vote(boolean inFavor) {
        if (status != DaoProposalStatus.OPEN) {
            throw new DaoZoneDomainException("Cannot vote on a closed proposal: " + id);
        }
        if (Instant.now().isAfter(votingDeadline)) {
            throw new DaoZoneDomainException("Voting period has ended for proposal: " + id);
        }
        if (inFavor) {
            this.votesFor++;
        } else {
            this.votesAgainst++;
        }
        this.updatedAt = Instant.now();
    }

    public void close() {
        if (status != DaoProposalStatus.OPEN) {
            throw new DaoZoneDomainException("Proposal already closed: " + id);
        }
        this.status = votesFor > votesAgainst ? DaoProposalStatus.APPROVED : DaoProposalStatus.REJECTED;
        this.updatedAt = Instant.now();
    }

    public boolean hasRule() {
        return ruleType != null;
    }

    /** True once the voting period is over: from then on anybody may close the vote. */
    public boolean isDue(Instant now) {
        return status == DaoProposalStatus.OPEN && !now.isBefore(votingDeadline);
    }

    /**
     * Closes the vote by the tally. Only an administrator may close it before its deadline: anybody else would be
     * able to cut the vote short when it suits them.
     */
    public void closeBy(boolean administrator, Instant now) {
        if (!administrator && !isDue(now)) {
            if (status != DaoProposalStatus.OPEN) {
                throw new DaoZoneDomainException("Proposal already closed: " + id);
            }
            throw new com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException(
                    "The vote is still open until " + votingDeadline);
        }
        close();
    }
}
