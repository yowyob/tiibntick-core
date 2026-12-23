package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.TeamFixtures;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * D-225 — an owner can have several relay points, one per Kernel agency (the token's {@code aid}); the Kernel ids
 * come from the token, never from the body.
 */
@DisplayName("D-225 — relay point of the token's Kernel agency")
class RelayPointKernelAgencySelectionTest {

    private final GofpRelayPointRepository relayPoints = mock(GofpRelayPointRepository.class);
    private final GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
    private final RelayPointAccessGuard guard = new RelayPointAccessGuard(relayPoints, freelancers, TeamFixtures.emptyTeam());

    private final UUID user = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID oid = UUID.randomUUID();
    private final UUID aidA = UUID.randomUUID();
    private final UUID aidB = UUID.randomUUID();

    private GofpRelayPoint point(String name, UUID kernelOrg, UUID kernelAgency, Instant createdAt) {
        return GofpRelayPoint.builder().id(UUID.randomUUID()).coreRelayPointId(UUID.randomUUID())
                .coreFreelancerId(owner).name(name).status(RelayPointStatus.APPROVED).isActive(true)
                .kernelOrganizationId(kernelOrg).kernelAgencyId(kernelAgency).createdAt(createdAt).build();
    }

    private TntSecurityContext ctx(UUID aid) {
        return TntSecurityContext.builder().userId(user).tenantId(UUID.randomUUID()).organizationId(aid == null ? null : oid)
                .agencyId(aid).authenticated(true).roles(Set.of()).build();
    }

    private void owns(GofpRelayPoint... mine) {
        when(freelancers.findByCoreUserId(any())).thenReturn(Mono.just(
                GofpFreelancer.builder().id(owner).coreFreelancerId(owner).coreUserId(user).build()));
        when(relayPoints.findAllByCoreFreelancerId(owner)).thenReturn(Flux.just(mine));
    }

    private final Instant older = Instant.parse("2026-12-01T00:00:00Z");
    private final Instant newer = Instant.parse("2026-12-10T00:00:00Z");

    @BeforeEach
    void noRelayPoints() {
        when(relayPoints.findAllByCoreFreelancerId(any())).thenReturn(Flux.empty());
    }

    @Test
    @DisplayName("the current point is the one of the token's aid, not the most recent")
    void currentPointFollowsTheAid() {
        GofpRelayPoint a = point("A", oid, aidA, older);
        GofpRelayPoint b = point("B", oid, aidB, newer);
        owns(a, b);

        StepVerifier.create(guard.currentRelayPoint(ctx(aidA))).expectNext(a).verifyComplete();
        StepVerifier.create(guard.currentRelayPoint(ctx(aidB))).expectNext(b).verifyComplete();
        StepVerifier.create(guard.currentRelayPoint(ctx(null))).expectNext(b).verifyComplete();
    }

    @Test
    @DisplayName("an aid that matches no point falls back to the most recent one, as before D-225")
    void unknownAidFallsBack() {
        GofpRelayPoint a = point("A", oid, aidA, older);
        owns(a);

        StepVerifier.create(guard.currentRelayPoint(ctx(UUID.randomUUID()))).expectNext(a).verifyComplete();
    }

    @Test
    @DisplayName("an upsert with a new aid creates a SECOND point, pending, with the Kernel ids of the token")
    void newAidCreatesAnotherPoint() {
        owns(point("A", oid, aidA, older));
        GofpRelayPoint body = GofpRelayPoint.builder().name("Second").kernelAgencyId(UUID.randomUUID())
                .kernelOrganizationId(UUID.randomUUID()).status(RelayPointStatus.APPROVED).build();

        StepVerifier.create(guard.prepareMine(body, ctx(aidB))).assertNext(p -> {
            assertThat(p.getId()).isNull();
            assertThat(p.getStatus()).isEqualTo(RelayPointStatus.PENDING);
            assertThat(p.getKernelAgencyId()).isEqualTo(aidB);
            assertThat(p.getKernelOrganizationId()).isEqualTo(oid);
            assertThat(p.getCoreRelayPointId()).isNotNull();
        }).verifyComplete();
    }

    @Test
    @DisplayName("an upsert with the aid of an existing point updates that point and keeps its Kernel ids")
    void sameAidUpdatesThatPoint() {
        GofpRelayPoint a = point("A", oid, aidA, older);
        GofpRelayPoint b = point("B", oid, aidB, newer);
        owns(a, b);
        GofpRelayPoint body = GofpRelayPoint.builder().name("A renamed").kernelAgencyId(aidB).build();

        StepVerifier.create(guard.prepareMine(body, ctx(aidA))).assertNext(p -> {
            assertThat(p.getId()).isEqualTo(a.getId());
            assertThat(p.getCoreRelayPointId()).isEqualTo(a.getCoreRelayPointId());
            assertThat(p.getKernelAgencyId()).isEqualTo(aidA);
            assertThat(p.getName()).isEqualTo("A renamed");
        }).verifyComplete();
    }

    @Test
    @DisplayName("a point created before D-225 (no Kernel agency) is adopted by the first aid that works on it")
    void legacyPointIsAdopted() {
        GofpRelayPoint legacy = point("Old", null, null, older);
        owns(legacy);
        GofpRelayPoint body = GofpRelayPoint.builder().name("Old").build();

        StepVerifier.create(guard.prepareMine(body, ctx(aidA))).assertNext(p -> {
            assertThat(p.getId()).isEqualTo(legacy.getId());
            assertThat(p.getKernelAgencyId()).isEqualTo(aidA);
            assertThat(p.getKernelOrganizationId()).isEqualTo(oid);
        }).verifyComplete();
    }

    @Test
    @DisplayName("without aid the upsert keeps the single-point behaviour: the most recent point, ids untouched")
    void noAidKeepsLegacyBehaviour() {
        GofpRelayPoint a = point("A", oid, aidA, older);
        GofpRelayPoint b = point("B", oid, aidB, newer);
        owns(a, b);

        StepVerifier.create(guard.prepareMine(GofpRelayPoint.builder().name("x").build(), ctx(null)))
                .assertNext(p -> {
                    assertThat(p.getId()).isEqualTo(b.getId());
                    assertThat(p.getKernelAgencyId()).isEqualTo(aidB);
                }).verifyComplete();
    }

    @Test
    @DisplayName("listing: myRelayPoints returns every point, most recent first")
    void listsAllMine() {
        GofpRelayPoint a = point("A", oid, aidA, older);
        GofpRelayPoint b = point("B", oid, aidB, newer);
        owns(a, b);

        StepVerifier.create(guard.myRelayPoints(ctx(aidA)).collectList())
                .assertNext(all -> assertThat(all).extracting(GofpRelayPoint::getName).isEqualTo(List.of("B", "A")))
                .verifyComplete();
    }
}
