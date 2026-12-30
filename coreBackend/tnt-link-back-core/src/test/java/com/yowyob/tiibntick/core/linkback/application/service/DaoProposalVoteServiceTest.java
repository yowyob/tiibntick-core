package com.yowyob.tiibntick.core.linkback.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.command.ProposeDaoProposalCommand;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoProposalRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoRuleRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoVoteRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoZoneRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.DaoZoneDomainException;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoProposal;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZone;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** LMA-018 (votes counted from the register) and LMA-019 (the zone of a proposal must exist and be active). */
@DisplayName("DAO votes and proposals")
class DaoProposalVoteServiceTest {

    private static final UUID TENANT = UUID.randomUUID();

    private final DaoProposalRepository proposals = mock(DaoProposalRepository.class);
    private final DaoVoteRepository votes = mock(DaoVoteRepository.class);
    private final DaoZoneRepository zones = mock(DaoZoneRepository.class);
    private DaoProposalApplicationService service;
    private DaoZone zone;
    private DaoProposal open;

    @BeforeEach
    void setUp() {
        service = new DaoProposalApplicationService(proposals, votes, mock(DaoRuleRepository.class), zones);
        zone = DaoZone.create(TENANT, "Bastos", "d", GeoPoint.of(3.85, 11.5), 3, UUID.randomUUID());
        open = DaoProposal.propose(zone.getId(), TENANT, "t", "d", UUID.randomUUID(), Instant.now().plus(Duration.ofDays(1)));
        when(proposals.findById(TENANT, open.getId())).thenReturn(Mono.just(open));
        when(proposals.refreshTally(open.getId())).thenReturn(Mono.empty());
        when(proposals.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
    }

    @Test
    @DisplayName("a vote is recorded, then the counters are recomputed from the register (the proposal copy is not written back)")
    void voteRecomputesTheTally() {
        UUID voter = UUID.randomUUID();
        when(votes.hasVoted(open.getId(), voter)).thenReturn(Mono.just(false));
        when(votes.recordVote(open.getId(), voter, true)).thenReturn(Mono.empty());

        StepVerifier.create(service.vote(TENANT, open.getId(), voter, true)).expectNextCount(1).verifyComplete();
        verify(votes).recordVote(open.getId(), voter, true);
        verify(proposals).refreshTally(open.getId());
        verify(proposals, never()).save(any());
    }

    @Test
    @DisplayName("a second vote of the same member is refused, also when the unique key catches it at the same time as another request")
    void doubleVoteIsRefused() {
        UUID voter = UUID.randomUUID();
        when(votes.hasVoted(open.getId(), voter)).thenReturn(Mono.just(true));
        StepVerifier.create(service.vote(TENANT, open.getId(), voter, true)).expectError(DaoZoneDomainException.class).verify();

        UUID racer = UUID.randomUUID();
        when(votes.hasVoted(open.getId(), racer)).thenReturn(Mono.just(false));
        when(votes.recordVote(open.getId(), racer, false)).thenReturn(Mono.error(new DataIntegrityViolationException("uq_dao_proposal_votes_member")));
        StepVerifier.create(service.vote(TENANT, open.getId(), racer, false)).expectError(DaoZoneDomainException.class).verify();
        verify(proposals, never()).refreshTally(any());
    }

    @Test
    @DisplayName("a closed proposal takes no vote")
    void closedProposalTakesNoVote() {
        open.close();
        UUID voter = UUID.randomUUID();
        StepVerifier.create(service.vote(TENANT, open.getId(), voter, true)).expectError(DaoZoneDomainException.class).verify();
        verify(votes, never()).recordVote(any(), any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    private ProposeDaoProposalCommand command(UUID zoneId) {
        return new ProposeDaoProposalCommand(zoneId, TENANT, "Titre", "d", UUID.randomUUID(), Instant.now().plus(Duration.ofDays(1)), null, null);
    }

    @Test
    @DisplayName("a proposal needs a zone of the tenant that is still active")
    void proposalNeedsAnActiveZone() {
        when(zones.findById(TENANT, zone.getId())).thenReturn(Mono.just(zone));
        StepVerifier.create(service.propose(command(zone.getId()))).expectNextCount(1).verifyComplete();

        UUID unknown = UUID.randomUUID();
        when(zones.findById(TENANT, unknown)).thenReturn(Mono.empty());
        StepVerifier.create(service.propose(command(unknown))).expectError(DaoZoneDomainException.class).verify();

        zone.archive();
        StepVerifier.create(service.propose(command(zone.getId()))).expectError(DaoZoneDomainException.class).verify();
    }
}
