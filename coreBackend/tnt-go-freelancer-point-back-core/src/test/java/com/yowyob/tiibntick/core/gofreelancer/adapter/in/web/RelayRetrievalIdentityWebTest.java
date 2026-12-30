package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility;
import com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.RelayDepositUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

/** Handing a parcel over at the counter is a relay operation: a verified identity is asked when the administrator says so (D-262). */
@DisplayName("Relay retrieval — verified identity")
class RelayRetrievalIdentityWebTest {

    private final UUID user = UUID.randomUUID(), tenant = UUID.randomUUID(), deposit = UUID.randomUUID();
    private final RelayDepositUseCase useCase = mock(RelayDepositUseCase.class);
    private final RelayPointAccessGuard guard = mock(RelayPointAccessGuard.class);
    private final IAccountEligibility eligibility = mock(IAccountEligibility.class);

    @Test
    void anUnverifiedOperatorCannotHandTheParcelOver() {
        when(eligibility.requireIdentity(user, tenant, IdentityScope.RELAY_OPS))
                .thenReturn(Mono.error(new IdentityRequiredException(IdentityScope.RELAY_OPS)));
        var controller = new RelayDepositController(useCase, guard);
        controller.setEligibility(eligibility);
        TntSecurityContext ctx = TntSecurityContext.builder().userId(user).tenantId(tenant).build();
        var web = WebTestClient.bindToController(controller).controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new GofpDeliveryControllerOwnershipTest.FixedContextResolver(ctx)))
                .build();

        web.patch().uri("/api/relay-deposits/{id}/retrieve?otpCode=123456", deposit).exchange()
                .expectStatus().isForbidden()
                .expectBody().jsonPath("$.code").isEqualTo("IDENTITY_REQUIRED");

        verify(useCase, never()).findById(any());
        verify(useCase, never()).markAsRetrieved(any(), any());
    }
}
