package com.yowyob.tiibntick.core.agency.org.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyBranchR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRegistryR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRelayHubR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRegistryEntity;
import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** D-363 (LMA-021): who belongs to an agency, and the 403 / 404 answers. */
@DisplayName("D-363 — AgencyAccessGuard")
class AgencyAccessGuardTest {

    private final AgencyRegistryR2dbcRepository agencyRepo = mock(AgencyRegistryR2dbcRepository.class);
    private final AgencyBranchR2dbcRepository branchRepo = mock(AgencyBranchR2dbcRepository.class);
    private final AgencyRelayHubR2dbcRepository hubRepo = mock(AgencyRelayHubR2dbcRepository.class);
    private final ResolveCurrentUserUseCase currentUser = mock(ResolveCurrentUserUseCase.class);
    private AgencyAccessGuard guard;

    private final UUID tenant = UUID.randomUUID();
    private final UUID agencyId = UUID.randomUUID();
    private final UUID coreAgency = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        guard = new AgencyAccessGuard(agencyRepo, branchRepo, hubRepo, currentUser);
        AgencyRegistryEntity agency = new AgencyRegistryEntity();
        agency.setId(agencyId);
        agency.setTenantId(tenant);
        agency.setKernelOrganizationId(owner);
        agency.setCoreAgencyId(coreAgency);
        when(agencyRepo.findByIdAndTenantId(agencyId, tenant)).thenReturn(Mono.just(agency));
        when(branchRepo.existsByAgencyIdAndKernelAgencyId(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(Mono.just(false));
        when(hubRepo.existsByAgencyIdAndKernelAgencyId(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(Mono.just(false));
    }

    private TntSecurityContext ctx(UUID org, UUID agency, Set<String> perms) {
        return TntSecurityContext.builder().userId(UUID.randomUUID()).tenantId(tenant).organizationId(org)
                .agencyId(agency).permissions(perms).authenticated(true).build();
    }

    @Test
    @DisplayName("the owner organization, the agency itself and a platform admin are members")
    void members() {
        StepVerifier.create(guard.requireMember(ctx(owner, null, Set.of()), tenant, agencyId)).verifyComplete();
        StepVerifier.create(guard.requireMember(ctx(null, agencyId, Set.of()), tenant, agencyId)).verifyComplete();
        StepVerifier.create(guard.requireMember(ctx(null, coreAgency, Set.of()), tenant, agencyId)).verifyComplete();
        StepVerifier.create(guard.requireMember(ctx(null, null, Set.of("tnt:platform:admin")), tenant, agencyId))
                .verifyComplete();
    }

    @Test
    @DisplayName("a site (branch or relay point) of the agency is a member, through its Kernel agency")
    void sites() {
        UUID site = UUID.randomUUID();
        when(branchRepo.existsByAgencyIdAndKernelAgencyId(agencyId, site)).thenReturn(Mono.just(true));
        StepVerifier.create(guard.requireMember(ctx(null, site, Set.of()), tenant, agencyId)).verifyComplete();
        UUID hubSite = UUID.randomUUID();
        when(hubRepo.existsByAgencyIdAndKernelAgencyId(agencyId, hubSite)).thenReturn(Mono.just(true));
        StepVerifier.create(guard.requireMember(ctx(null, hubSite, Set.of()), tenant, agencyId)).verifyComplete();
    }

    @Test
    @DisplayName("another organization or agency is refused with a 403; so is a token without any")
    void strangers() {
        for (TntSecurityContext stranger : new TntSecurityContext[] {
                ctx(UUID.randomUUID(), null, Set.of()), ctx(null, UUID.randomUUID(), Set.of()),
                ctx(null, null, Set.of("billing:read")), TntSecurityContext.anonymous()}) {
            StepVerifier.create(guard.requireMember(stranger, tenant, agencyId))
                    .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                            .isEqualTo(HttpStatus.FORBIDDEN))
                    .verify();
        }
    }

    @Test
    @DisplayName("an agency unknown in the tenant is a 404")
    void unknown() {
        UUID ghost = UUID.randomUUID();
        when(agencyRepo.findByIdAndTenantId(ghost, tenant)).thenReturn(Mono.empty());
        StepVerifier.create(guard.requireMember(ctx(owner, null, Set.of()), tenant, ghost))
                .expectError(TntNotFoundException.class).verify();
        StepVerifier.create(guard.requireExists(tenant, ghost)).expectError(TntNotFoundException.class).verify();
    }
}
