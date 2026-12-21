package com.yowyob.tiibntick.core.agency.onboarding.adapter.out.clients;

import com.yowyob.tiibntick.core.agency.onboarding.domain.OnboardingApplication;
import com.yowyob.tiibntick.core.agency.org.adapter.in.web.dto.AgencyRegistryResponse;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound port — agency onboarding orchestration (Kernel + Core side effects).
 * Implemented in-process via {@code AgencyOnboardingUseCase}, not via HTTP loopback.
 */
public interface OnboardingKernelPort {

    /** Admin provisioning input (phase 2). */
    record ProvisionRequest(
            AgencyRegistryResponse agency,
            OnboardingApplication application,
            String defaultCurrency,
            UUID reviewerId
    ) {}

    /** Identifiers and side effects returned by Core after approval. */
    record ProvisionResult(
            UUID organizationId,
            UUID businessActorId,
            UUID coreAgencyId,
            boolean tntRolesProvisioned,
            boolean platformOptionsInitialized,
            UUID ownerRoleAssignmentId
    ) {}

    /**
     * Phase 1 — create candidate Kernel BusinessActor via Core
     * {@code POST .../kernel-identity} (requires candidate Bearer JWT).
     */
    Mono<UUID> onboardApplicantBusinessActor(AgencyRegistryResponse agency, OnboardingApplication application);

    /**
     * Verifies, <b>with the caller's own JWT</b> (the candidate owner), that the Kernel organization exists
     * and is readable by them ({@code GET /api/organizations/{id}}). Called when the organization is linked
     * to the dossier: the platform service account cannot read a candidate's private organization, so this
     * is the one moment its ownership can be proven. Completes empty when verified; fails with a business
     * error when the organization is unknown or not accessible to the caller.
     */
    Mono<Void> verifyOrganizationAsCaller(UUID organizationId);

    /**
     * Phase 2 — full orchestration via Core {@code POST .../approve}.
     */
    Mono<ProvisionResult> provisionOrganization(ProvisionRequest request);

    /**
     * Phase 2b — assigns the owner role if the {@code /approve} call did not do so.
     */
    Mono<Void> assignAgencyManagerRole(UUID agencyId, UUID tenantId, UUID organizationId,
                                       UUID ownerUserId, UUID reviewerId);
}
