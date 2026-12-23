package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointTeamMember;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Reactive R2DBC repository of the relay point team. */
public interface GofpRelayPointTeamR2dbcRepository extends ReactiveCrudRepository<GofpRelayPointTeamMember, UUID> {

    Flux<GofpRelayPointTeamMember> findByRelayPointIdAndStatus(UUID relayPointId, String status);

    Flux<GofpRelayPointTeamMember> findByUserIdAndStatus(UUID userId, String status);

    Mono<GofpRelayPointTeamMember> findByRelayPointIdAndUserIdAndRoleCodeAndStatus(
            UUID relayPointId, UUID userId, String roleCode, String status);
}
