package com.yowyob.tiibntick.core.agency.staff.application.service;

import com.yowyob.tiibntick.common.exception.TntConflictException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyBranchR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyBranchEntity;
import com.yowyob.tiibntick.core.agency.org.application.mapper.AgencyOrgMapper;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyBranchService;
import com.yowyob.tiibntick.core.agency.staff.adapter.out.persistence.StaffMemberR2dbcRepository;
import com.yowyob.tiibntick.core.agency.staff.adapter.out.persistence.entity.StaffMemberEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Branch manager designation")
class BranchManagerAssignmentServiceTest {

    private final AgencyBranchR2dbcRepository branchRepo = mock(AgencyBranchR2dbcRepository.class);
    private final StaffMemberR2dbcRepository staffRepo = mock(StaffMemberR2dbcRepository.class);
    private final AgencyBranchService branchService = mock(AgencyBranchService.class);
    private BranchManagerAssignmentService service;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID agencyId = UUID.randomUUID();
    private AgencyBranchEntity branch;

    @BeforeEach
    void setUp() {
        service = new BranchManagerAssignmentService(branchRepo, staffRepo, branchService);
        branch = branch("Ndokoti");
        when(branchRepo.findByIdAndTenantId(branch.getId(), tenantId)).thenReturn(Mono.just(branch));
        when(branchRepo.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(staffRepo.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(branchRepo.findByManagerIdAndTenantId(any(), any())).thenReturn(Flux.empty());
        when(branchService.toResponse(any()))
                .thenAnswer(inv -> Mono.just(AgencyOrgMapper.toBranchResponse(inv.getArgument(0))));
    }

    @Test
    @DisplayName("a branch manager is attached to the branch he now manages")
    void branchManagerIsAttached() {
        StaffMemberEntity member = member("BRANCH_MANAGER", null);

        StepVerifier.create(service.assign(tenantId, branch.getId(), member.getId()))
                .assertNext(r -> assertThat(r.managerId()).isEqualTo(member.getId()))
                .verifyComplete();
        assertThat(member.getBranchId()).isEqualTo(branch.getId());
    }

    @Test
    @DisplayName("a branch manager cannot manage a second branch")
    void branchManagerManagesOneBranch() {
        StaffMemberEntity member = member("BRANCH_MANAGER", null);
        AgencyBranchEntity other = branch("Akwa");
        other.setManagerId(member.getId());
        when(branchRepo.findByManagerIdAndTenantId(member.getId(), tenantId)).thenReturn(Flux.just(other));

        StepVerifier.create(service.assign(tenantId, branch.getId(), member.getId()))
                .expectErrorMatches(e -> e instanceof TntConflictException c
                        && "BRANCH_MANAGER_ALREADY_ASSIGNED".equals(c.getErrorCode()))
                .verify();
        verify(branchRepo, never()).save(any());
    }

    @Test
    @DisplayName("the agency director can be designated on several branches, without changing his attachment")
    void agencyManagerNeedsNoExtraRole() {
        StaffMemberEntity director = member("AGENCY_MANAGER", null);
        AgencyBranchEntity other = branch("Akwa");
        other.setManagerId(director.getId());
        when(branchRepo.findByManagerIdAndTenantId(director.getId(), tenantId)).thenReturn(Flux.just(other));

        StepVerifier.create(service.assign(tenantId, branch.getId(), director.getId()))
                .assertNext(r -> assertThat(r.managerId()).isEqualTo(director.getId()))
                .verifyComplete();
        assertThat(director.getBranchId()).isNull();
        verify(staffRepo, never()).save(any());
    }

    @Test
    @DisplayName("the replaced branch manager loses his attachment")
    void previousManagerIsDetached() {
        StaffMemberEntity previous = member("BRANCH_MANAGER", branch.getId());
        branch.setManagerId(previous.getId());
        StaffMemberEntity incoming = member("BRANCH_MANAGER", null);

        StepVerifier.create(service.assign(tenantId, branch.getId(), incoming.getId()))
                .expectNextCount(1)
                .verifyComplete();
        assertThat(previous.getBranchId()).isNull();
        assertThat(incoming.getBranchId()).isEqualTo(branch.getId());
    }

    @Test
    @DisplayName("other roles cannot manage a branch")
    void otherRolesRejected() {
        StaffMemberEntity dispatcher = member("DISPATCHER", null);

        StepVerifier.create(service.assign(tenantId, branch.getId(), dispatcher.getId()))
                .expectErrorMatches(e -> e instanceof TntValidationException v
                        && "BRANCH_MANAGER_ROLE_INVALID".equals(v.getErrorCode()))
                .verify();
    }

    private AgencyBranchEntity branch(String name) {
        return AgencyBranchEntity.builder()
                .id(UUID.randomUUID()).tenantId(tenantId).agencyId(agencyId)
                .name(name).code(name.toUpperCase()).status("OPEN").build();
    }

    private StaffMemberEntity member(String role, UUID branchId) {
        StaffMemberEntity m = new StaffMemberEntity();
        m.setId(UUID.randomUUID());
        m.setTenantId(tenantId);
        m.setAgencyId(agencyId);
        m.setBranchId(branchId);
        m.setFullName("Membre " + role);
        m.setRole(role);
        m.setStatus("ACTIVE");
        when(staffRepo.findByIdAndTenantId(m.getId(), tenantId)).thenReturn(Mono.just(m));
        return m;
    }
}
