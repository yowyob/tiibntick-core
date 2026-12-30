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
import com.yowyob.tiibntick.core.gofreelancer.application.service.NeedInvitationService;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

/** Accepting a delivery asks for a verified identity when the administrator's switch is on (D-262 Q4). */
@DisplayName("Identity required to accept an invitation")
class IdentityRequiredToDeliverWebTest {

    private final UUID courier = UUID.randomUUID(), tenant = UUID.randomUUID(), invitation = UUID.randomUUID();
    private final NeedInvitationService invitations = mock(NeedInvitationService.class);
    private final IAccountEligibility eligibility = mock(IAccountEligibility.class);

    private WebTestClient web(boolean withEligibility) {
        var controller = new NeedInvitationController(invitations);
        if (withEligibility) {
            controller.setEligibility(eligibility);
        }
        TntSecurityContext ctx = TntSecurityContext.builder().userId(courier).tenantId(tenant).build();
        return WebTestClient.bindToController(controller)
                .controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new GofpDeliveryControllerOwnershipTest.FixedContextResolver(ctx)))
                .build();
    }

    @Test
    void anUnverifiedCourierIsRefusedWithTheCodeAndNothingIsAccepted() {
        when(eligibility.requireIdentity(courier, tenant, IdentityScope.DELIVERY))
                .thenReturn(Mono.error(new IdentityRequiredException(IdentityScope.DELIVERY)));

        web(true).post().uri("/api/v1/gofp/invitations/{id}/accept", invitation).exchange()
                .expectStatus().isForbidden()
                .expectBody().jsonPath("$.code").isEqualTo("IDENTITY_REQUIRED");

        verify(invitations, never()).accept(any(), any());
    }

    @Test
    void aVerifiedCourierAccepts() {
        when(eligibility.requireIdentity(courier, tenant, IdentityScope.DELIVERY)).thenReturn(Mono.empty());
        when(invitations.accept(invitation, courier)).thenReturn(Mono.empty());

        web(true).post().uri("/api/v1/gofp/invitations/{id}/accept", invitation).exchange().expectStatus().is2xxSuccessful();

        verify(invitations).accept(invitation, courier);
    }

    @Test
    void withoutTheEligibilityServiceNothingIsAsked() {
        when(invitations.accept(invitation, courier)).thenReturn(Mono.empty());

        web(false).post().uri("/api/v1/gofp/invitations/{id}/accept", invitation).exchange().expectStatus().is2xxSuccessful();
    }
}
