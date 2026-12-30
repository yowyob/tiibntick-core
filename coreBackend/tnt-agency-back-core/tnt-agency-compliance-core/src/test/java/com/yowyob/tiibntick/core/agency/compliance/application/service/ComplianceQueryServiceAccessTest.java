package com.yowyob.tiibntick.core.agency.compliance.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.core.agency.compliance.application.port.out.DisputeCorePort;
import com.yowyob.tiibntick.core.agency.compliance.application.port.out.IncidentCorePort;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-363 (LMA-022): disputes and incidents are found by (tenant, agency, id), and only by a member of the agency. */
@DisplayName("D-363 — agency disputes and incidents: no read of another agency's records")
class ComplianceQueryServiceAccessTest {

    private final ComplianceOrchestrator orchestrator = mock(ComplianceOrchestrator.class);
    private final DisputeCorePort disputeCore = mock(DisputeCorePort.class);
    private final IncidentCorePort incidentCore = mock(IncidentCorePort.class);
    private final AgencyAccessGuard guard = mock(AgencyAccessGuard.class);
    private ComplianceQueryService service;

    private final UUID tenant = UUID.randomUUID();
    private final UUID mine = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(orchestrator.isEnabled()).thenReturn(true);
        when(guard.requireMember(tenant, mine)).thenReturn(Mono.empty());
        when(guard.requireMember(tenant, other)).thenReturn(
                Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN, "not yours")));
        service = new ComplianceQueryService(orchestrator, disputeCore, incidentCore, guard);
    }

    private DisputeCorePort.DisputeDetail dispute(UUID respondent) {
        return new DisputeCorePort.DisputeDetail("d1", "REF", "OPEN", "DELIVERY", "HIGH", null, null, "x",
                "claimant", null, null, null, 0, respondent == null ? null : respondent.toString());
    }

    private IncidentCorePort.IncidentDetail incident(UUID agency) {
        return new IncidentCorePort.IncidentDetail(UUID.randomUUID(), "INC-1", null, "DAMAGE", "OPEN", "LOW", "x",
                Instant.now(), null, false, agency);
    }

    @Test
    @DisplayName("a dispute of the agency is returned")
    void ownDispute() {
        when(disputeCore.getDispute(tenant, "d1")).thenReturn(Mono.just(dispute(mine)));
        StepVerifier.create(service.getDispute(tenant, mine, "d1")).expectNextCount(1).verifyComplete();
    }

    @Test
    @DisplayName("a dispute of another agency is a 404 for a member, the same as an unknown one")
    void otherAgencyDisputeIsNotFound() {
        when(disputeCore.getDispute(tenant, "d1")).thenReturn(Mono.just(dispute(other)));
        StepVerifier.create(service.getDispute(tenant, mine, "d1"))
                .expectError(TntNotFoundException.class).verify();
    }

    @Test
    @DisplayName("a dispute without respondent is not served to any agency")
    void disputeWithoutRespondent() {
        when(disputeCore.getDispute(tenant, "d1")).thenReturn(Mono.just(dispute(null)));
        StepVerifier.create(service.getDispute(tenant, mine, "d1"))
                .expectError(TntNotFoundException.class).verify();
    }

    @Test
    @DisplayName("a non-member gets a 403 and nothing is read from the dispute core")
    void nonMemberDispute() {
        StepVerifier.create(service.getDispute(tenant, other, "d1"))
                .expectErrorSatisfies(e -> org.assertj.core.api.Assertions.assertThat(
                        ((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN))
                .verify();
        verify(disputeCore, never()).getDispute(any(), any());
    }

    @Test
    @DisplayName("an incident of the agency is returned, another agency's is a 404")
    void incidents() {
        UUID id = UUID.randomUUID();
        when(incidentCore.getIncident(tenant, id)).thenReturn(Mono.just(incident(mine)));
        StepVerifier.create(service.getIncident(tenant, mine, id)).expectNextCount(1).verifyComplete();
        when(incidentCore.getIncident(tenant, id)).thenReturn(Mono.just(incident(other)));
        StepVerifier.create(service.getIncident(tenant, mine, id))
                .expectError(TntNotFoundException.class).verify();
    }

    @Test
    @DisplayName("a non-member cannot list the incidents nor the disputes of the agency")
    void nonMemberLists() {
        StepVerifier.create(service.listIncidents(other, tenant, null, 0, 20))
                .expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.listDisputes(other, tenant, null, 0, 20))
                .expectError(ResponseStatusException.class).verify();
        verify(incidentCore, never()).listIncidents(any());
        verify(disputeCore, never()).listDisputes(any());
    }
}
