package com.yowyob.tiibntick.core.roles.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.roles.application.port.in.AssignTntRoleUseCase;
import com.yowyob.tiibntick.core.roles.application.port.out.IPermissionChangeNotifier;
import com.yowyob.tiibntick.core.roles.application.port.in.TntRoleAssignmentResult;
import com.yowyob.tiibntick.core.roles.application.port.out.RoleRepository;
import com.yowyob.tiibntick.core.roles.application.port.out.RoleSyncOutboxRepository;
import com.yowyob.tiibntick.core.roles.application.port.out.UserRoleAssignmentRepository;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import com.yowyob.tiibntick.core.roles.domain.model.RoleScopeType;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncAggregateType;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOperation;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOutboxEntry;
import com.yowyob.tiibntick.core.roles.domain.model.TntRole;
import com.yowyob.tiibntick.core.roles.domain.model.UserRoleAssignment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import com.yowyob.tiibntick.core.roles.application.port.out.ITntRoleAssignmentPort;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Implements {@link AssignTntRoleUseCase} by writing the assignment to the local RBAC
 * store and enqueueing a {@code RoleSyncOutboxEntry} for asynchronous replay to the Kernel —
 * this service no longer calls the Kernel directly (Chantier D · Audit n°6 · S5: local RBAC
 * persistence). A separately built sync worker drains the outbox and performs the actual
 * Kernel HTTP call.
 *
 * <p>SYSTEM-scoped roles (only {@code TNT_ADMIN} today) are always assigned within
 * TiiBnTick's platform tenant ({@code tnt.platform.tenant-id}) regardless of the
 * caller-supplied {@code tenantId}/{@code scopeId} — this is what makes the resulting
 * {@code ROLE_TNT_ADMIN} authority meaningful once
 * {@code TntSecurityConfig#tntJwtAuthenticationConverter} checks the JWT's {@code tid}
 * claim against that same tenant.
 *
 * @author MANFOUO Braun
 */
public class TntRoleAssignmentService implements AssignTntRoleUseCase {

    private static final Logger log = LoggerFactory.getLogger(TntRoleAssignmentService.class);

    private final RoleRepository roleRepository;
    private final UserRoleAssignmentRepository assignmentRepository;
    private final RoleSyncOutboxRepository outboxRepository;
    private final TransactionalOperator transactionalOperator;
    private final ObjectMapper objectMapper;
    private final UUID platformTenantId;
    private final IPermissionChangeNotifier permissionChangeNotifier;
    /** Optional: when present, a grant is also pushed to the Kernel right away with the caller's bearer. */
    private final ITntRoleAssignmentPort kernelAssignmentPort;
    private final TntRoleDefinitionRegistry definitionRegistry;

    public TntRoleAssignmentService(RoleRepository roleRepository,
                                     UserRoleAssignmentRepository assignmentRepository,
                                     RoleSyncOutboxRepository outboxRepository,
                                     TransactionalOperator transactionalOperator,
                                     ObjectMapper objectMapper,
                                     UUID platformTenantId,
                                     IPermissionChangeNotifier permissionChangeNotifier) {
        this(roleRepository, assignmentRepository, outboxRepository, transactionalOperator, objectMapper,
                platformTenantId, permissionChangeNotifier, null, null);
    }

    public TntRoleAssignmentService(RoleRepository roleRepository,
                                     UserRoleAssignmentRepository assignmentRepository,
                                     RoleSyncOutboxRepository outboxRepository,
                                     TransactionalOperator transactionalOperator,
                                     ObjectMapper objectMapper,
                                     UUID platformTenantId,
                                     IPermissionChangeNotifier permissionChangeNotifier,
                                     ITntRoleAssignmentPort kernelAssignmentPort,
                                     TntRoleDefinitionRegistry definitionRegistry) {
        this.kernelAssignmentPort = kernelAssignmentPort;
        this.definitionRegistry = definitionRegistry;
        this.roleRepository = roleRepository;
        this.assignmentRepository = assignmentRepository;
        this.outboxRepository = outboxRepository;
        this.transactionalOperator = transactionalOperator;
        this.objectMapper = objectMapper;
        this.platformTenantId = platformTenantId;
        this.permissionChangeNotifier = permissionChangeNotifier;
    }

    /**
     * Decision D-171: TNT_ADMIN is no longer a per-tenant assignment. It goes to the registry of platform
     * administrators, which holds it whatever the tenant of the login (D-159) and never writes the Kernel (D-170).
     */
    private com.yowyob.tiibntick.core.roles.application.port.in.ManagePlatformAdminsUseCase platformAdmins;

    public void setPlatformAdmins(com.yowyob.tiibntick.core.roles.application.port.in.ManagePlatformAdminsUseCase admins) {
        this.platformAdmins = admins;
    }

    @Override
    public Mono<TntRoleAssignmentResult> assignRole(UUID tenantId, UUID targetUserId, String roleCode, UUID scopeId) {
        if (!TntRole.isKnownRole(roleCode)) {
            return Mono.error(TntRoleException.unknownRole(roleCode));
        }
        TntRole role = TntRole.fromCode(roleCode);
        if (role == TntRole.TNT_ADMIN) {
            if (platformAdmins == null) {
                return Mono.error(new IllegalStateException("The platform admin registry is not wired"));
            }
            return PlatformAdminCallers.current(platformAdmins)
                    .switchIfEmpty(Mono.error(new org.springframework.web.server.ResponseStatusException(
                            org.springframework.http.HttpStatus.UNAUTHORIZED, "Authentication required")))
                    .flatMap(caller -> platformAdmins.grant(caller, targetUserId))
                    .map(g -> new TntRoleAssignmentResult(g.id(), g.userId(), role.code(),
                            RoleScopeType.SYSTEM.name(), platformTenantId));
        }
        RoleScopeType scopeType = role.scopeType();

        UUID resolvedScopeId = scopeType == RoleScopeType.SYSTEM ? platformTenantId : scopeId;
        if (resolvedScopeId == null) {
            return Mono.error(TntRoleException.missingScopeId(role.code(), scopeType.name()));
        }

        // D-212/D-213: every account and every space sit in the unique tenant, so an assignment without a tenant
        // (no aggregate to take it from) goes to the unique tenant; the isolation between spaces is the scope
        // (organisation / agency id), never the tenant.
        UUID resolvedTenantId = scopeType == RoleScopeType.SYSTEM || tenantId == null ? platformTenantId : tenantId;

        // The role definition is unique (D-213): declared once under the unique tenant — same invariant as
        // TntRoleInitializationService, which is the only writer of these rows.
        return roleRepository.findByTenantId(platformTenantId)
                .filter(localRole -> localRole.code().equalsIgnoreCase(role.code()))
                .next()
                .switchIfEmpty(Mono.error(TntRoleException.roleNotSeeded(role.code())))
                .flatMap(localRole -> existingAssignment(resolvedTenantId, targetUserId, localRole.id(), scopeType, resolvedScopeId)
                        // Heal a grant that exists locally but never reached the Kernel (the outbox
                        // worker has no bearer): push it now that a caller identity is available.
                        .flatMap(existing -> assignmentRepository.findKernelAssignmentId(resolvedTenantId, existing.id())
                                .hasElement()
                                .flatMap(synced -> synced ? Mono.just(existing)
                                        : pushToKernelNow(existing, null, role, scopeType, resolvedTenantId, resolvedScopeId)))
                        .map(existing -> new TntRoleAssignmentResult(
                                existing.id(), targetUserId, role.code(), scopeType.name(), resolvedScopeId))
                        .switchIfEmpty(Mono.defer(() -> saveAssignmentAndEnqueue(
                                resolvedTenantId, targetUserId, localRole.id(), role, scopeType, resolvedScopeId))));
    }

    /**
     * Lot C-20 — assigning a role the user already holds (same tenant, user, role, scope:
     * the columns of the table's unique constraint) is a no-op returning the existing
     * assignment, with no new Kernel outbox entry. Before, the INSERT hit the unique
     * constraint; a caller that swallowed the error inside its own transaction (e.g.
     * {@code FreelancerService.createFreelancerProfile} on an existing profile) then failed
     * at commit with "The database returned ROLLBACK" → HTTP 500 for every returning freelancer.
     */
    private Mono<UserRoleAssignment> existingAssignment(UUID tenantId, UUID userId, UUID roleId,
            RoleScopeType scopeType, UUID scopeId) {
        return assignmentRepository.findByTenantIdAndUserId(tenantId, userId)
                .filter(a -> roleId.equals(a.roleId())
                        && scopeType == a.scopeType()
                        && java.util.Objects.equals(scopeId, a.scopeId()))
                .next();
    }

    private Mono<TntRoleAssignmentResult> saveAssignmentAndEnqueue(UUID resolvedTenantId, UUID targetUserId, UUID localRoleId,
            TntRole role, RoleScopeType scopeType, UUID resolvedScopeId) {
        UserRoleAssignment assignment = UserRoleAssignment.assign(resolvedTenantId, targetUserId, localRoleId, scopeType, resolvedScopeId);

        String payload = RoleSyncPayloads.toJson(objectMapper,
                new RoleSyncPayloads.AssignRolePayload(targetUserId, role.code(), scopeType.name(), resolvedScopeId));
        RoleSyncOutboxEntry outboxEntry = RoleSyncOutboxEntry.pending(
                RoleSyncOperation.ASSIGN_ROLE, RoleSyncAggregateType.ASSIGNMENT, assignment.id(), resolvedTenantId, payload);

        return assignmentRepository.save(assignment)
                .flatMap(saved -> outboxRepository.save(outboxEntry).thenReturn(saved))
                .as(transactionalOperator::transactional)
                .doOnSuccess(saved -> permissionChangeNotifier.notifyChanged(resolvedTenantId, targetUserId))
                .flatMap(saved -> pushToKernelNow(saved, outboxEntry, role, scopeType, resolvedTenantId, resolvedScopeId))
                .map(saved -> new TntRoleAssignmentResult(
                        saved.id(), targetUserId, role.code(), scopeType.name(), resolvedScopeId));
    }

    /**
     * Pushes the grant to the Kernel immediately, with the bearer of the request that triggered
     * it. The outbox worker runs on a scheduler thread with no security context, so the Kernel
     * call it makes carries no {@code Authorization} header and is rejected: relying on the
     * outbox alone left every self-service grant (a new client or freelancer profile) unsynced,
     * and the user's JWT never carried the role.
     *
     * <p>Best-effort and never fatal: when there is no caller identity, no Kernel port, or the
     * Kernel refuses, the local assignment and its PENDING outbox entry stay as they are.
     */
    private Mono<UserRoleAssignment> pushToKernelNow(UserRoleAssignment saved, RoleSyncOutboxEntry outboxEntry,
            TntRole role, RoleScopeType scopeType, UUID tenantId, UUID scopeId) {
        if (kernelAssignmentPort == null || definitionRegistry == null) {
            return Mono.just(saved);
        }
        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(auth -> auth != null && auth.isAuthenticated()
                        && !(auth instanceof AnonymousAuthenticationToken))
                .flatMap(auth -> definitionRegistry.findByCode(role.code())
                        .map(definition -> kernelAssignmentPort
                                .assignRoleInCallerTenant(saved.userId(), definition, scopeType.name(), scopeId))
                        .orElse(Mono.empty()))
                .flatMap(kernelAssignmentId -> assignmentRepository
                        .markKernelAssignmentId(tenantId, saved.id(), kernelAssignmentId)
                        .then(outboxEntry == null ? Mono.<RoleSyncOutboxEntry>empty()
                                : outboxRepository.save(outboxEntry.asProcessing().asProvisioned(kernelAssignmentId)))
                        .doOnSuccess(v -> log.info("Role {} granted to user {} in the Kernel (assignment {})",
                                role.code(), saved.userId(), kernelAssignmentId)))
                .onErrorResume(error -> {
                    log.warn("Immediate Kernel grant of {} to {} failed — left to the outbox worker: {}",
                            role.code(), saved.userId(), error.getMessage());
                    return Mono.empty();
                })
                .thenReturn(saved);
    }
}
