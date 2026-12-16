package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpClientRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpClient;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.client.ClientStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SuppressWarnings("unchecked")
class AdminDirectoryServiceTest {

    private final GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
    private final GofpClientRepository clients = mock(GofpClientRepository.class);
    private final GofpRelayPointRepository relayPoints = mock(GofpRelayPointRepository.class);
    private final com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.GofpUserR2dbcRepository users =
            mock(com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.GofpUserR2dbcRepository.class);
    private final AdminDirectoryService service = new AdminDirectoryService(freelancers, clients, relayPoints, users);

    private static GofpFreelancer freelancer(FreelancerStatus s, String at) {
        GofpFreelancer f = new GofpFreelancer();
        f.setId(UUID.randomUUID());
        f.setStatus(s);
        f.setCreatedAt(Instant.parse(at));
        return f;
    }

    @Test
    void statsCountEveryPopulationByStatus() {
        when(freelancers.findAll()).thenReturn(Flux.just(freelancer(FreelancerStatus.PENDING, "2026-12-01T00:00:00Z"),
                freelancer(FreelancerStatus.PENDING, "2026-12-02T00:00:00Z"),
                freelancer(FreelancerStatus.APPROVED, "2026-12-03T00:00:00Z")));
        GofpClient c = new GofpClient();
        c.setStatus(ClientStatus.ACTIVE);
        when(clients.findAll()).thenReturn(Flux.just(c));
        GofpRelayPoint r = new GofpRelayPoint();
        r.setStatus(RelayPointStatus.REVOKED);
        when(relayPoints.findAll()).thenReturn(Flux.just(r));

        StepVerifier.create(service.stats()).assertNext(m -> {
            assertThat(m).containsEntry("freelancersTotal", 3L).containsEntry("clientsTotal", 1L)
                    .containsEntry("relayPointsTotal", 1L);
            assertThat((java.util.Map<String, Object>) m.get("freelancersByStatus")).containsEntry("PENDING", 2L)
                    .containsEntry("APPROVED", 1L);
        }).verifyComplete();
    }

    @Test
    void theListIsFilteredByStatusNewestFirstAndPaged() {
        GofpFreelancer old = freelancer(FreelancerStatus.PENDING, "2026-12-01T00:00:00Z");
        GofpFreelancer recent = freelancer(FreelancerStatus.PENDING, "2026-12-03T00:00:00Z");
        GofpFreelancer other = freelancer(FreelancerStatus.APPROVED, "2026-12-02T00:00:00Z");
        when(freelancers.findAll()).thenReturn(Flux.just(old, other, recent));

        StepVerifier.create(service.freelancers(" pending ", null, 0, 10)).assertNext(l -> {
                assertThat(l.items()).extracting(m -> m.get("id")).containsExactly(recent.getId(), old.getId());
                assertThat(l.total()).isEqualTo(2L);
            })
                .verifyComplete();
        StepVerifier.create(service.freelancers("PENDING", null, 1, 1)).assertNext(l -> {
                assertThat(l.items()).extracting(m -> m.get("id")).containsExactly(old.getId());
                assertThat(l.total()).isEqualTo(2L);
            }).verifyComplete();
    }

    @Test
    void qFindsAFreelancerByCommercialNameOrByThePersonsNameEmailAndPhone() {
        UUID userA = UUID.randomUUID(), userB = UUID.randomUUID();
        GofpFreelancer a = freelancer(FreelancerStatus.APPROVED, "2026-12-01T00:00:00Z");
        a.setCoreUserId(userA);
        a.setCommercialName("Express Ndjock");
        GofpFreelancer b = freelancer(FreelancerStatus.APPROVED, "2026-12-02T00:00:00Z");
        b.setCoreUserId(userB);
        when(freelancers.findAll()).thenReturn(Flux.just(a, b));
        com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser ua =
                new com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser();
        ua.setCoreUserId(userA);
        ua.setFirstName("Awa");
        ua.setEmail("awa@example.org");
        com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser ub =
                new com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser();
        ub.setCoreUserId(userB);
        ub.setFirstName("Paul");
        ub.setPhone("+237699000111");
        when(users.findAll()).thenReturn(Flux.just(ua, ub));
        StepVerifier.create(service.freelancers(null, " NDJOCK ", 0, 10)).assertNext(l ->
                assertThat(l.items()).extracting(m -> m.get("id")).containsExactly(a.getId())).verifyComplete();
        StepVerifier.create(service.freelancers(null, "awa@EXAMPLE", 0, 10)).assertNext(l ->
                assertThat(l.items()).extracting(m -> m.get("id")).containsExactly(a.getId())).verifyComplete();
        StepVerifier.create(service.freelancers(null, "699000", 0, 10)).assertNext(l -> {
            assertThat(l.items()).extracting(m -> m.get("id")).containsExactly(b.getId());
            assertThat(l.total()).isEqualTo(1L);
        }).verifyComplete();
    }

    @Test
    void qFindsARelayPointByItsNameOrItsOwner() {
        GofpRelayPoint r = new GofpRelayPoint();
        r.setId(UUID.randomUUID());
        r.setStatus(RelayPointStatus.APPROVED);
        r.setName("Chez Tantine");
        r.setOwnerLastName("Mbarga");
        GofpRelayPoint other = new GofpRelayPoint();
        other.setId(UUID.randomUUID());
        other.setStatus(RelayPointStatus.APPROVED);
        other.setName("Boutique Sud");
        when(relayPoints.findAll()).thenReturn(Flux.just(r, other));
        StepVerifier.create(service.relayPoints(null, "tantine", 0, 10)).assertNext(l ->
                assertThat(l.items()).extracting(m -> m.get("id")).containsExactly(r.getId())).verifyComplete();
        StepVerifier.create(service.relayPoints(null, "MBARGA", 0, 10)).assertNext(l ->
                assertThat(l.total()).isEqualTo(1L)).verifyComplete();
    }

    @Test
    void anUnknownProfileIs404() {
        UUID id = UUID.randomUUID();
        when(freelancers.findById(id)).thenReturn(Mono.empty());
        StepVerifier.create(service.freelancer(id)).expectError(ResponseStatusException.class).verify();
    }

    @Test
    void aRowCarriesNoContactDetail() {
        GofpFreelancer f = freelancer(FreelancerStatus.APPROVED, "2026-12-01T00:00:00Z");
        assertThat(AdminDirectoryService.row(f).keySet()).doesNotContain("email", "phone", "user");
    }
}
