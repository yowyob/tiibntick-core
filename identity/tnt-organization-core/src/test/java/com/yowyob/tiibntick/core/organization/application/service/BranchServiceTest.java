package com.yowyob.tiibntick.core.organization.application.service;

import com.yowyob.tiibntick.core.organization.application.port.out.BranchRepositoryPort;
import com.yowyob.tiibntick.core.organization.application.port.out.KernelOrganizationPort;
import com.yowyob.tiibntick.core.organization.domain.model.Branch;
import com.yowyob.tiibntick.core.organization.domain.vo.OrganizationId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** D-224: the Kernel agency id of a branch and its lookup by the token's {@code aid} claim. */
@ExtendWith(MockitoExtension.class)
@DisplayName("BranchService — Kernel agency id")
class BranchServiceTest {

    @Mock
    private BranchRepositoryPort branchRepository;
    @Mock
    private KernelOrganizationPort kernelOrganizationPort;

    private BranchService service;

    private static final UUID KERNEL_ORG_ID = UUID.randomUUID();
    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final OrganizationId AGENCY_ID = OrganizationId.generate();

    @BeforeEach
    void setUp() {
        service = new BranchService(branchRepository, kernelOrganizationPort);
    }

    @Test
    @DisplayName("createBranch() records the Kernel agency id next to the Kernel organization id")
    void createBranch_recordsKernelAgencyId() {
        UUID kernelAgency = UUID.randomUUID();
        when(kernelOrganizationPort.existsAndActive(KERNEL_ORG_ID)).thenReturn(Mono.just(true));
        when(branchRepository.save(any(Branch.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.createBranch(
                        KERNEL_ORG_ID, kernelAgency, AGENCY_ID, TENANT_ID, "Biyem-Assi", "Face carrefour", null))
                .expectNextMatches(b -> kernelAgency.equals(b.getKernelAgencyId())
                        && KERNEL_ORG_ID.equals(b.getOrganizationId()))
                .verifyComplete();
    }

    @Test
    @DisplayName("findBranchByKernelAgency() returns the branch of this tenant, never another tenant's")
    void findBranchByKernelAgency_isTenantScoped() {
        UUID kernelAgency = UUID.randomUUID();
        Branch branch = Branch.create(KERNEL_ORG_ID, kernelAgency, AGENCY_ID, TENANT_ID, "Tongolo", null, null);
        when(branchRepository.findByKernelAgencyId(kernelAgency)).thenReturn(Mono.just(branch));

        StepVerifier.create(service.findBranchByKernelAgency(TENANT_ID, kernelAgency))
                .expectNext(branch).verifyComplete();
        StepVerifier.create(service.findBranchByKernelAgency(UUID.randomUUID(), kernelAgency)).verifyComplete();
    }
}
