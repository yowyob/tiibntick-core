package com.yowyob.tiibntick.core.agency.org.adapter.out.clients;

import com.yowyob.tiibntick.core.organization.application.port.in.ManageAgencyUseCase;
import com.yowyob.tiibntick.core.organization.application.port.in.ManageBranchUseCase;
import com.yowyob.tiibntick.core.organization.application.port.in.ManageHubUseCase;
import com.yowyob.tiibntick.core.organization.domain.vo.OrganizationId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * In-process adapter onto {@code tnt-organization-core} use cases
 * (Agency / Branch / HubRelais).
 *
 * <p>Previously this called {@code POST /api/v1/tenants/{tenantId}/agencies|…}
 * via {@code agencyPlatformWebClient}, which re-entered the HTTP stack with the
 * inbound TNT_ADMIN JWT. That JWT’s {@code tid} is the Kernel system tenant while
 * dossiers live under the Agency product tenant — {@code TenantPathGuard} then
 * blocked the write (D-178: admin cross-tenant is read-only). Calling the use
 * cases in-process skips that loopback.
 */
@Component
public class OrganizationCoreClient implements OrganizationCorePort {

    private static final Logger log = LoggerFactory.getLogger(OrganizationCoreClient.class);

    private final ManageAgencyUseCase manageAgency;
    private final ManageBranchUseCase manageBranch;
    private final ManageHubUseCase manageHub;

    public OrganizationCoreClient(
            ManageAgencyUseCase manageAgency,
            ManageBranchUseCase manageBranch,
            ManageHubUseCase manageHub) {
        this.manageAgency = manageAgency;
        this.manageBranch = manageBranch;
        this.manageHub = manageHub;
    }

    @Override
    public Mono<UUID> registerAgency(RegisterAgencyRequest request) {
        return manageAgency.createAgency(
                        request.kernelOrganizationId(),
                        request.tenantId(),
                        request.name(),
                        request.commerceRegistryNumber(),
                        request.primaryCurrency())
                // The Kernel organization of a candidate is private: the platform service account is not a
                // member, so GET /api/organizations/{id} answers 401/403 even though the organization exists.
                // Its ownership was already proven with the candidate's own JWT when it was linked to the
                // dossier (OnboardingService.linkKernelOrganization) — do not block the approval on it.
                .onErrorResume(WebClientResponseException.class, e -> {
                    int status = e.getStatusCode().value();
                    if (status != 401 && status != 403) {
                        return Mono.error(e);
                    }
                    log.warn("[OrgCore] Kernel refused to read organization {} (HTTP {}): registering the agency "
                                    + "from the organization linked and verified at onboarding",
                            request.kernelOrganizationId(), status);
                    return manageAgency.createAgencyForVerifiedOrganization(
                            request.kernelOrganizationId(),
                            request.tenantId(),
                            request.name(),
                            request.commerceRegistryNumber(),
                            request.primaryCurrency());
                })
                .map(agency -> agency.getId().value())
                .onErrorMap(OrganizationCoreClient::mapRegisterError)
                .doOnSuccess(id -> log.info(
                        "[OrgCore] Agency registered in-process tenantId={} coreAgencyId={}",
                        request.tenantId(), id))
                .doOnError(e -> log.warn(
                        "[OrgCore] Agency registration failed tenantId={}: {}",
                        request.tenantId(), e.getMessage()));
    }

    @Override
    public Mono<UUID> registerBranch(RegisterBranchRequest request) {
        OrganizationId coreAgency = OrganizationId.of(request.coreAgencyId());
        String address = request.address() != null ? request.address() : "";
        // With a Kernel agency, the organization/agency pair was just verified with the caller's own JWT
        // (KernelAgencyBinding): the service account cannot read a company's private organization (403).
        Mono<com.yowyob.tiibntick.core.organization.domain.model.Branch> created =
                request.kernelAgencyId() != null
                        ? manageBranch.createBranchForVerifiedOrganization(
                                request.kernelOrganizationId(), request.kernelAgencyId(), coreAgency,
                                request.tenantId(), request.name(), address, null)
                        : manageBranch.createBranch(
                                        request.kernelOrganizationId(), null, coreAgency,
                                        request.tenantId(), request.name(), address, null)
                                .onErrorResume(WebClientResponseException.class, e -> {
                                    if (!isKernelAccessDenied(e)) {
                                        return Mono.error(e);
                                    }
                                    log.warn("[OrgCore] Kernel refused to read organization {} (HTTP {}): "
                                                    + "registering the branch from the verified organization",
                                            request.kernelOrganizationId(), e.getStatusCode().value());
                                    return manageBranch.createBranchForVerifiedOrganization(
                                            request.kernelOrganizationId(), null, coreAgency,
                                            request.tenantId(), request.name(), address, null);
                                });
        return created
                .map(branch -> branch.getId().value())
                .onErrorMap(OrganizationCoreClient::mapRegisterError)
                .doOnSuccess(id -> log.info(
                        "[OrgCore] Branch registered in-process coreAgencyId={} coreBranchId={}",
                        request.coreAgencyId(), id))
                .doOnError(e -> log.warn(
                        "[OrgCore] Branch registration failed coreAgencyId={}: {}",
                        request.coreAgencyId(), e.getMessage()));
    }

    @Override
    public Mono<UUID> registerHub(RegisterHubRequest request) {
        // Same as registerBranch: a Kernel agency means the organization/agency pair is already verified.
        Mono<com.yowyob.tiibntick.core.organization.domain.model.HubRelais> created =
                request.kernelAgencyId() != null
                        ? manageHub.createHubForVerifiedOrganization(
                                request.kernelOrganizationId(), request.kernelAgencyId(), request.tenantId(),
                                request.name(), request.maxParcelCapacity(), request.geographicPointWkt(),
                                request.openingHours(), null)
                        : manageHub.createHub(
                                        request.kernelOrganizationId(), null, request.tenantId(),
                                        request.name(), request.maxParcelCapacity(),
                                        request.geographicPointWkt(), request.openingHours(), null)
                                .onErrorResume(WebClientResponseException.class, e -> {
                                    if (!isKernelAccessDenied(e)) {
                                        return Mono.error(e);
                                    }
                                    log.warn("[OrgCore] Kernel refused to read organization {} (HTTP {}): "
                                                    + "registering the hub from the verified organization",
                                            request.kernelOrganizationId(), e.getStatusCode().value());
                                    return manageHub.createHubForVerifiedOrganization(
                                            request.kernelOrganizationId(), null, request.tenantId(),
                                            request.name(), request.maxParcelCapacity(),
                                            request.geographicPointWkt(), request.openingHours(), null);
                                });
        return created
                .map(hub -> hub.getId().value())
                .onErrorMap(OrganizationCoreClient::mapRegisterError)
                .doOnSuccess(id -> log.info(
                        "[OrgCore] Hub registered in-process tenantId={} coreHubId={}",
                        request.tenantId(), id))
                .doOnError(e -> log.warn(
                        "[OrgCore] Hub registration failed tenantId={}: {}",
                        request.tenantId(), e.getMessage()));
    }

    private static boolean isKernelAccessDenied(WebClientResponseException e) {
        int status = e.getStatusCode().value();
        return status == 401 || status == 403;
    }

    /**
     * {@link ResponseStatusException} (ex. Kernel org inactive) often reaches the
     * browser as an empty 404 — the BFF then mislabels it as a missing header route.
     * Remap to {@link IllegalStateException} so {@code TntGlobalExceptionHandler}
     * returns a ProblemDetail with a readable {@code detail}.
     */
    private static Throwable mapRegisterError(Throwable error) {
        if (error instanceof ResponseStatusException rse) {
            String reason = rse.getReason() != null ? rse.getReason() : rse.getMessage();
            return new IllegalStateException(
                    "Sync plateforme Core échouée: " + reason, rse);
        }
        return error;
    }
}
