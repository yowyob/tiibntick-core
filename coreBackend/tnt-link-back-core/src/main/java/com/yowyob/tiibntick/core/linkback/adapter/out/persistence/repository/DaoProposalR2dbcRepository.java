package com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository;

import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.entity.DaoProposalEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface DaoProposalR2dbcRepository extends ReactiveCrudRepository<DaoProposalEntity, UUID> {

    Mono<DaoProposalEntity> findByIdAndTenantId(UUID id, UUID tenantId);

    Flux<DaoProposalEntity> findByTenantIdAndZoneId(UUID tenantId, UUID zoneId);

    Flux<DaoProposalEntity> findByTenantIdAndZoneIdAndStatus(UUID tenantId, UUID zoneId, String status);

    @org.springframework.data.r2dbc.repository.Query("SELECT * FROM tnt_link.dao_proposals WHERE status = 'OPEN' AND voting_deadline <= :now ORDER BY voting_deadline LIMIT 200")
    Flux<DaoProposalEntity> findDueForClosing(java.time.Instant now);

    @org.springframework.data.r2dbc.repository.Modifying
    @org.springframework.data.r2dbc.repository.Query("UPDATE tnt_link.dao_proposals SET "
            + "votes_for = (SELECT count(*) FROM tnt_link.dao_proposal_votes v WHERE v.proposal_id = :id AND v.in_favor), "
            + "votes_against = (SELECT count(*) FROM tnt_link.dao_proposal_votes v WHERE v.proposal_id = :id AND NOT v.in_favor), "
            + "updated_at = now() WHERE id = :id AND status = 'OPEN'")
    Mono<Integer> refreshTally(UUID id);
}
