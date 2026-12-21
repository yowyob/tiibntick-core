package com.yowyob.tiibntick.core.roles.adapter.out.permission;

import com.yowyob.tiibntick.core.roles.application.port.out.ReactivePermissionResolver;
import com.yowyob.tiibntick.core.roles.application.port.out.RoleRepository;
import com.yowyob.tiibntick.core.roles.application.port.out.UserRoleAssignmentRepository;
import com.yowyob.tiibntick.core.roles.application.service.TntRoleDefinitionRegistry;
import com.yowyob.tiibntick.core.roles.domain.model.Role;
import com.yowyob.tiibntick.core.roles.domain.model.UserRoleAssignment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves a user's effective permissions entirely from local data — no Kernel HTTP call.
 *
 * <p>Algorithm (swapping to {@link RemoteReactivePermissionResolver} later changes
 * nothing for callers):
 * <ol>
 *   <li>Look up the user's role assignments via {@link UserRoleAssignmentRepository}.</li>
 *   <li>For each assignment, resolve the {@link Role} via {@link RoleRepository} — first in the
 *       assignment's tenant, then in the platform tenant where the canonical roles are
 *       provisioned (the platform-tenant fallback only accepts a role whose code
 *       {@link TntRoleDefinitionRegistry} recognises as canonical: a custom role that merely
 *       happens to live under the platform tenant is not lent to other tenants) — and take its
 *       persisted permission set — this is the tenant-customized source of truth once roles
 *       are actually provisioned into this repository.</li>
 *   <li>If a role can't be found there yet (nothing has provisioned it locally), fall back to
 *       {@link TntRoleDefinitionRegistry}'s default permissions, matched by role code — this
 *       is the "Niveau 2" fallback: the 9 canonical TiiBnTick roles always resolve even before
 *       any persistence-backed provisioning exists.</li>
 *   <li>Permissions from AGENCY/ORGANIZATION-scoped assignments are suffixed
 *       ({@code "#AGENCY:<scopeId>"} / {@code "#ORGANIZATION:<scopeId>"}) per
 *       {@code TntPermissionEvaluator}'s matching semantics; SYSTEM/TENANT-scoped assignments
 *       are left unsuffixed (global within the resource).</li>
 * </ol>
 *
 * <p>Returns an empty set (deny-by-default) when no assignment or role can be resolved —
 * consistent with the rest of this codebase's fail-closed posture.
 *
 * @author MANFOUO Braun
 */
public class LocalReactivePermissionResolver implements ReactivePermissionResolver,
        com.yowyob.tiibntick.core.roles.application.port.out.IScopedRoleAssignmentsPort {

    private static final Logger log = LoggerFactory.getLogger(LocalReactivePermissionResolver.class);

    private final UserRoleAssignmentRepository assignmentRepository;
    private final RoleRepository roleRepository;
    private final TntRoleDefinitionRegistry registry;
    private final UUID platformTenantId;

    /**
     * @param platformTenantId tenant under which the canonical role definitions are provisioned
     *                       ({@code tnt.platform.tenant-id}). {@code TntRoleAssignmentService}
     *                       assigns those platform-tenant roles to users of <em>any</em> tenant, so
     *                       a role lookup that only searched the assignment's tenant resolved
     *                       every canonical assignment (e.g. FREELANCER) to zero permissions.
     */
    public LocalReactivePermissionResolver(
            UserRoleAssignmentRepository assignmentRepository,
            RoleRepository roleRepository,
            TntRoleDefinitionRegistry registry,
            UUID platformTenantId) {
        this.assignmentRepository = assignmentRepository;
        this.roleRepository = roleRepository;
        this.registry = registry;
        this.platformTenantId = platformTenantId;
    }

    @Override
    public Mono<Set<String>> resolvePermissions(UUID tenantId, UUID userId) {
        return assignmentRepository.findByTenantIdAndUserId(tenantId, userId)
                .flatMap(assignment -> resolveAssignment(tenantId, assignment))
                .collect(LinkedHashSet<String>::new, Set::addAll)
                .map(Set::copyOf)
                .doOnNext(perms -> log.debug(
                        "LOCAL resolution for tenant={} user={} -> {} permission(s)",
                        tenantId, userId, perms.size()));
    }

    /**
     * Decision D-176: the agency/organisation roles this resolver's own assignments prove, as canonical entries
     * ({@link com.yowyob.tiibntick.core.roles.domain.model.ScopedTokenRoles#provenBy}).
     */
    @Override
    public Flux<String> scopedRoleEntries(UUID tenantId, UUID userId) {
        return assignmentRepository.findByTenantIdAndUserId(tenantId, userId)
                .filter(a -> a.scopeType() == com.yowyob.tiibntick.core.roles.domain.model.RoleScopeType.AGENCY
                        || a.scopeType() == com.yowyob.tiibntick.core.roles.domain.model.RoleScopeType.ORGANIZATION)
                .concatMap(a -> roleOf(tenantId, a)
                        .flatMapIterable(role -> com.yowyob.tiibntick.core.roles.domain.model.ScopedTokenRoles
                                .provenBy(role.code(), a.scopeType(), a.scopeId())))
                .distinct();
    }

    private Mono<Role> roleOf(UUID tenantId, UserRoleAssignment assignment) {
        return roleRepository.findById(tenantId, assignment.roleId())
                .switchIfEmpty(Mono.defer(() -> platformTenantId == null || platformTenantId.equals(tenantId)
                        ? Mono.empty()
                        : roleRepository.findById(platformTenantId, assignment.roleId())
                                .filter(role -> isCanonical(role, tenantId))))
                .filter(role -> !com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant.TNT_ADMIN
                        .equalsIgnoreCase(role.code()));
    }

    private Flux<Set<String>> resolveAssignment(UUID tenantId, UserRoleAssignment assignment) {
        return roleRepository.findById(tenantId, assignment.roleId())
                // The role definition is unique and lives under the unique tenant (see TntRoleAssignmentService#assignRole).
                .switchIfEmpty(Mono.defer(() -> platformTenantId == null || platformTenantId.equals(tenantId)
                        ? Mono.empty()
                        : roleRepository.findById(platformTenantId, assignment.roleId())
                                .filter(role -> isCanonical(role, tenantId))))
                // Decision D-169: TNT_ADMIN lives in the platform-admin registry only; a former per-tenant
                // TNT_ADMIN assignment grants nothing any more (no migration, D-169).
                .filter(role -> !com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant.TNT_ADMIN
                        .equalsIgnoreCase(role.code()))
                .map(role -> scoped(permissionsOf(role), assignment))
                .switchIfEmpty(Mono.fromSupplier(() -> {
                    log.debug("No Role found locally for roleId={} — nothing to resolve without a role code.",
                            assignment.roleId());
                    return Set.<String>of();
                }))
                .flux();
    }

    /**
     * Only the canonical TiiBnTick roles are shared from the unique tenant with an assignment made under another
     * tenant (legacy data); any other role of the unique tenant stays private to it (deny-by-default).
     */
    private boolean isCanonical(Role role, UUID assignmentTenantId) {
        if (registry.isKnownRole(role.code())) return true;
        log.warn("Role {} ({}) exists only under the platform tenant and is not canonical — "
                        + "not resolved for an assignment in tenant {}",
                role.code(), role.id(), assignmentTenantId);
        return false;
    }

    /**
     * "Niveau 2" — unions the persisted {@link Role}'s permissions with the canonical
     * {@link TntRoleDefinitionRegistry} defaults for that role's code. This means a role
     * provisioned with a partial/customized permission set still grants at least the
     * baseline the corresponding {@code TntRole} enum constant defines, and a role whose
     * persisted permissions haven't caught up with a newly added canonical permission
     * still resolves correctly.
     */
    private Set<String> permissionsOf(Role role) {
        Set<String> result = new LinkedHashSet<>(role.permissions());
        registry.findByCode(role.code()).ifPresent(def -> result.addAll(def.defaultPermissions()));
        return result;
    }

    private Set<String> scoped(Set<String> basePermissions, UserRoleAssignment assignment) {
        String suffix = switch (assignment.scopeType()) {
            case SYSTEM, TENANT -> null;
            case AGENCY -> "#AGENCY:" + assignment.scopeId();
            case ORGANIZATION -> "#ORGANIZATION:" + assignment.scopeId();
        };
        if (suffix == null) {
            return basePermissions;
        }
        Set<String> result = new LinkedHashSet<>();
        for (String permission : basePermissions) {
            result.add("*".equals(permission) ? permission : permission + suffix);
        }
        return result;
    }
}
