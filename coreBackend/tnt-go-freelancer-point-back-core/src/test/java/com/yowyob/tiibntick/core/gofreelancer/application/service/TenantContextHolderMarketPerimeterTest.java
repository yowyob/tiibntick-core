package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** D-208: one market tenant for every Go-Freelancer read and write, whatever the tenant of the token. */
@DisplayName("Go-Freelancer market perimeter (D-208)")
class TenantContextHolderMarketPerimeterTest {

    private final ResolveCurrentUserUseCase users = mock(ResolveCurrentUserUseCase.class);
    private final UUID callerTenant = UUID.randomUUID();
    private TenantContextHolder holder;

    @BeforeEach
    void wire() {
        holder = new TenantContextHolder(users);
        when(users.resolveCurrentContextOrAnonymous()).thenReturn(Mono.just(new TntSecurityContext(UUID.randomUUID(),
                callerTenant, UUID.randomUUID(), null, null, "a@b.c", Set.of(), Set.of(), true, false, null)));
    }

    @Test
    @DisplayName("callers of two different tenants resolve the same market tenant")
    void everyCallerGetsTheMarketTenant() {
        StepVerifier.create(holder.currentTenantId()).expectNext(TenantContextHolder.marketTenant()).verifyComplete();
        when(users.resolveCurrentContextOrAnonymous()).thenReturn(Mono.just(new TntSecurityContext(UUID.randomUUID(),
                UUID.randomUUID(), null, null, null, null, Set.of(), Set.of(), true, false, null)));
        StepVerifier.create(holder.currentTenantId()).expectNext(TenantContextHolder.marketTenant()).verifyComplete();
    }

    @Test
    @DisplayName("an anonymous flow (Kafka, scheduler) is in the market tenant too")
    void anonymousFlowIsInTheMarket() {
        when(users.resolveCurrentContextOrAnonymous()).thenReturn(Mono.empty());
        StepVerifier.create(holder.currentTenantId()).expectNext(TenantContextHolder.marketTenant()).verifyComplete();
    }

    @Test
    @DisplayName("an explicit tenant override still wins (an announcement of an agency tenant is read where it lives)")
    void overrideWins() {
        UUID agency = UUID.randomUUID();
        StepVerifier.create(TenantContextHolder.underTenant(agency, holder.currentTenantId()))
                .expectNext(agency).verifyComplete();
    }

    @Test
    @DisplayName("the perimeter can be switched off: the caller's own tenant is used again")
    void rollbackSwitch() {
        holder.setMarketPerimeter(false);
        StepVerifier.create(holder.currentTenantId()).expectNext(callerTenant).verifyComplete();
    }
}
