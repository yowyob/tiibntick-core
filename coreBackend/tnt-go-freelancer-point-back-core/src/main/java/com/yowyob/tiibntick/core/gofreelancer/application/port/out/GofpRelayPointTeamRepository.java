package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointTeamMember;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Outbound port: the team of a relay point. Only {@code ACTIVE} rows count unless stated. */
public interface GofpRelayPointTeamRepository {

    Mono<GofpRelayPointTeamMember> save(GofpRelayPointTeamMember member);

    Mono<GofpRelayPointTeamMember> findById(UUID id);

    /** The active members of a relay point. */
    Flux<GofpRelayPointTeamMember> findActiveByRelayPointId(UUID relayPointId);

    /** Every active membership of a user (one per point and role). */
    Flux<GofpRelayPointTeamMember> findActiveByUserId(UUID userId);

    /** The active membership of this user, in this role, at this point. */
    Mono<GofpRelayPointTeamMember> findActive(UUID relayPointId, UUID userId, String roleCode);
}
