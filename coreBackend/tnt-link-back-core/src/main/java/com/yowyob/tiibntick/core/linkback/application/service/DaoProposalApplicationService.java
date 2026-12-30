package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.linkback.application.port.in.CloseDaoProposalUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ProposeDaoProposalUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryDaoProposalsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.VoteOnDaoProposalUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.command.ProposeDaoProposalCommand;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoProposalRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoVoteRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.DaoZoneDomainException;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoProposal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * @author Dilane PAFE
 */
@Service
@RequiredArgsConstructor
public class DaoProposalApplicationService implements
        ProposeDaoProposalUseCase, VoteOnDaoProposalUseCase, CloseDaoProposalUseCase, QueryDaoProposalsUseCase {

    private final DaoProposalRepository proposalRepository;
    private final DaoVoteRepository voteRepository;
    private final com.yowyob.tiibntick.core.linkback.application.port.out.DaoRuleRepository ruleRepository;
    private final com.yowyob.tiibntick.core.linkback.application.port.out.DaoZoneRepository zoneRepository;

    @Override
    public Mono<DaoProposal> propose(ProposeDaoProposalCommand command) {
        // audit 2026-12-25 (LMA-019): a proposal is made in a zone that exists, is active and belongs to the tenant; before,
        // only the foreign key of the table stood between a proposal and a zone of someone else
        return zoneRepository.findById(command.tenantId(), command.zoneId())
                .switchIfEmpty(Mono.error(new DaoZoneDomainException("DAO zone not found: " + command.zoneId())))
                .flatMap(zone -> {
                    if (zone.getStatus() != com.yowyob.tiibntick.core.linkback.domain.model.DaoZoneStatus.ACTIVE) {
                        return Mono.<DaoProposal>error(new DaoZoneDomainException("The zone " + command.zoneId() + " is archived"));
                    }
                    DaoProposal proposal = DaoProposal.propose(command.zoneId(), command.tenantId(), command.title(),
                            command.description(), command.proposerId(), command.votingDeadline(), command.ruleType(), command.ruleValue());
                    return proposalRepository.save(proposal);
                });
    }

    @Override
    public Mono<DaoProposal> vote(UUID tenantId, UUID proposalId, UUID voterId, boolean inFavor) {
        // audit 2026-12-25 (LMA-018): the vote register is the truth. The vote is recorded first (the unique key of the
        // table refuses a second vote of the same member, even concurrent) and the counters are then recomputed from the
        // register in one statement, instead of incrementing a copy read earlier and writing it back.
        return findOrError(tenantId, proposalId)
                .flatMap(proposal -> {
                    proposal.vote(inFavor); // checks the proposal is open and its deadline not passed; the copy is not saved
                    return voteRepository.hasVoted(proposalId, voterId);
                })
                .flatMap(voted -> voted
                        ? Mono.<Void>error(alreadyVoted(voterId, proposalId))
                        : voteRepository.recordVote(proposalId, voterId, inFavor)
                                .onErrorMap(org.springframework.dao.DataIntegrityViolationException.class,
                                        e -> alreadyVoted(voterId, proposalId)))
                .then(Mono.defer(() -> proposalRepository.refreshTally(proposalId)))
                .then(Mono.defer(() -> findOrError(tenantId, proposalId)));
    }

    private static DaoZoneDomainException alreadyVoted(UUID voterId, UUID proposalId) {
        return new DaoZoneDomainException("Actor " + voterId + " has already voted on proposal " + proposalId);
    }

    @Override
    public Mono<DaoProposal> close(UUID tenantId, UUID proposalId, boolean administrator) {
        return proposalRepository.refreshTally(proposalId)
                .then(Mono.defer(() -> findOrError(tenantId, proposalId)))
                .flatMap(proposal -> {
                    proposal.closeBy(administrator, java.time.Instant.now());
                    return settle(proposal);
                });
    }

    @Override
    public Mono<Long> closeDueProposals(java.time.Instant now) {
        return proposalRepository.findDueForClosing(now)
                .concatMap(due -> proposalRepository.refreshTally(due.getId())
                        .then(Mono.defer(() -> proposalRepository.findById(due.getTenantId(), due.getId())))
                        .flatMap(proposal -> {
                            proposal.closeBy(false, now);
                            return settle(proposal);
                        })
                        .onErrorResume(ex -> Mono.empty()))
                .count();
    }

    /** Saves the closed vote; an approved rule starts to govern the zone (in warning mode until an administrator enforces). */
    private Mono<DaoProposal> settle(DaoProposal proposal) {
        Mono<DaoProposal> saved = proposalRepository.save(proposal);
        if (proposal.getStatus() == com.yowyob.tiibntick.core.linkback.domain.model.DaoProposalStatus.APPROVED && proposal.hasRule()) {
            return saved.flatMap(p -> ruleRepository.save(
                    com.yowyob.tiibntick.core.linkback.domain.model.DaoZoneRule.fromApproved(p)).thenReturn(p));
        }
        return saved;
    }

    @Override
    public Mono<DaoProposal> findById(UUID tenantId, UUID proposalId) {
        return proposalRepository.findById(tenantId, proposalId);
    }

    @Override
    public Flux<DaoProposal> findByZone(UUID tenantId, UUID zoneId) {
        return proposalRepository.findByZone(tenantId, zoneId);
    }

    @Override
    public Flux<DaoProposal> findOpenByZone(UUID tenantId, UUID zoneId) {
        return proposalRepository.findOpenByZone(tenantId, zoneId);
    }

    private Mono<DaoProposal> findOrError(UUID tenantId, UUID proposalId) {
        return proposalRepository.findById(tenantId, proposalId)
                .switchIfEmpty(Mono.error(new DaoZoneDomainException("DAO proposal not found: " + proposalId)));
    }
}
