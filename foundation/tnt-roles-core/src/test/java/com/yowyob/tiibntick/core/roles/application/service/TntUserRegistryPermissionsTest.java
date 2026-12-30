package com.yowyob.tiibntick.core.roles.application.service;

import com.yowyob.tiibntick.core.roles.application.port.out.ReactivePermissionResolver;
import com.yowyob.tiibntick.core.roles.domain.model.TntPermission;
import com.yowyob.tiibntick.core.roles.domain.model.TntRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** The person-registry permissions (D-257 to D-263) belong to the platform administrator only, through the REAL role registry. */
class TntUserRegistryPermissionsTest {

    private final TntPermissionEvaluator evaluator =
            new TntPermissionEvaluator(mock(ReactivePermissionResolver.class), new TntRoleDefinitionRegistry());

    private Mono<Boolean> check(TntRole role, String resource, String action) {
        var auth = new UsernamePasswordAuthenticationToken(
                "user", "n/a", List.of(new SimpleGrantedAuthority("ROLE_" + role.code())));
        return evaluator.canFromCurrentContext(resource, action)
                .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(new SecurityContextImpl(auth))));
    }

    @Test
    void theConstants() {
        assertThat(TntPermission.USER_READ).isEqualTo("user:read");
        assertThat(TntPermission.USER_SANCTION).isEqualTo("user:sanction");
        assertThat(TntPermission.USER_KYC_VALIDATE).isEqualTo("user-kyc:validate");
    }

    @Test
    void adminHoldsThemAll() {
        StepVerifier.create(check(TntRole.TNT_ADMIN, "user", "read")).expectNext(true).verifyComplete();
        StepVerifier.create(check(TntRole.TNT_ADMIN, "user", "sanction")).expectNext(true).verifyComplete();
        StepVerifier.create(check(TntRole.TNT_ADMIN, "user-kyc", "validate")).expectNext(true).verifyComplete();
    }

    @ParameterizedTest(name = "{0} holds none of them")
    @EnumSource(value = TntRole.class, names = "TNT_ADMIN", mode = EnumSource.Mode.EXCLUDE)
    void noOtherRoleHoldsThem(TntRole role) {
        assertThat(role.defaultPermissions()).doesNotContain(TntPermission.USER_READ, TntPermission.USER_SANCTION,
                TntPermission.USER_KYC_VALIDATE);
        StepVerifier.create(check(role, "user", "sanction")).expectNext(false).verifyComplete();
        StepVerifier.create(check(role, "user", "read")).expectNext(false).verifyComplete();
        StepVerifier.create(check(role, "user-kyc", "validate")).expectNext(false).verifyComplete();
    }
}
