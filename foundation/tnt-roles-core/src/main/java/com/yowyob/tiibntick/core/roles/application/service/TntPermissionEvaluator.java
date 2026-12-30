package com.yowyob.tiibntick.core.roles.application.service;

import com.yowyob.tiibntick.common.security.PermissionMatcher;
import com.yowyob.tiibntick.core.roles.application.port.in.CheckPermissionUseCase;
import com.yowyob.tiibntick.core.roles.application.port.out.ReactivePermissionResolver;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import com.yowyob.tiibntick.core.roles.domain.model.TntPermissionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Core application service implementing the TiiBnTick RBAC DSL.
 *
 * <p>Implements {@link CheckPermissionUseCase} by delegating to the Kernel's
 * {@link ReactivePermissionResolver} (which uses the Kernel's {@code RolesPermissionResolver}
 * backed by {@code RoleRepository + UserRoleAssignmentRepository + ReactivePermissionCache}).
 *
 * <p>Adds TiiBnTick-specific permission matching semantics on top of the raw
 * permission strings returned by the Kernel resolver:
 * <ul>
 *   <li>Exact match: {@code "mission:create"}</li>
 *   <li>Resource wildcard: {@code "mission:*"} grants any action on mission</li>
 *   <li>Global wildcard: {@code "*"} grants everything (TNT_ADMIN)</li>
 *   <li>Scoped exact: {@code "mission:create#AGENCY:<agencyId>"}</li>
 *   <li>Scoped wildcard: {@code "mission:*#AGENCY:<agencyId>"}</li>
 * </ul>
 *
 * <p>Also provides direct resolution from the current Spring Security reactive context,
 * reading the JWT-derived authorities (set by {@code TntSecurityConfig.tntJwtAuthenticationConverter})
 * without an additional DB call when the JWT already carries the permissions (hot path).
 *
 * @author MANFOUO Braun
 */
public class TntPermissionEvaluator implements CheckPermissionUseCase {

    private static final Logger log = LoggerFactory.getLogger(TntPermissionEvaluator.class);

    private final ReactivePermissionResolver kernelPermissionResolver;
    private final TntRoleDefinitionRegistry registry;

    public TntPermissionEvaluator(
            ReactivePermissionResolver kernelPermissionResolver,
            TntRoleDefinitionRegistry registry) {
        this.kernelPermissionResolver = kernelPermissionResolver;
        this.registry = registry;
    }

    @Override
    public Mono<Boolean> can(TntPermissionContext ctx, String resource, String action) {
        return resolvePermissions(ctx)
                .map(permissions -> matches(permissions, resource, action, ctx.agencyId(), null));
    }

    @Override
    public Mono<Boolean> cannot(TntPermissionContext ctx, String resource, String action) {
        return can(ctx, resource, action).map(result -> !result);
    }

    @Override
    public Mono<Void> assertCan(TntPermissionContext ctx, String resource, String action) {
        return can(ctx, resource, action)
                .flatMap(allowed -> {
                    if (!allowed) {
                        log.debug("Permission denied: userId={} resource={} action={}", ctx.userId(), resource, action);
                        return Mono.error(TntRoleException.forbidden(resource, action));
                    }
                    return Mono.empty();
                });
    }

    @Override
    public Mono<Set<String>> resolvePermissions(TntPermissionContext ctx) {
        // The authorities of the CALLER answer for ctx.userId() only when it is the caller (audit IDF-018): asking
        // about someone else goes to the resolver, never to the caller's own permissions.
        return tryResolveFromCurrentAuthentication(ctx.userId())
                .switchIfEmpty(Mono.defer(
                        () -> kernelPermissionResolver.resolvePermissions(ctx.tenantId(), ctx.userId())
                ));
    }

    @Override
    public Mono<Boolean> hasRole(TntPermissionContext ctx, String roleCode) {
        if (!registry.isKnownRole(roleCode)) {
            return Mono.just(false);
        }
        return kernelPermissionResolver.resolvePermissions(ctx.tenantId(), ctx.userId())
                .map(permissions -> permissions.stream()
                        .anyMatch(p -> p.equals("ROLE_" + roleCode) || p.startsWith("ROLE_" + roleCode + "#")));
    }

    /**
     * Reactive convenience — resolves the current user's permissions from the HTTP security context.
     * Used by the AOP aspect and by services that need permission checks mid-chain.
     *
     * <p>Extracts directly from the JWT-derived authorities set by
     * {@code TntSecurityConfig.tntJwtAuthenticationConverter} (fast path — no DB call), then
     * expands any {@code ROLE_*} authorities to their constituent TiiBnTick permissions via
     * {@link TntRoleDefinitionRegistry}. This allows a user carrying {@code ROLE_TNT_ADMIN}
     * (synthesized from a Kernel {@code ROLE_OWNER} JWT) to pass permission checks without needing
     * explicit permission strings in the JWT.
     */
    public Mono<Boolean> canFromCurrentContext(String resource, String action) {
        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(Authentication::isAuthenticated)
                .flatMap(auth -> {
                    Set<String> rawAuthorities = auth.getAuthorities().stream()
                            .map(GrantedAuthority::getAuthority)
                            .collect(Collectors.toUnmodifiableSet());
                    Set<String> expanded = expandWithRolePermissions(rawAuthorities);
                    UUID agencyId = extractSyntheticUuid(rawAuthorities, "AGENCY_");
                    UUID organizationId = extractSyntheticUuid(rawAuthorities, "ORG_");

                    if (matches(expanded, resource, action, agencyId, organizationId)) {
                        return Mono.just(true);
                    }

                    // JWT fast-path denied — fall back to DB-backed resolver for users
                    // whose roles are stored in tnt_user_role_assignments rather than
                    // embedded in the JWT (e.g. local dev admin accounts, E2E test users).
                    UUID tenantId = extractSyntheticUuid(rawAuthorities, "TENANT_");
                    if (tenantId == null) return Mono.just(false);
                    String principalName = auth.getName();
                    try {
                        UUID userId = UUID.fromString(principalName);
                        return kernelPermissionResolver.resolvePermissions(tenantId, userId)
                                .map(dbPerms -> matches(dbPerms, resource, action, agencyId, organizationId))
                                .onErrorResume(e -> {
                                    // a failing store is a refusal, but never a silent one (audit IDF-018)
                                    log.warn("Permission store unreadable for user {} ({}:{}) — refused: {}",
                                            userId, resource, action, e.toString());
                                    return Mono.just(false);
                                });
                    } catch (IllegalArgumentException e) {
                        return Mono.just(false);
                    }
                })
                .defaultIfEmpty(false);
    }

    private static UUID extractSyntheticUuid(Set<String> authorities, String prefix) {
        return authorities.stream()
                .filter(a -> a.startsWith(prefix))
                .findFirst()
                .map(a -> {
                    try {
                        return UUID.fromString(a.substring(prefix.length()));
                    } catch (IllegalArgumentException e) {
                        return null;
                    }
                })
                .orElse(null);
    }

    /**
     * Expands a set of Spring Security authorities by adding the TiiBnTick permissions
     * carried by any {@code ROLE_<code>} authority found in the set.
     * Unknown role codes (e.g. Kernel-only roles like {@code ROLE_OWNER}) are silently ignored.
     */
    private Set<String> expandWithRolePermissions(Set<String> authorities) {
        Set<String> expanded = new HashSet<>(authorities);
        for (String authority : authorities) {
            if (!authority.startsWith("ROLE_")) continue;
            // Strip scope suffix (e.g. ROLE_OWNER#TENANT → OWNER)
            String code = authority.substring(5); // remove "ROLE_"
            int hashIdx = code.indexOf('#');
            if (hashIdx >= 0) code = code.substring(0, hashIdx);
            // Decision D-162: TNT_ADMIN is only trusted as the exact authority the Core's JWT converter adds from
            // the owner rule or the registry; a scoped "ROLE_TNT_ADMIN#…" can only come from a Kernel claim.
            if (hashIdx >= 0 && com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant.TNT_ADMIN
                    .equalsIgnoreCase(code)) continue;
            registry.findByCode(code).ifPresent(def ->
                    expanded.addAll(def.defaultPermissions()));
        }
        return expanded;
    }

    /**
     * Reactive assertion using the current HTTP security context.
     * Preferred in controllers and AOP aspects.
     */
    public Mono<Void> assertCanFromCurrentContext(String resource, String action) {
        return canFromCurrentContext(resource, action)
                .flatMap(allowed -> {
                    if (!allowed) {
                        return Mono.error(TntRoleException.forbidden(resource, action));
                    }
                    return Mono.<Void>empty();
                });
    }

    /**
     * Attempts to resolve permissions from the current Spring Security reactive context.
     * Returns empty if no authenticated context is present (callers should then fall back to DB).
     */
    private Mono<Set<String>> tryResolveFromCurrentAuthentication(UUID requestedUserId) {
        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(Authentication::isAuthenticated)
                .filter(auth -> requestedUserId == null || requestedUserId.toString().equals(auth.getName()))
                .map(auth -> auth.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toUnmodifiableSet()))
                .filter(permissions -> !permissions.isEmpty());
    }

    /**
     * Core permission matching logic with TiiBnTick scope-suffix semantics.
     *
     * <p>Delegates the base exact/{@code resource:*}/{@code *} match to the shared
     * {@link PermissionMatcher} (also used by {@code tnt-platform-gateway-core}'s
     * platform-client scopes) — this method only adds the {@code #SCOPE}-suffix
     * (agency/system/tenant) semantics specific to human/JWT-carrying user RBAC.
     */
    private boolean matches(Set<String> permissions, String resource, String action, UUID agencyId,
                            UUID organizationId) {
        for (String perm : permissions) {
            String base = perm.contains("#") ? perm.substring(0, perm.indexOf('#')) : perm;
            if (PermissionMatcher.matchesBase(base, resource, action)) {
                if (!perm.contains("#")) {
                    return true;
                }
                if (agencyId != null && perm.contains("#AGENCY:" + agencyId)) {
                    return true;
                }
                // organization-scoped grants (the database resolver writes them): valid for the organization of the
                // caller's token only (audit 2026-12-25, IDF-009)
                if (organizationId != null && (perm.contains("#ORGANIZATION:" + organizationId)
                        || perm.contains("#ORG:" + organizationId))) {
                    return true;
                }
                if (perm.contains("#SYSTEM") || perm.contains("#TENANT")) {
                    return true;
                }
            }
        }
        return false;
    }
}
