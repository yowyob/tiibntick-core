package com.yowyob.tiibntick.core.agency.staff.application.service;

import com.yowyob.tiibntick.common.exception.TntConflictException;
import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.org.adapter.in.web.dto.AgencyBranchResponse;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyBranchR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyBranchEntity;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyBranchService;
import com.yowyob.tiibntick.core.agency.staff.adapter.out.persistence.StaffMemberR2dbcRepository;
import com.yowyob.tiibntick.core.agency.staff.adapter.out.persistence.entity.StaffMemberEntity;
import com.yowyob.tiibntick.core.agency.staff.domain.vo.StaffRole;
import com.yowyob.tiibntick.core.agency.staff.domain.vo.StaffStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Branch manager designation. Keeps {@code agency_branches.manager_id} and the manager's
 * {@code staff_members.branch_id} (which the branch portal login resolves) in step:
 * <ul>
 *   <li>a {@code BRANCH_MANAGER} manages exactly one branch and is attached to it;</li>
 *   <li>an {@code AGENCY_MANAGER} may be designated on any branch, keeps his agency-wide attachment
 *       and receives no additional role.</li>
 * </ul>
 * No Kernel role is granted here: the member's role was provisioned when the account was created.
 */
@Service
@RequiredArgsConstructor
public class BranchManagerAssignmentService {

    private static final String BRANCH_CLOSED = "CLOSED";
    private static final String BRANCH_PERMANENTLY_CLOSED = "PERMANENTLY_CLOSED";

    private final AgencyBranchR2dbcRepository branchRepo;
    private final StaffMemberR2dbcRepository staffRepo;
    private final AgencyBranchService branchService;

    @Transactional
    public Mono<AgencyBranchResponse> assign(UUID tenantId, UUID branchId, UUID staffMemberId) {
        return requireBranch(tenantId, branchId)
                .flatMap(branch -> requireEligibleMember(tenantId, branch, staffMemberId)
                        .flatMap(member -> ensureNotManagingAnotherBranch(member, branch)
                                .then(detachPreviousManager(branch, member.getId()))
                                .then(Mono.defer(() -> attachIfBranchManager(member, branch)))
                                .then(Mono.defer(() -> {
                                    branch.setManagerId(member.getId());
                                    branch.setUpdatedAt(Instant.now());
                                    return branchRepo.save(branch);
                                }))))
                .flatMap(branchService::toResponse);
    }

    @Transactional
    public Mono<AgencyBranchResponse> clear(UUID tenantId, UUID branchId) {
        return requireBranch(tenantId, branchId)
                .flatMap(branch -> detachPreviousManager(branch, null)
                        .then(Mono.defer(() -> {
                            branch.setManagerId(null);
                            branch.setUpdatedAt(Instant.now());
                            return branchRepo.save(branch);
                        })))
                .flatMap(branchService::toResponse);
    }

    /**
     * Re-aligns branches after a staff profile change: a {@code BRANCH_MANAGER} moved to another branch
     * becomes its manager; a member who is no longer eligible is removed from the branches he managed.
     */
    @Transactional
    public Mono<Void> syncAfterStaffUpdate(StaffMemberEntity member, UUID previousBranchId) {
        StaffRole role = parseRole(member.getRole());
        if (role == StaffRole.BRANCH_MANAGER) {
            if (member.getBranchId() == null || Objects.equals(member.getBranchId(), previousBranchId)) {
                return Mono.empty();
            }
            UUID target = member.getBranchId();
            return releaseBranchesManagedBy(member, target)
                    .then(Mono.defer(() -> assign(member.getTenantId(), target, member.getId())))
                    .then();
        }
        if (role == StaffRole.AGENCY_MANAGER) {
            return Mono.empty();
        }
        return releaseBranchesManagedBy(member, null);
    }

    /** Fails before any account is provisioned when a new branch manager targets a closed or unknown branch. */
    public Mono<Void> checkAssignable(UUID tenantId, UUID branchId) {
        return requireBranch(tenantId, branchId).then();
    }

    private Mono<Void> releaseBranchesManagedBy(StaffMemberEntity member, UUID exceptBranchId) {
        return branchRepo.findByManagerIdAndTenantId(member.getId(), member.getTenantId())
                .filter(branch -> !branch.getId().equals(exceptBranchId))
                .concatMap(branch -> {
                    branch.setManagerId(null);
                    branch.setUpdatedAt(Instant.now());
                    return branchRepo.save(branch);
                })
                .then();
    }

    private Mono<AgencyBranchEntity> requireBranch(UUID tenantId, UUID branchId) {
        return branchRepo.findByIdAndTenantId(branchId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "BRANCH_NOT_FOUND", "Antenne introuvable.")))
                .flatMap(branch -> {
                    String status = branch.getStatus();
                    if (BRANCH_CLOSED.equalsIgnoreCase(status) || BRANCH_PERMANENTLY_CLOSED.equalsIgnoreCase(status)) {
                        return Mono.error(new TntValidationException(
                                "BRANCH_CLOSED",
                                "Cette antenne est fermée : impossible de modifier son responsable.",
                                null));
                    }
                    return Mono.just(branch);
                });
    }

    private Mono<StaffMemberEntity> requireEligibleMember(UUID tenantId, AgencyBranchEntity branch, UUID staffMemberId) {
        return staffRepo.findByIdAndTenantId(staffMemberId, tenantId)
                .filter(m -> Objects.equals(m.getAgencyId(), branch.getAgencyId()))
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "STAFF_NOT_FOUND", "Ce membre du personnel n'existe pas dans cette agence.")))
                .flatMap(member -> {
                    if (!StaffStatus.ACTIVE.name().equalsIgnoreCase(member.getStatus())) {
                        return Mono.error(new TntValidationException(
                                "STAFF_NOT_ACTIVE",
                                member.getFullName() + " est suspendu(e) : réactivez le compte avant de l'assigner.",
                                null));
                    }
                    StaffRole role = parseRole(member.getRole());
                    if (role != StaffRole.BRANCH_MANAGER && role != StaffRole.AGENCY_MANAGER) {
                        return Mono.error(new TntValidationException(
                                "BRANCH_MANAGER_ROLE_INVALID",
                                "Seul un responsable d'antenne ou le directeur d'agence peut diriger une antenne.",
                                null));
                    }
                    return Mono.just(member);
                });
    }

    private Mono<Void> ensureNotManagingAnotherBranch(StaffMemberEntity member, AgencyBranchEntity branch) {
        if (parseRole(member.getRole()) != StaffRole.BRANCH_MANAGER) {
            return Mono.empty();
        }
        return branchRepo.findByManagerIdAndTenantId(member.getId(), member.getTenantId())
                .filter(other -> !other.getId().equals(branch.getId()))
                .next()
                .flatMap(other -> Mono.error(new TntConflictException(
                        "BRANCH_MANAGER_ALREADY_ASSIGNED",
                        member.getFullName() + " dirige déjà l'antenne « " + other.getName()
                                + " ». Retirez-le de cette antenne avant de l'assigner ici.")));
    }

    /** The outgoing branch manager loses his attachment so he no longer opens this branch's portal. */
    private Mono<Void> detachPreviousManager(AgencyBranchEntity branch, UUID incomingId) {
        UUID previousId = branch.getManagerId();
        if (previousId == null || previousId.equals(incomingId)) {
            return Mono.empty();
        }
        return staffRepo.findByIdAndTenantId(previousId, branch.getTenantId())
                .filter(previous -> parseRole(previous.getRole()) == StaffRole.BRANCH_MANAGER
                        && branch.getId().equals(previous.getBranchId()))
                .flatMap(previous -> {
                    previous.setBranchId(null);
                    previous.setUpdatedAt(Instant.now());
                    return staffRepo.save(previous);
                })
                .then();
    }

    private Mono<Void> attachIfBranchManager(StaffMemberEntity member, AgencyBranchEntity branch) {
        if (parseRole(member.getRole()) != StaffRole.BRANCH_MANAGER
                || branch.getId().equals(member.getBranchId())) {
            return Mono.empty();
        }
        member.setBranchId(branch.getId());
        member.setUpdatedAt(Instant.now());
        return staffRepo.save(member).then();
    }

    private static StaffRole parseRole(String role) {
        if (role == null) {
            return null;
        }
        try {
            return StaffRole.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
