package com.yowyob.tiibntick.core.agency.staff.adapter.in.web;

import com.yowyob.tiibntick.common.api.ApiResponse;
import com.yowyob.tiibntick.core.agency.org.adapter.in.web.dto.AgencyBranchResponse;
import com.yowyob.tiibntick.core.agency.staff.application.service.BranchManagerAssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Tag(name = "Agency ERP Branches", description = "Branch manager designation")
@RestController
@RequiredArgsConstructor
public class BranchManagerController {

    private final BranchManagerAssignmentService assignments;

    @PatchMapping("/api/v1/tenants/{tenantId}/agency-registry/branches/{branchId}/manager")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Designate the branch manager (BRANCH_MANAGER: one branch only; AGENCY_MANAGER: no extra role)")
    public Mono<ApiResponse<AgencyBranchResponse>> assign(
            @PathVariable UUID tenantId,
            @PathVariable UUID branchId,
            @RequestParam UUID managerId) {
        return assignments.assign(tenantId, branchId, managerId).map(ApiResponse::success);
    }

    @DeleteMapping("/api/v1/tenants/{tenantId}/agency-registry/branches/{branchId}/manager")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Remove the branch manager")
    public Mono<ApiResponse<AgencyBranchResponse>> clear(
            @PathVariable UUID tenantId,
            @PathVariable UUID branchId) {
        return assignments.clear(tenantId, branchId).map(ApiResponse::success);
    }
}
