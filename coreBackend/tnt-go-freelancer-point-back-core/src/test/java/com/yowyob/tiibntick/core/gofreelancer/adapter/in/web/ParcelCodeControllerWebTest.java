package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility;
import com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.ParcelCodeService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.ParcelCodeService.CodeKind;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

@DisplayName("Parcel codes — web (D-270)")
class ParcelCodeControllerWebTest {

    private final UUID user = UUID.randomUUID(), tenant = UUID.randomUUID(), parcel = UUID.randomUUID(),
            courier = UUID.randomUUID(), message = UUID.randomUUID(), relay = UUID.randomUUID();
    private final ParcelCodeService codes = mock(ParcelCodeService.class);
    private final IAccountEligibility eligibility = mock(IAccountEligibility.class);

    private WebTestClient web() {
        var controller = new ParcelCodeController(codes, mock(com.yowyob.tiibntick.core.gofreelancer.application.service.CourierSearchService.class));
        controller.setEligibility(eligibility);
        TntSecurityContext ctx = TntSecurityContext.builder().userId(user).tenantId(tenant).build();
        return WebTestClient.bindToController(controller)
                .controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new GofpDeliveryControllerOwnershipTest.FixedContextResolver(ctx)))
                .build();
    }

    @Test
    @DisplayName("sending a pickup code asks the service for the caller's account and answers with the message id")
    void sendsThePickupCode() {
        UUID id = UUID.randomUUID();
        when(codes.send(eq(parcel), eq(user), any(), eq(CodeKind.PICKUP), any(), any(), eq(true)))
                .thenReturn(Mono.just(new ParcelCodeService.Sent(id, UUID.randomUUID(), courier, CodeKind.PICKUP)));

        web().post().uri("/api/v1/parcel-codes/{p}/send", parcel)
                .bodyValue("{\"kind\":\"PICKUP\",\"toUserId\":\"" + courier + "\",\"remoteAcknowledged\":true}")
                .header("Content-Type", "application/json").exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.messageId").isEqualTo(id.toString());

        verify(eligibility, never()).requireIdentity(any(), any(), any());
    }

    @Test
    @DisplayName("a deposit or exit code sent by a counter needs a verified identity when the administrator asks for it")
    void counterNeedsAVerifiedIdentity() {
        when(eligibility.requireIdentity(user, tenant, IdentityScope.RELAY_OPS))
                .thenReturn(Mono.error(new IdentityRequiredException(IdentityScope.RELAY_OPS)));

        web().post().uri("/api/v1/parcel-codes/{p}/send", parcel)
                .bodyValue("{\"kind\":\"DEPOSIT\",\"toUserId\":\"" + courier + "\",\"fromRelayPointId\":\"" + relay
                        + "\",\"remoteAcknowledged\":true}")
                .header("Content-Type", "application/json").exchange()
                .expectStatus().isForbidden().expectBody().jsonPath("$.code").isEqualTo("IDENTITY_REQUIRED");

        verify(codes, never()).send(any(), any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    @DisplayName("a refusal keeps its stable code in the body; a request without a kind is a 400")
    void refusalsKeepTheirCode() {
        when(codes.send(any(), any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyBoolean()))
                .thenReturn(Mono.error(new CodedStatusException(HttpStatus.FORBIDDEN,
                        ParcelCodeService.DELIVERY_CODE_ONLY_FOR_RECIPIENT, "Le code de livraison n'est remis qu'au destinataire final")));

        web().post().uri("/api/v1/parcel-codes/{p}/send", parcel)
                .bodyValue("{\"kind\":\"DELIVERY\",\"toUserId\":\"" + courier + "\",\"remoteAcknowledged\":true}")
                .header("Content-Type", "application/json").exchange()
                .expectStatus().isForbidden().expectBody().jsonPath("$.code").isEqualTo("DELIVERY_CODE_ONLY_FOR_RECIPIENT");
        web().post().uri("/api/v1/parcel-codes/{p}/send", parcel).bodyValue("{\"remoteAcknowledged\":true}")
                .header("Content-Type", "application/json").exchange().expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("revealing is never cached and a forward goes through the service with the caller's account")
    void revealIsNeverCached() {
        when(codes.reveal(message, user)).thenReturn(Mono.just(
                new ParcelCodeService.Revealed(message, parcel, CodeKind.DELIVERY, ParcelCodeService.OPEN, "730154")));
        when(codes.forward(eq(message), eq(user), any(), eq(true))).thenReturn(Mono.just(
                new ParcelCodeService.Sent(UUID.randomUUID(), parcel, courier, CodeKind.DELIVERY)));

        web().get().uri("/api/v1/parcel-codes/messages/{m}", message).exchange()
                .expectStatus().isOk().expectHeader().valueMatches("Cache-Control", ".*no-store.*")
                .expectBody().jsonPath("$.code").isEqualTo("730154");
        web().post().uri("/api/v1/parcel-codes/messages/{m}/forward", message)
                .bodyValue("{\"toUserId\":\"" + courier + "\",\"remoteAcknowledged\":true}")
                .header("Content-Type", "application/json").exchange().expectStatus().isOk();
    }
}
