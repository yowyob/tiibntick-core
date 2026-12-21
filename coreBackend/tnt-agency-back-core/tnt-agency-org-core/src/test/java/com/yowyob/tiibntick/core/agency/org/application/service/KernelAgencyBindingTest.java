package com.yowyob.tiibntick.core.agency.org.application.service;

import com.yowyob.tiibntick.common.exception.TntConflictException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.org.adapter.out.clients.KernelAgencyPort;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyBranchR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRelayHubR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRegistryEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-224 — a branch / relay point needs a Kernel agency of the company's organization, used only once. */
@DisplayName("D-224 — Kernel agency gate for branches and relay points")
class KernelAgencyBindingTest {

    private final KernelAgencyPort kernelAgencies = mock(KernelAgencyPort.class);
    private final AgencyBranchR2dbcRepository branchRepo = mock(AgencyBranchR2dbcRepository.class);
    private final AgencyRelayHubR2dbcRepository hubRepo = mock(AgencyRelayHubR2dbcRepository.class);
    private KernelAgencyBinding binding;

    private final UUID kernelOrg = UUID.randomUUID();
    private final UUID kernelAgency = UUID.randomUUID();
    private AgencyRegistryEntity agency;

    @BeforeEach
    void setUp() {
        binding = new KernelAgencyBinding(kernelAgencies, branchRepo, hubRepo);
        agency = AgencyRegistryEntity.builder()
                .id(UUID.randomUUID()).tenantId(UUID.randomUUID()).kernelOrganizationId(kernelOrg).build();
        when(branchRepo.existsByKernelAgencyId(any())).thenReturn(Mono.just(false));
        when(hubRepo.existsByKernelAgencyId(any())).thenReturn(Mono.just(false));
        when(kernelAgencies.requireActiveAgencyOfOrganization(kernelOrg, kernelAgency))
                .thenReturn(Mono.just(new KernelAgencyPort.KernelAgencyInfo(kernelAgency, "TGL", "Tongolo", true)));
    }

    @Test
    @DisplayName("a free Kernel agency of the organization is accepted")
    void acceptsFreeKernelAgency() {
        StepVerifier.create(binding.require(agency, kernelAgency)).verifyComplete();
        verify(kernelAgencies).requireActiveAgencyOfOrganization(kernelOrg, kernelAgency);
    }

    @Test
    @DisplayName("no Kernel agency chosen: KERNEL_AGENCY_REQUIRED")
    void kernelAgencyIsRequired() {
        StepVerifier.create(binding.require(agency, null))
                .expectErrorMatches(e -> e instanceof TntValidationException v
                        && "KERNEL_AGENCY_REQUIRED".equals(v.getErrorCode()))
                .verify();
        verify(kernelAgencies, never()).requireActiveAgencyOfOrganization(any(), any());
    }

    @Test
    @DisplayName("an agency without Kernel organization is refused")
    void organizationIsRequired() {
        agency.setKernelOrganizationId(null);
        StepVerifier.create(binding.require(agency, kernelAgency))
                .expectErrorMatches(e -> e instanceof TntValidationException v
                        && "KERNEL_ORGANIZATION_REQUIRED".equals(v.getErrorCode()))
                .verify();
    }

    @Test
    @DisplayName("a Kernel agency already used by a branch is refused")
    void alreadyUsedByABranch() {
        when(branchRepo.existsByKernelAgencyId(kernelAgency)).thenReturn(Mono.just(true));
        StepVerifier.create(binding.require(agency, kernelAgency))
                .expectError(TntConflictException.class)
                .verify();
        verify(kernelAgencies, never()).requireActiveAgencyOfOrganization(any(), any());
    }

    @Test
    @DisplayName("a Kernel agency already used by a relay point is refused")
    void alreadyUsedByAHub() {
        when(hubRepo.existsByKernelAgencyId(kernelAgency)).thenReturn(Mono.just(true));
        StepVerifier.create(binding.require(agency, kernelAgency))
                .expectError(TntConflictException.class)
                .verify();
    }

    @Test
    @DisplayName("the Kernel refusing the agency (not in the organization) is propagated")
    void kernelRejectsTheAgency() {
        when(kernelAgencies.requireActiveAgencyOfOrganization(kernelOrg, kernelAgency))
                .thenReturn(Mono.error(new TntValidationException("KERNEL_AGENCY_NOT_FOUND", "no", null)));
        StepVerifier.create(binding.require(agency, kernelAgency))
                .expectErrorMatches(e -> e instanceof TntValidationException v
                        && "KERNEL_AGENCY_NOT_FOUND".equals(v.getErrorCode()))
                .verify();
    }
}
