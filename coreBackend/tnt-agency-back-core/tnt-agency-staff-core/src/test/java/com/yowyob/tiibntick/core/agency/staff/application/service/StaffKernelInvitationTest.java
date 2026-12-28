package com.yowyob.tiibntick.core.agency.staff.application.service;

import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyBranchR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRegistryR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyBranchEntity;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRegistryEntity;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyRegistryService;
import com.yowyob.tiibntick.core.agency.staff.adapter.out.persistence.StaffMemberR2dbcRepository;
import com.yowyob.tiibntick.core.agency.staff.adapter.out.persistence.entity.StaffMemberEntity;
import com.yowyob.tiibntick.core.agency.staff.application.port.out.AgencyEmployeeInvitePort;
import com.yowyob.tiibntick.core.agency.staff.domain.vo.StaffRole;
import com.yowyob.tiibntick.core.roles.application.port.in.AssignTntRoleUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Staff registration invites into the Kernel organization")
class StaffKernelInvitationTest {

    private final UUID tenantId = UUID.randomUUID();
    private final UUID agencyId = UUID.randomUUID();
    private final UUID orgId = UUID.randomUUID();
    private final UUID branchId = UUID.randomUUID();
    private final UUID siteId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    private final StaffMemberR2dbcRepository staffRepo = mock(StaffMemberR2dbcRepository.class);
    private final AgencyBranchR2dbcRepository branchRepo = mock(AgencyBranchR2dbcRepository.class);
    private final AgencyRegistryService registry = mock(AgencyRegistryService.class);
    private final AssignTntRoleUseCase assign = mock(AssignTntRoleUseCase.class);
    private AgencyEmployeeInvitePort.InviteCommand sent;
    private StaffMemberService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        ObjectProvider<AssignTntRoleUseCase> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(assign);
        when(assign.assignRole(any(), any(), any(), any())).thenReturn(Mono.empty());
        AgencyEmployeeInvitePort invite = command -> {
            sent = command;
            return Mono.just(new AgencyEmployeeInvitePort.InvitedEmployee(userId, userId, command.email()));
        };
        when(registry.ensureKernelOrganization(tenantId, agencyId)).thenReturn(Mono.just(AgencyRegistryEntity.builder()
                .id(agencyId).tenantId(tenantId).kernelOrganizationId(orgId).coreAgencyId(UUID.randomUUID()).build()));
        when(branchRepo.findByIdAndTenantId(branchId, tenantId)).thenReturn(Mono.just(AgencyBranchEntity.builder()
                .id(branchId).tenantId(tenantId).agencyId(agencyId).kernelAgencyId(siteId).build()));
        when(staffRepo.save(any(StaffMemberEntity.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));
        service = new StaffMemberService(staffRepo, mock(AgencyRegistryR2dbcRepository.class), registry,
                new AgencyCredentialsProvisioningService(invite, provider),
                mock(BranchManagerAssignmentService.class), branchRepo);
    }

    private void register(UUID branch, StaffRole role) {
        StepVerifier.create(service.register(new StaffMemberService.RegisterInput(
                        tenantId, agencyId, branch, "Awa Ndongo", "+237691234567", "Awa@Example.com", role)))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void usesTheKernelSiteOfTheBranch() {
        register(branchId, StaffRole.DISPATCHER);
        assertThat(sent.kernelOrganizationId()).isEqualTo(orgId);
        assertThat(sent.kernelAgencyId()).isEqualTo(siteId);
        assertThat(sent.email()).isEqualTo("awa@example.com");
        verify(assign).assignRole(tenantId, userId, "BRANCH_MANAGER", siteId);
    }

    @Test
    void neverSendsTheCoreAgencyId() {
        register(null, StaffRole.DISPATCHER);
        assertThat(sent.kernelAgencyId()).isNull();
        verify(assign).assignRole(tenantId, userId, "BRANCH_MANAGER", agencyId);
    }

    @Test
    void anAgencyManagerJoinsTheWholeOrganization() {
        register(branchId, StaffRole.AGENCY_MANAGER);
        assertThat(sent.kernelAgencyId()).isNull();
    }
}
