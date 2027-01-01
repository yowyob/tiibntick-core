package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.TeamFixtures;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpRelayPointUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointTeamRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointDirectoryService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointTeamMember;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * D-414 — {@code /mine/all} says what the caller is on <b>each</b> of his relay points (owner and/or team roles), so a list
 * of points can show the role per point, not only on the point of the session.
 */
@DisplayName("My relay points — the caller's role on each one")
class RelayPointCallerRoleTest {

    static final UUID BOTH = UUID.fromString("11111111-0000-0000-0000-000000000414");   // owns P_OWN, is a driver on P_TEAM
    static final UUID DRIVER_ONLY = UUID.fromString("22222222-0000-0000-0000-000000000414");
    static final UUID BOTH_FREELANCER = UUID.fromString("33333333-0000-0000-0000-000000000414");
    static final UUID OTHER_FREELANCER = UUID.fromString("44444444-0000-0000-0000-000000000414");
    static final UUID P_OWN = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000414");
    static final UUID P_TEAM = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000414");

    private final GofpRelayPointRepository relayPoints = mock(GofpRelayPointRepository.class);
    private final GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
    private final GofpRelayPointTeamRepository team = mock(GofpRelayPointTeamRepository.class);
    private final GofpRelayPointUseCase useCase = mock(GofpRelayPointUseCase.class);
    private final RelayPointDirectoryService directory = mock(RelayPointDirectoryService.class);

    private static GofpRelayPoint point(UUID id, UUID freelancer, long ageSeconds) {
        return GofpRelayPoint.builder().id(id).coreRelayPointId(UUID.randomUUID()).coreFreelancerId(freelancer)
                .name("Point " + id.toString().substring(0, 4)).ownerEmail("owner@example.org").ownerPhone("+237600000000")
                .maxDeposits(50).rating(4.5).status(RelayPointStatus.APPROVED).isActive(true)
                .createdAt(Instant.now().minusSeconds(ageSeconds)).build();
    }

    private static GofpRelayPointTeamMember member(UUID point, UUID user, String role) {
        return GofpRelayPointTeamMember.builder().id(UUID.randomUUID()).relayPointId(point).userId(user).roleCode(role)
                .contractType("INDEPENDENT").status(GofpRelayPointTeamMember.ACTIVE).source(GofpRelayPointTeamMember.SOURCE_TEAM).build();
    }

    @BeforeEach
    void setUp() {
        when(freelancers.findByCoreUserId(any())).thenReturn(Mono.empty());
        when(freelancers.findByCoreUserId(BOTH)).thenReturn(Mono.just(GofpFreelancer.builder()
                .id(BOTH_FREELANCER).coreFreelancerId(BOTH_FREELANCER).coreUserId(BOTH).build()));
        when(relayPoints.findAllByCoreFreelancerId(any())).thenReturn(Flux.empty());
        when(relayPoints.findAllByCoreFreelancerId(BOTH_FREELANCER)).thenAnswer(i -> Flux.just(point(P_OWN, BOTH_FREELANCER, 100)));
        when(relayPoints.findById(P_TEAM)).thenAnswer(i -> Mono.just(point(P_TEAM, OTHER_FREELANCER, 10)));
        when(team.findActiveByUserId(any())).thenReturn(Flux.empty());
        when(team.findActiveByUserId(BOTH)).thenReturn(Flux.just(member(P_TEAM, BOTH, "RELAY_POINT_DRIVER")));
        when(team.findActiveByUserId(DRIVER_ONLY)).thenReturn(Flux.just(
                member(P_TEAM, DRIVER_ONLY, "RELAY_POINT_DRIVER"), member(P_TEAM, DRIVER_ONLY, "RELAY_OPERATOR"),
                member(P_OWN, DRIVER_ONLY, "RELAY_POINT_MANAGER")));
        when(relayPoints.findById(P_OWN)).thenAnswer(i -> Mono.just(point(P_OWN, BOTH_FREELANCER, 100)));
        when(directory.withOccupancy(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
    }

    private WebTestClient as(UUID userId, String... roles) {
        TntSecurityContext ctx = TntSecurityContext.builder().userId(userId).tenantId(UUID.randomUUID())
                .authenticated(true).roles(Set.of(roles)).build();
        RelayPointAccessGuard guard = new RelayPointAccessGuard(relayPoints, freelancers, team);
        return WebTestClient.bindToController(
                        new GofpRelayPointProfileController(useCase, guard, directory, TeamFixtures.noopTeamService()))
                .controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new RelayPointAccessControllerTest.FixedContextResolver(ctx)))
                .build();
    }

    @Test
    @DisplayName("an owner who is also a driver elsewhere: owner on his point, driver on the other, each point says so")
    void ownerAndDriverOnDifferentPoints() {
        as(BOTH).get().uri("/api/v1/gofp/relay-point-profiles/mine/all")
                .exchange().expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                // most recent first: the team point (10 s old) then his own (100 s old)
                .jsonPath("$[0].id").isEqualTo(P_TEAM.toString())
                .jsonPath("$[0].callerOwner").isEqualTo(false)
                .jsonPath("$[0].callerRoles.length()").isEqualTo(1)
                .jsonPath("$[0].callerRoles[0]").isEqualTo("RELAY_POINT_DRIVER")
                .jsonPath("$[1].id").isEqualTo(P_OWN.toString())
                .jsonPath("$[1].callerOwner").isEqualTo(true)
                .jsonPath("$[1].callerRoles.length()").isEqualTo(0);
    }

    @Test
    @DisplayName("a team member with several roles: each role once, sorted, and only those held on that very point")
    void rolesAreThoseOfThatPoint() {
        as(DRIVER_ONLY).get().uri("/api/v1/gofp/relay-point-profiles/mine/all")
                .exchange().expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].id").isEqualTo(P_TEAM.toString())
                .jsonPath("$[0].callerOwner").isEqualTo(false)
                .jsonPath("$[0].callerRoles[0]").isEqualTo("RELAY_OPERATOR")
                .jsonPath("$[0].callerRoles[1]").isEqualTo("RELAY_POINT_DRIVER")
                .jsonPath("$[1].id").isEqualTo(P_OWN.toString())
                .jsonPath("$[1].callerOwner").isEqualTo(false)
                .jsonPath("$[1].callerRoles[0]").isEqualTo("RELAY_POINT_MANAGER");
    }

    @Test
    @DisplayName("staff are left unlabelled (they are not part of the team of any point)")
    void staffIsNotLabelled() {
        // staff reach /mine/all through their own points only; the label is never invented for them
        as(BOTH, "TNT_ADMIN").get().uri("/api/v1/gofp/relay-point-profiles/mine/all")
                .exchange().expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].callerOwner").doesNotExist()
                .jsonPath("$[0].callerRoles").doesNotExist();
    }

    @Test
    @DisplayName("a driver, whose role reads the fleet only, gets the reduced card on /mine instead of a 403 (D-415)")
    void driverGetsTheReducedCardOnMine() {
        as(BOTH).get().uri("/api/v1/gofp/relay-point-profiles/mine")
                .exchange().expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(P_TEAM.toString())
                .jsonPath("$.name").exists()
                .jsonPath("$.status").isEqualTo("APPROVED")
                .jsonPath("$.callerRoles[0]").isEqualTo("RELAY_POINT_DRIVER")
                .jsonPath("$.ownerEmail").doesNotExist()
                .jsonPath("$.ownerPhone").doesNotExist()
                .jsonPath("$.maxDeposits").doesNotExist()
                .jsonPath("$.rating").doesNotExist();
    }

    @Test
    @DisplayName("on /mine/all the same person is reduced on the point he drives for and complete on the one he owns")
    void reducedOnlyWhereTheRoleCannotRead() {
        as(BOTH).get().uri("/api/v1/gofp/relay-point-profiles/mine/all")
                .exchange().expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].id").isEqualTo(P_TEAM.toString())
                .jsonPath("$[0].ownerEmail").doesNotExist()
                .jsonPath("$[0].maxDeposits").doesNotExist()
                .jsonPath("$[1].id").isEqualTo(P_OWN.toString())
                .jsonPath("$[1].ownerEmail").isEqualTo("owner@example.org")
                .jsonPath("$[1].maxDeposits").isEqualTo(50);
    }

    @Test
    @DisplayName("somebody who is nothing on any point still finds nothing on /mine")
    void strangerFindsNothing() {
        as(UUID.randomUUID()).get().uri("/api/v1/gofp/relay-point-profiles/mine")
                .exchange().expectStatus().isNotFound();
    }
}
