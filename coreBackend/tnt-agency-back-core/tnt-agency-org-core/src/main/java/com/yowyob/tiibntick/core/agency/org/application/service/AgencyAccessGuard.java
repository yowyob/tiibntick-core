package com.yowyob.tiibntick.core.agency.org.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyBranchR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRegistryR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRelayHubR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRegistryEntity;
import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Who belongs to which agency (decision D-363, audit LMA-021): the ERP routes read an agency id from the URL, and the
 * tenant of the token is not enough to read the invoices, disputes or dashboards of an agency that is not the caller's.
 *
 * <p>The caller belongs to an agency (a company of the registry) when it is a platform administrator, or the token's
 * organization is the company's Kernel organization (owner), or the token's agency is the company itself or one of its
 * sites: a branch or a relay point backed by that Kernel agency (D-224). An agency that does not exist in the tenant is a
 * 404, an agency that exists and is not the caller's is a 403.
 */
@Component
@RequiredArgsConstructor
public class AgencyAccessGuard {

    private final AgencyRegistryR2dbcRepository agencyRepo;
    private final AgencyBranchR2dbcRepository branchRepo;
    private final AgencyRelayHubR2dbcRepository hubRepo;
    private final ResolveCurrentUserUseCase currentUser;

    /** The caller of the current request must belong to {@code agencyId}. */
    public Mono<Void> requireMember(UUID tenantId, UUID agencyId) {
        return currentUser.resolveCurrentContextOrAnonymous()
                .flatMap(ctx -> requireMember(ctx, tenantId, agencyId));
    }

    public Mono<Void> requireMember(TntSecurityContext ctx, UUID tenantId, UUID agencyId) {
        return isMember(ctx, tenantId, agencyId)
                .flatMap(member -> member ? Mono.<Void>empty() : Mono.<Void>error(forbidden(agencyId)));
    }

    /** The agency exists in the tenant (404 otherwise): for a route open to the agency's clients, not only its members. */
    public Mono<Void> requireExists(UUID tenantId, UUID agencyId) {
        return agencyRepo.findByIdAndTenantId(agencyId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "AGENCY_NOT_FOUND", "Agency not found: " + agencyId)))
                .then();
    }

    /** Same, for a branch (an antenna of the company). */
    public Mono<Void> requireBranchMember(UUID tenantId, UUID branchId) {
        return branchRepo.findByIdAndTenantId(branchId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException("BRANCH_NOT_FOUND", "Branch not found: " + branchId)))
                .flatMap(branch -> requireMember(tenantId, branch.getAgencyId()));
    }

    /** Same, for an agency relay point. */
    public Mono<Void> requireHubMember(UUID tenantId, UUID hubId) {
        return hubRepo.findByIdAndTenantId(hubId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException("HUB_NOT_FOUND", "Hub not found: " + hubId)))
                .flatMap(hub -> requireMember(tenantId, hub.getAgencyId()));
    }

    /** Whether the caller belongs to the agency; 404 when the agency does not exist in the tenant. */
    public Mono<Boolean> isMember(TntSecurityContext ctx, UUID tenantId, UUID agencyId) {
        if (ctx == null || ctx.userId() == null || agencyId == null) {
            return Mono.just(false);
        }
        return agencyRepo.findByIdAndTenantId(agencyId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "AGENCY_NOT_FOUND", "Agency not found: " + agencyId)))
                .flatMap(agency -> memberOf(ctx, agency));
    }

    private Mono<Boolean> memberOf(TntSecurityContext ctx, AgencyRegistryEntity agency) {
        if (TntUserIdentity.from(ctx).isPlatformAdmin()) {
            return Mono.just(true);
        }
        UUID org = ctx.organizationId();
        if (org != null && org.equals(agency.getKernelOrganizationId())) {
            return Mono.just(true);
        }
        UUID site = ctx.agencyId();
        if (site == null) {
            return Mono.just(false);
        }
        if (site.equals(agency.getId()) || site.equals(agency.getCoreAgencyId())) {
            return Mono.just(true);
        }
        return branchRepo.existsByAgencyIdAndKernelAgencyId(agency.getId(), site)
                .defaultIfEmpty(false)
                .flatMap(inBranch -> inBranch ? Mono.just(true)
                        : hubRepo.existsByAgencyIdAndKernelAgencyId(agency.getId(), site).defaultIfEmpty(false));
    }

    private static ResponseStatusException forbidden(UUID agencyId) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "The caller does not belong to agency " + agencyId);
    }
}
