package com.yowyob.tiibntick.core.agency.compliance.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.compliance.application.port.out.ClaimEventPublisherPort;
import com.yowyob.tiibntick.core.agency.compliance.application.port.out.DisputeCorePort;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-363 (LMA-022): a claim carries a mission, a valid contact address and a bounded text, against a known agency. */
@DisplayName("D-363 — claim submission: validated input")
class ClaimSubmissionServiceValidationTest {

    private final ComplianceOrchestrator orchestrator = mock(ComplianceOrchestrator.class);
    private final ClaimEventPublisherPort publisher = mock(ClaimEventPublisherPort.class);
    private final AgencyAccessGuard guard = mock(AgencyAccessGuard.class);
    private ClaimSubmissionService service;
    private final UUID tenant = UUID.randomUUID();
    private final UUID agency = UUID.randomUUID();
    private final UUID mission = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new ClaimSubmissionService(orchestrator, publisher, guard);
        when(guard.requireExists(tenant, agency)).thenReturn(Mono.empty());
        when(orchestrator.openClaim(any())).thenReturn(Mono.empty());
        when(publisher.submitClaim(any())).thenReturn(Mono.just("CLM-1"));
    }

    private void rejected(UUID missionId, String type, String text, String email) {
        StepVerifier.create(service.submit(tenant, agency, missionId, type, text, email))
                .expectError(TntValidationException.class).verify();
        verify(publisher, never()).submitClaim(any());
        verify(orchestrator, never()).openClaim(any());
    }

    @Test
    @DisplayName("missing mission, bad or missing e-mail, empty or huge text are refused before anything is sent")
    void refusals() {
        rejected(null, "DAMAGE", "broken", "a@b.cm");
        rejected(mission, "DAMAGE", "broken", null);
        rejected(mission, "DAMAGE", "broken", "  ");
        rejected(mission, "DAMAGE", "broken", "not-an-email");
        rejected(mission, "DAMAGE", "broken", "a b@c.d");
        rejected(mission, "DAMAGE", " ", "a@b.cm");
        rejected(mission, "DAMAGE", "x".repeat(ClaimSubmissionService.MAX_DESCRIPTION + 1), "a@b.cm");
        rejected(mission, "T".repeat(ClaimSubmissionService.MAX_CLAIM_TYPE + 1), "broken", "a@b.cm");
    }

    @Test
    @DisplayName("a valid claim is accepted and published")
    void accepted() {
        StepVerifier.create(service.submit(tenant, agency, mission, "DAMAGE", "broken", " a@b.cm "))
                .expectNextMatches(r -> "CLM-1".equals(r.reference())).verifyComplete();
        verify(publisher).submitClaim(any());
    }

    @Test
    @DisplayName("an unknown agency is a 404 and nothing is published")
    void unknownAgency() {
        UUID ghost = UUID.randomUUID();
        when(guard.requireExists(tenant, ghost)).thenReturn(Mono.error(new TntNotFoundException("AGENCY_NOT_FOUND", "x")));
        StepVerifier.create(service.submit(tenant, ghost, mission, "DAMAGE", "broken", "a@b.cm"))
                .expectError(TntNotFoundException.class).verify();
        verify(publisher, never()).submitClaim(any());
    }
}
