package com.yowyob.tiibntick.core.gofreelancer;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointTeamRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointTeamService;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Test doubles for the relay point team: an empty team, and a team service whose hooks do nothing. */
public final class TeamFixtures {

    private TeamFixtures() {}

    /** A team repository where nobody is a member of any point. */
    public static GofpRelayPointTeamRepository emptyTeam() {
        GofpRelayPointTeamRepository team = mock(GofpRelayPointTeamRepository.class);
        when(team.findActiveByUserId(any())).thenReturn(Flux.empty());
        when(team.findActiveByRelayPointId(any())).thenReturn(Flux.empty());
        when(team.findActive(any(), any(), any())).thenReturn(Mono.empty());
        return team;
    }

    /** A team service whose owner-role and fleet hooks complete without doing anything. */
    public static RelayPointTeamService noopTeamService() {
        RelayPointTeamService service = mock(RelayPointTeamService.class);
        when(service.ensureOwnerRole(any(), any())).thenReturn(Mono.empty());
        when(service.driverAssigned(any(), any(), any())).thenReturn(Mono.empty());
        when(service.driverReleased(any(), any(), any(), anyBoolean())).thenReturn(Mono.empty());
        return service;
    }
}
