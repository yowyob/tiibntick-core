package com.yowyob.tiibntick.core.agency.compliance.application.service;

import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.compliance.application.port.out.ClaimEventPublisherPort;
import com.yowyob.tiibntick.core.agency.compliance.application.port.out.DisputeCorePort;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Submits a client claim: opens a dispute on the platform dispute-core (when enabled) and emits a
 * claim notification event. Ported from the BFF {@code ClientController.submitClaim} + orchestrator.
 */
@Service
public class ClaimSubmissionService {

    private final ComplianceOrchestrator orchestrator;
    private final ClaimEventPublisherPort claimPublisher;
    private final AgencyAccessGuard agencyAccess;

    /** A plain address: no spaces, one {@code @}, a dot in the domain; length-bounded below. */
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    static final int MAX_EMAIL = 254;
    static final int MAX_DESCRIPTION = 4000;
    static final int MAX_CLAIM_TYPE = 40;

    public ClaimSubmissionService(ComplianceOrchestrator orchestrator,
                                  ClaimEventPublisherPort claimPublisher,
                                  AgencyAccessGuard agencyAccess) {
        this.orchestrator = orchestrator;
        this.claimPublisher = claimPublisher;
        this.agencyAccess = agencyAccess;
    }

    /**
     * What a claim must carry (decision D-363, audit LMA-022): a mission, a contact address, a bounded text. Throws
     * {@link TntValidationException} (400) otherwise; nothing is sent to the dispute core nor published.
     */
    static void validate(UUID missionId, String claimType, String description, String contactEmail) {
        if (missionId == null) {
            throw new TntValidationException("missionId is required");
        }
        if (contactEmail == null || contactEmail.isBlank() || contactEmail.length() > MAX_EMAIL
                || !EMAIL.matcher(contactEmail.trim()).matches()) {
            throw new TntValidationException("contactEmail must be a valid e-mail address");
        }
        if (description == null || description.isBlank() || description.length() > MAX_DESCRIPTION) {
            throw new TntValidationException("description is required (at most " + MAX_DESCRIPTION + " characters)");
        }
        if (claimType != null && claimType.length() > MAX_CLAIM_TYPE) {
            throw new TntValidationException("claimType is too long");
        }
    }

    public Mono<ClaimResult> submit(UUID tenantId, UUID agencyId, UUID missionId,
                                    String claimType, String description, String contactEmail) {
        try {
            validate(missionId, claimType, description, contactEmail);
        } catch (TntValidationException invalid) {
            return Mono.error(invalid);
        }
        // a client files a claim against the agency: the agency must exist in the tenant (the caller need not belong to it)
        return agencyAccess.requireExists(tenantId, agencyId)
                .then(Mono.defer(() -> doSubmit(tenantId, agencyId, missionId, claimType, description,
                        contactEmail.trim())));
    }

    private Mono<ClaimResult> doSubmit(UUID tenantId, UUID agencyId, UUID missionId,
                                       String claimType, String description, String contactEmail) {
        Mono<Optional<String>> disputeRef = orchestrator.openClaim(new DisputeCorePort.OpenDisputeRequest(
                        tenantId, agencyId, missionId, claimType, description, contactEmail))
                .map(view -> Optional.ofNullable(view.reference()))
                .onErrorReturn(Optional.empty())
                .defaultIfEmpty(Optional.empty());

        Mono<String> claimRef = claimPublisher.submitClaim(new ClaimEventPublisherPort.ClaimSubmission(
                tenantId, agencyId, missionId, claimType, description, contactEmail));

        return Mono.zip(disputeRef, claimRef)
                .map(tuple -> {
                    String reference = tuple.getT1().orElse(tuple.getT2());
                    return new ClaimResult(reference, "Réclamation enregistrée.");
                });
    }

    public record ClaimResult(String reference, String message) {}
}
