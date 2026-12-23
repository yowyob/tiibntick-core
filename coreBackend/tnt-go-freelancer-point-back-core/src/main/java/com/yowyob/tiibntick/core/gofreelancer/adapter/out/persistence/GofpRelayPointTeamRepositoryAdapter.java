package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.GofpRelayPointTeamR2dbcRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointTeamRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointTeamMember;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Outbound adapter: the relay point team on the R2DBC repository. */
@Component
@RequiredArgsConstructor
public class GofpRelayPointTeamRepositoryAdapter implements GofpRelayPointTeamRepository {

    private final GofpRelayPointTeamR2dbcRepository repository;

    @Override
    public Mono<GofpRelayPointTeamMember> save(GofpRelayPointTeamMember member) {
        return repository.save(member);
    }

    @Override
    public Mono<GofpRelayPointTeamMember> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public Flux<GofpRelayPointTeamMember> findActiveByRelayPointId(UUID relayPointId) {
        return repository.findByRelayPointIdAndStatus(relayPointId, GofpRelayPointTeamMember.ACTIVE);
    }

    @Override
    public Flux<GofpRelayPointTeamMember> findActiveByUserId(UUID userId) {
        return repository.findByUserIdAndStatus(userId, GofpRelayPointTeamMember.ACTIVE);
    }

    @Override
    public Mono<GofpRelayPointTeamMember> findActive(UUID relayPointId, UUID userId, String roleCode) {
        return repository.findByRelayPointIdAndUserIdAndRoleCodeAndStatus(
                relayPointId, userId, roleCode, GofpRelayPointTeamMember.ACTIVE);
    }
}
