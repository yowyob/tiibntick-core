package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.entity.DaoProposalEntity;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.DaoProposalR2dbcRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoProposalRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoProposal;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoProposalStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DaoProposalPersistenceAdapter implements DaoProposalRepository {

    private final DaoProposalR2dbcRepository r2dbcRepository;

    @Override
    public Mono<DaoProposal> save(DaoProposal proposal) {
        DaoProposalEntity entity = toEntity(proposal);
        // The domain object does not carry the row version: read the stored one back, or every second
        // update of the same row fails with an optimistic-locking error.
        return r2dbcRepository.findById(entity.getId())
                .map(stored -> {
                    entity.setNew(false);
                    entity.setVersion(stored.getVersion());
                    return entity;
                })
                .defaultIfEmpty(entity)
                .flatMap(r2dbcRepository::save)
                .map(this::toDomain);
    }

    @Override
    public Mono<Void> refreshTally(UUID proposalId) {
        return r2dbcRepository.refreshTally(proposalId).then();
    }

    @Override
    public Mono<DaoProposal> findById(UUID tenantId, UUID proposalId) {
        return r2dbcRepository.findByIdAndTenantId(proposalId, tenantId).map(this::toDomain);
    }

    @Override
    public Flux<DaoProposal> findByZone(UUID tenantId, UUID zoneId) {
        return r2dbcRepository.findByTenantIdAndZoneId(tenantId, zoneId).map(this::toDomain);
    }

    @Override
    public Flux<DaoProposal> findOpenByZone(UUID tenantId, UUID zoneId) {
        return r2dbcRepository.findByTenantIdAndZoneIdAndStatus(tenantId, zoneId, DaoProposalStatus.OPEN.name())
                .map(this::toDomain);
    }

    @Override
    public Flux<DaoProposal> findDueForClosing(Instant now) {
        return r2dbcRepository.findDueForClosing(now).map(this::toDomain);
    }

    private DaoProposalEntity toEntity(DaoProposal proposal) {
        return DaoProposalEntity.builder()
                .id(proposal.getId())
                .zoneId(proposal.getZoneId())
                .tenantId(proposal.getTenantId())
                .title(proposal.getTitle())
                .description(proposal.getDescription())
                .proposerId(proposal.getProposerId())
                .ruleType(proposal.getRuleType() == null ? null : proposal.getRuleType().name())
                .ruleValue(proposal.getRuleValue())
                .status(proposal.getStatus().name())
                .votesFor(proposal.getVotesFor())
                .votesAgainst(proposal.getVotesAgainst())
                .votingDeadline(proposal.getVotingDeadline())
                .createdAt(proposal.getCreatedAt())
                .updatedAt(proposal.getUpdatedAt())
                .isNew(true)
                .build();
    }

    private DaoProposal toDomain(DaoProposalEntity entity) {
        return DaoProposal.builder()
                .id(entity.getId())
                .zoneId(entity.getZoneId())
                .tenantId(entity.getTenantId())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .proposerId(entity.getProposerId())
                .ruleType(entity.getRuleType() == null ? null : com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType.valueOf(entity.getRuleType()))
                .ruleValue(entity.getRuleValue())
                .status(DaoProposalStatus.valueOf(entity.getStatus()))
                .votesFor(entity.getVotesFor())
                .votesAgainst(entity.getVotesAgainst())
                .votingDeadline(entity.getVotingDeadline())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
