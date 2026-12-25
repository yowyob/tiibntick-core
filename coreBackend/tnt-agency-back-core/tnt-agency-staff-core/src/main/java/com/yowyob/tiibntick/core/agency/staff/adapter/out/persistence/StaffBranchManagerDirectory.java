package com.yowyob.tiibntick.core.agency.staff.adapter.out.persistence;

import com.yowyob.tiibntick.core.agency.org.application.port.BranchManagerDirectory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StaffBranchManagerDirectory implements BranchManagerDirectory {

    private final StaffMemberR2dbcRepository staffRepo;

    @Override
    public Mono<ManagerSummary> find(UUID tenantId, UUID staffMemberId) {
        return staffRepo.findByIdAndTenantId(staffMemberId, tenantId)
                .map(m -> new ManagerSummary(m.getId(), m.getFullName(), m.getEmail(), m.getPhone(), m.getRole()));
    }
}
