package com.yowyob.tiibntick.core.roles.application.service;

import com.yowyob.tiibntick.core.roles.application.port.out.ReactivePermissionResolver;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import com.yowyob.tiibntick.core.roles.domain.model.TntPermission;
import com.yowyob.tiibntick.core.roles.domain.model.TntPermissionContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TntPermissionEvaluatorTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final UUID AGENCY_ID = UUID.randomUUID();

    @Mock
    private ReactivePermissionResolver permissionResolver;

    private TntPermissionEvaluator evaluator;

    @BeforeEach
    void setUp() {
        evaluator = new TntPermissionEvaluator(permissionResolver, new TntRoleDefinitionRegistry());
    }

    // ─── can() / cannot() ────────────────────────────────────────

    @Test
    void can_withExactPermission_shouldReturnTrue() {
        when(permissionResolver.resolvePermissions(any(), any()))
                .thenReturn(Mono.just(Set.of("mission:create")));

        TntPermissionContext ctx = TntPermissionContext.of(USER_ID, TENANT_ID);

        StepVerifier.create(evaluator.can(ctx, "mission", "create"))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void can_withWildcardActionPermission_shouldReturnTrue() {
        when(permissionResolver.resolvePermissions(any(), any()))
                .thenReturn(Mono.just(Set.of("mission:*")));

        TntPermissionContext ctx = TntPermissionContext.of(USER_ID, TENANT_ID);

        StepVerifier.create(evaluator.can(ctx, "mission", "assign"))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void can_withGlobalWildcard_shouldGrantEverything() {
        when(permissionResolver.resolvePermissions(any(), any()))
                .thenReturn(Mono.just(Set.of(TntPermission.ALL)));

        TntPermissionContext ctx = TntPermissionContext.of(USER_ID, TENANT_ID);

        StepVerifier.create(evaluator.can(ctx, "billing", "write"))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void can_withScopedPermissionAndMatchingAgency_shouldReturnTrue() {
        String scopedPerm = "mission:create#AGENCY:" + AGENCY_ID;
        when(permissionResolver.resolvePermissions(any(), any()))
                .thenReturn(Mono.just(Set.of(scopedPerm)));

        TntPermissionContext ctx = TntPermissionContext.of(USER_ID, TENANT_ID, AGENCY_ID);

        StepVerifier.create(evaluator.can(ctx, "mission", "create"))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void can_withScopedPermissionAndDifferentAgency_shouldReturnFalse() {
        UUID differentAgency = UUID.randomUUID();
        String scopedPerm = "mission:create#AGENCY:" + differentAgency;
        when(permissionResolver.resolvePermissions(any(), any()))
                .thenReturn(Mono.just(Set.of(scopedPerm)));

        TntPermissionContext ctx = TntPermissionContext.of(USER_ID, TENANT_ID, AGENCY_ID);

        StepVerifier.create(evaluator.can(ctx, "mission", "create"))
                .expectNext(false)
                .verifyComplete();
    }

    @Test
    void can_withTenantScopedPermission_shouldReturnTrue() {
        String tenantPerm = "mission:create#TENANT";
        when(permissionResolver.resolvePermissions(any(), any()))
                .thenReturn(Mono.just(Set.of(tenantPerm)));

        TntPermissionContext ctx = TntPermissionContext.of(USER_ID, TENANT_ID);

        StepVerifier.create(evaluator.can(ctx, "mission", "create"))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void can_withNoMatchingPermission_shouldReturnFalse() {
        when(permissionResolver.resolvePermissions(any(), any()))
                .thenReturn(Mono.just(Set.of("delivery:read")));

        TntPermissionContext ctx = TntPermissionContext.of(USER_ID, TENANT_ID);

        StepVerifier.create(evaluator.can(ctx, "mission", "create"))
                .expectNext(false)
                .verifyComplete();
    }

    @Test
    void cannot_invertsCanResult() {
        when(permissionResolver.resolvePermissions(any(), any()))
                .thenReturn(Mono.just(Set.of("delivery:read")));

        TntPermissionContext ctx = TntPermissionContext.of(USER_ID, TENANT_ID);

        StepVerifier.create(evaluator.cannot(ctx, "mission", "create"))
                .expectNext(true)
                .verifyComplete();
    }

    // ─── assertCan() ─────────────────────────────────────────────

    @Test
    void assertCan_withPermission_shouldCompleteEmpty() {
        when(permissionResolver.resolvePermissions(any(), any()))
                .thenReturn(Mono.just(Set.of(TntPermission.BILLING_WRITE)));

        TntPermissionContext ctx = TntPermissionContext.of(USER_ID, TENANT_ID);

        StepVerifier.create(evaluator.assertCan(ctx, "billing", "write"))
                .verifyComplete();
    }

    @Test
    void assertCan_withoutPermission_shouldEmitForbiddenError() {
        when(permissionResolver.resolvePermissions(any(), any()))
                .thenReturn(Mono.just(Set.of(TntPermission.BILLING_READ)));

        TntPermissionContext ctx = TntPermissionContext.of(USER_ID, TENANT_ID);

        StepVerifier.create(evaluator.assertCan(ctx, "billing", "write"))
                .expectErrorSatisfies(err -> {
                    assertThat(err).isInstanceOf(TntRoleException.class);
                    assertThat(((TntRoleException) err).getCode()).isEqualTo("ROLE_FORBIDDEN");
                })
                .verify();
    }

    // ─── canFromCurrentContext() ──────────────────────────────────

    @Test
    void canFromCurrentContext_withPermissionInSecurityContext_shouldReturnTrue() {
        var auth = new UsernamePasswordAuthenticationToken(
                "user", "pass",
                List.of(new SimpleGrantedAuthority(TntPermission.REPORT_EXPORT))
        );
        var secCtx = Mono.just(new SecurityContextImpl(auth));

        StepVerifier.create(
                evaluator.canFromCurrentContext("report", "export")
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(secCtx))
        )
        .expectNext(true)
        .verifyComplete();
    }

    @Test
    void canFromCurrentContext_withoutPermission_shouldReturnFalse() {
        var auth = new UsernamePasswordAuthenticationToken(
                "user", "pass",
                List.of(new SimpleGrantedAuthority(TntPermission.BILLING_READ))
        );
        var secCtx = Mono.just(new SecurityContextImpl(auth));

        StepVerifier.create(
                evaluator.canFromCurrentContext("billing", "write")
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(secCtx))
        )
        .expectNext(false)
        .verifyComplete();
    }

    @Test
    void canFromCurrentContext_withNoSecurityContext_shouldReturnFalse() {
        StepVerifier.create(evaluator.canFromCurrentContext("mission", "create"))
                .expectNext(false)
                .verifyComplete();
    }

    @Test
    void assertCanFromCurrentContext_withPermission_shouldCompleteEmpty() {
        var auth = new UsernamePasswordAuthenticationToken(
                "user", "pass",
                List.of(new SimpleGrantedAuthority("mission:create"))
        );
        var secCtx = Mono.just(new SecurityContextImpl(auth));

        StepVerifier.create(
                evaluator.assertCanFromCurrentContext("mission", "create")
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(secCtx))
        )
        .verifyComplete();
    }

    @Test
    void assertCanFromCurrentContext_withoutPermission_shouldEmitForbidden() {
        var auth = new UsernamePasswordAuthenticationToken(
                "user", "pass", List.of()
        );
        var secCtx = Mono.just(new SecurityContextImpl(auth));

        StepVerifier.create(
                evaluator.assertCanFromCurrentContext("admin", "roles")
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(secCtx))
        )
        .expectError(TntRoleException.class)
        .verify();
    }

    // ─── canFromCurrentContext() — DB fallback path ───────────────────────────

    @Test
    void canFromCurrentContext_jwtHasPermission_dbResolverNotCalled() {
        // JWT fast-path grants — resolver must NOT be called (performance invariant)
        var auth = new UsernamePasswordAuthenticationToken(
                USER_ID.toString(), "pass",
                List.of(new SimpleGrantedAuthority(TntPermission.REPORT_EXPORT),
                        new SimpleGrantedAuthority("TENANT_" + TENANT_ID))
        );
        var secCtx = Mono.just(new SecurityContextImpl(auth));

        StepVerifier.create(
                evaluator.canFromCurrentContext("report", "export")
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(secCtx))
        )
        .expectNext(true)
        .verifyComplete();

        verify(permissionResolver, never()).resolvePermissions(any(), any());
    }

    @Test
    void canFromCurrentContext_jwtMissingPermission_dbAssignmentPresent_returnsTrue() {
        // JWT has no matching permission → fall back to DB; DB grants it
        var auth = new UsernamePasswordAuthenticationToken(
                USER_ID.toString(), "pass",
                List.of(new SimpleGrantedAuthority("TENANT_" + TENANT_ID))
        );
        var secCtx = Mono.just(new SecurityContextImpl(auth));

        when(permissionResolver.resolvePermissions(eq(TENANT_ID), eq(USER_ID)))
                .thenReturn(Mono.just(Set.of("gofp-admin:manage")));

        StepVerifier.create(
                evaluator.canFromCurrentContext("gofp-admin", "manage")
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(secCtx))
        )
        .expectNext(true)
        .verifyComplete();
    }

    @Test
    void canFromCurrentContext_jwtMissingPermission_noDbAssignment_returnsFalse() {
        // JWT has no matching permission → fall back to DB; DB returns empty set
        var auth = new UsernamePasswordAuthenticationToken(
                USER_ID.toString(), "pass",
                List.of(new SimpleGrantedAuthority("TENANT_" + TENANT_ID))
        );
        var secCtx = Mono.just(new SecurityContextImpl(auth));

        when(permissionResolver.resolvePermissions(eq(TENANT_ID), eq(USER_ID)))
                .thenReturn(Mono.just(Set.of()));

        StepVerifier.create(
                evaluator.canFromCurrentContext("gofp-admin", "manage")
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(secCtx))
        )
        .expectNext(false)
        .verifyComplete();
    }

    @Test
    void canFromCurrentContext_noTenantAuthority_returnsFalseWithoutDbCall() {
        // No TENANT_ authority → guard fires, DB must not be touched
        var auth = new UsernamePasswordAuthenticationToken(
                USER_ID.toString(), "pass",
                List.of(new SimpleGrantedAuthority("SOME_OTHER_AUTHORITY"))
        );
        var secCtx = Mono.just(new SecurityContextImpl(auth));

        StepVerifier.create(
                evaluator.canFromCurrentContext("gofp-admin", "manage")
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(secCtx))
        )
        .expectNext(false)
        .verifyComplete();

        verify(permissionResolver, never()).resolvePermissions(any(), any());
    }

    @Test
    void canFromCurrentContext_principalNameNotUuid_returnsFalseWithoutException() {
        // auth.getName() is not a valid UUID → IllegalArgumentException caught internally
        var auth = new UsernamePasswordAuthenticationToken(
                "not-a-uuid", "pass",
                List.of(new SimpleGrantedAuthority("TENANT_" + TENANT_ID))
        );
        var secCtx = Mono.just(new SecurityContextImpl(auth));

        StepVerifier.create(
                evaluator.canFromCurrentContext("gofp-admin", "manage")
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(secCtx))
        )
        .expectNext(false)
        .verifyComplete();

        verify(permissionResolver, never()).resolvePermissions(any(), any());
    }

    @Test
    void canFromCurrentContext_dbResolverError_returnsFalseNotException() {
        // DB resolver throws → onErrorReturn(false); no 500 propagated to caller
        var auth = new UsernamePasswordAuthenticationToken(
                USER_ID.toString(), "pass",
                List.of(new SimpleGrantedAuthority("TENANT_" + TENANT_ID))
        );
        var secCtx = Mono.just(new SecurityContextImpl(auth));

        when(permissionResolver.resolvePermissions(eq(TENANT_ID), eq(USER_ID)))
                .thenReturn(Mono.error(new RuntimeException("DB unavailable")));

        StepVerifier.create(
                evaluator.canFromCurrentContext("gofp-admin", "manage")
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(secCtx))
        )
        .expectNext(false)
        .verifyComplete();
    }

    // ─── IDF-018 ─────────────────────────────────────────────────

    @Test
    void resolvePermissions_forAnotherUser_neverAnswersWithTheCallersAuthorities() {
        UUID other = UUID.randomUUID();
        when(permissionResolver.resolvePermissions(TENANT_ID, other)).thenReturn(Mono.just(Set.of("mission:read")));
        var callerAdmin = new UsernamePasswordAuthenticationToken(USER_ID.toString(), "n/a",
                List.of(new SimpleGrantedAuthority("*")));

        StepVerifier.create(evaluator.can(TntPermissionContext.of(other, TENANT_ID), "billing", "write")
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(callerAdmin)))
                .expectNext(false)
                .verifyComplete();
        verify(permissionResolver).resolvePermissions(TENANT_ID, other);
    }

    @Test
    void resolvePermissions_forTheCaller_stillUsesTheTokenAuthoritiesWithoutAStoreRead() {
        var caller = new UsernamePasswordAuthenticationToken(USER_ID.toString(), "n/a",
                List.of(new SimpleGrantedAuthority("mission:create")));

        StepVerifier.create(evaluator.can(TntPermissionContext.of(USER_ID, TENANT_ID), "mission", "create")
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(caller)))
                .expectNext(true)
                .verifyComplete();
        verify(permissionResolver, never()).resolvePermissions(any(), any());
    }

    @Test
    void canFromCurrentContext_aFailingStoreIsARefusal() {
        when(permissionResolver.resolvePermissions(TENANT_ID, USER_ID)).thenReturn(Mono.error(new IllegalStateException("db down")));
        var caller = new UsernamePasswordAuthenticationToken(USER_ID.toString(), "n/a",
                List.of(new SimpleGrantedAuthority("TENANT_" + TENANT_ID)));

        StepVerifier.create(evaluator.canFromCurrentContext("mission", "create")
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(caller)))
                .expectNext(false)
                .verifyComplete();
    }
}
