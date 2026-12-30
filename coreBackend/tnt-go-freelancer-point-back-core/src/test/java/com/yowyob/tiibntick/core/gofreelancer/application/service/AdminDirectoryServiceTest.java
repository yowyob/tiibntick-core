package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.AdminDirectoryQueryPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.AdminDirectoryQueryPort.IdPage;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpClientRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminDirectoryServiceTest {

    private final GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
    private final GofpClientRepository clients = mock(GofpClientRepository.class);
    private final GofpRelayPointRepository relayPoints = mock(GofpRelayPointRepository.class);
    private final AdminDirectoryQueryPort query = mock(AdminDirectoryQueryPort.class);
    private final AdminDirectoryService service = new AdminDirectoryService(freelancers, clients, relayPoints, query);

    private static GofpFreelancer freelancer(FreelancerStatus s, String at) {
        GofpFreelancer f = new GofpFreelancer();
        f.setId(UUID.randomUUID());
        f.setStatus(s);
        f.setCreatedAt(Instant.parse(at));
        return f;
    }

    @Test
    void statsComeFromTheCountsNotFromReadingTheTables() {
        when(query.freelancerCountsByStatus()).thenReturn(Mono.just(Map.of("PENDING", 2L, "APPROVED", 1L)));
        when(query.clientCountsByStatus()).thenReturn(Mono.just(Map.of("ACTIVE", 1L)));
        when(query.relayPointCountsByStatus()).thenReturn(Mono.just(Map.of("REVOKED", 1L)));

        StepVerifier.create(service.stats()).assertNext(m -> {
            assertThat(m).containsEntry("freelancersTotal", 3L).containsEntry("clientsTotal", 1L)
                    .containsEntry("relayPointsTotal", 1L);
            assertThat((Map<String, Object>) m.get("freelancersByStatus")).containsEntry("PENDING", 2L)
                    .containsEntry("APPROVED", 1L);
        }).verifyComplete();
        verify(freelancers, never()).findAll();
        verify(clients, never()).findAll();
        verify(relayPoints, never()).findAll();
    }

    @Test
    void onlyTheRowsOfTheServedPageAreLoadedInTheOrderOfThePage() {
        GofpFreelancer recent = freelancer(FreelancerStatus.PENDING, "2026-12-03T00:00:00Z");
        GofpFreelancer old = freelancer(FreelancerStatus.PENDING, "2026-12-01T00:00:00Z");
        when(query.freelancerIds("PENDING", null, 0, 10))
                .thenReturn(Mono.just(new IdPage(List.of(recent.getId(), old.getId()), 42L)));
        when(freelancers.findById(recent.getId())).thenReturn(Mono.just(recent));
        when(freelancers.findById(old.getId())).thenReturn(Mono.just(old));

        StepVerifier.create(service.freelancers("PENDING", null, 0, 10)).assertNext(l -> {
            assertThat(l.items()).extracting(m -> m.get("id")).containsExactly(recent.getId(), old.getId());
            assertThat(l.total()).isEqualTo(42L);
        }).verifyComplete();
        verify(freelancers, never()).findAll();
    }

    @Test
    void thePageSizeIsCappedBeforeTheQuery() {
        when(query.relayPointIds(any(), any(), anyInt(), anyInt())).thenReturn(Mono.just(new IdPage(List.of(), 0L)));
        StepVerifier.create(service.relayPoints(null, "tantine", 2, 5000)).assertNext(l ->
                assertThat(l.items()).isEmpty()).verifyComplete();
        verify(query).relayPointIds(null, "tantine", 2, AdminDirectoryService.MAX_PAGE_SIZE);
        StepVerifier.create(service.relayPoints(null, null, 0, -4)).assertNext(l -> {}).verifyComplete();
        verify(query).relayPointIds(null, null, 0, 1);
    }

    @Test
    void aRelayPointOfThePageIsRenderedWithItsCounters() {
        GofpRelayPoint r = new GofpRelayPoint();
        r.setId(UUID.randomUUID());
        r.setStatus(RelayPointStatus.APPROVED);
        r.setName("Chez Tantine");
        when(query.relayPointIds(null, "tantine", 0, 10)).thenReturn(Mono.just(new IdPage(List.of(r.getId()), 1L)));
        when(relayPoints.findById(r.getId())).thenReturn(Mono.just(r));
        StepVerifier.create(service.relayPoints(null, "tantine", 0, 10)).assertNext(l ->
                assertThat(l.items().get(0)).containsEntry("name", "Chez Tantine").containsEntry("status", "APPROVED"))
                .verifyComplete();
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
