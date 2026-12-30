package com.yowyob.tiibntick.core.roles.application.service;

import com.yowyob.tiibntick.core.roles.application.port.out.ReactivePermissionResolver;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;

/** IDF-009: a grant written {@code resource:action#ORGANIZATION:<id>} holds for the caller's organization only. */
class OrganizationScopedPermissionTest {

    private final TntPermissionEvaluator evaluator =
            new TntPermissionEvaluator(mock(ReactivePermissionResolver.class), new TntRoleDefinitionRegistry());

    private Mono<Boolean> check(UUID callerOrg, UUID grantedOrg) {
        var auth = new UsernamePasswordAuthenticationToken("user", "n/a", List.of(
                new SimpleGrantedAuthority("ORG_" + callerOrg),
                new SimpleGrantedAuthority("accounting:read#ORGANIZATION:" + grantedOrg)));
        return evaluator.canFromCurrentContext("accounting", "read")
                .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(new SecurityContextImpl(auth))));
    }

    @Test
    @DisplayName("the grant of the caller's organization is accepted")
    void ownOrganization() {
        UUID org = UUID.randomUUID();
        StepVerifier.create(check(org, org)).expectNext(true).verifyComplete();
    }

    @Test
    @DisplayName("the grant of another organization is refused")
    void otherOrganization() {
        StepVerifier.create(check(UUID.randomUUID(), UUID.randomUUID())).expectNext(false).verifyComplete();
    }
}
