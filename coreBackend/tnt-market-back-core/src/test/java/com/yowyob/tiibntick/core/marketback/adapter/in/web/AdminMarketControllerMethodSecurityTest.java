package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketListingUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageProviderReviewUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketListingResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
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
 * Real method security (the mechanism {@code TntSecurityConfig} enables app-wide) around the real controller: the
 * administrator's own session is accepted, any other authenticated person — a client, a provider — is refused before
 * the use case runs. Proves the guard behaves, not only that the annotation is present.
 */
@SpringJUnitConfig(classes = AdminMarketControllerMethodSecurityTest.TestConfig.class)
class AdminMarketControllerMethodSecurityTest {

    @Configuration
    @EnableReactiveMethodSecurity
    static class TestConfig {
        @Bean
        IManageMarketListingUseCase listings() {
            return mock(IManageMarketListingUseCase.class);
        }

        @Bean
        AdminMarketModerationController moderation(IManageMarketListingUseCase listings) {
            return new AdminMarketModerationController(listings, mock(IManageProviderReviewUseCase.class));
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
                .expectError(AccessDeniedException.class).verify();
        org.mockito.Mockito.verifyNoInteractions(listings);
    }

    @Test
    void anAnonymousCallerIsRefused() {
        StepVerifier.create(controller.pendingListings(null, identity()))
                .expectErrorMatches(e -> e instanceof AccessDeniedException
                        || e instanceof org.springframework.security.authentication.AuthenticationCredentialsNotFoundException)
                .verify();
    }

    @Test
    void theAdministratorSessionReachesTheUseCase() {
        when(listings.getListingsPendingModeration(any())).thenReturn(Flux.empty());
        StepVerifier.create(asRole(controller.pendingListings(null, identity()), "ROLE_TNT_ADMIN")).verifyComplete();
        verify(listings).getListingsPendingModeration(any());
    }
}
