package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketListingUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageProviderReviewUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketListingResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The real permission aspect and role registry (the mechanism {@code @RequirePermission} uses app-wide, D-179) around
 * the real controller: the administrator's own session is accepted, any other authenticated person — a client, a
 * provider — is refused before the use case runs. Proves the guard behaves, not only that the annotation is present.
 */
@SpringJUnitConfig(classes = AdminMarketControllerMethodSecurityTest.TestConfig.class)
class AdminMarketControllerMethodSecurityTest {

    @Configuration
    static class TestConfig {
        @Bean
        IManageMarketListingUseCase listings() {
            return mock(IManageMarketListingUseCase.class);
        }

        @Bean
        AdminMarketModerationController moderation(IManageMarketListingUseCase listings) {
            var factory = new org.springframework.aop.aspectj.annotation.AspectJProxyFactory(
                    new AdminMarketModerationController(listings, mock(IManageProviderReviewUseCase.class)));
            factory.setProxyTargetClass(true);
            factory.addAspect(new com.yowyob.tiibntick.core.roles.adapter.in.web.TntPermissionAspect(
                    new com.yowyob.tiibntick.core.roles.application.service.TntPermissionEvaluator(
                            mock(com.yowyob.tiibntick.core.roles.application.port.out.ReactivePermissionResolver.class),
                            new com.yowyob.tiibntick.core.roles.application.service.TntRoleDefinitionRegistry())));
            return factory.getProxy();
        }
    }

    @Autowired
    private AdminMarketModerationController controller;
    @Autowired
    private IManageMarketListingUseCase listings;

    @org.junit.jupiter.api.BeforeEach
    void resetTheSharedMock() {
        org.mockito.Mockito.reset(listings);
    }

    private static TntUserIdentity identity() {
        TntUserIdentity id = mock(TntUserIdentity.class);
        when(id.userId()).thenReturn(UUID.randomUUID());
        when(id.tenantId()).thenReturn(UUID.randomUUID());
        return id;
    }

    private static Flux<MarketListingResponse> asRole(Flux<MarketListingResponse> call, String role) {
        return call.contextWrite(ReactiveSecurityContextHolder.withAuthentication(
                new UsernamePasswordAuthenticationToken("u", "n/a", AuthorityUtils.createAuthorityList(role))));
    }

    @Test
    void aClientIsRefusedBeforeTheUseCaseRuns() {
        StepVerifier.create(asRole(controller.pendingListings(null, identity()), "ROLE_CLIENT"))
                .expectError(TntRoleException.class).verify();
        org.mockito.Mockito.verifyNoInteractions(listings);
    }

    @Test
    void anAnonymousCallerIsRefused() {
        StepVerifier.create(controller.pendingListings(null, identity()))
                .expectError(TntRoleException.class).verify();
    }

    @Test
    void theAdministratorSessionReachesTheUseCase() {
        when(listings.getListingsPendingModeration(any())).thenReturn(Flux.empty());
        StepVerifier.create(asRole(controller.pendingListings(null, identity()), "ROLE_TNT_ADMIN")).verifyComplete();
        verify(listings).getListingsPendingModeration(any());
    }
}
