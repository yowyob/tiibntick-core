package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.RelayDepositUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.RelayRetrievalException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * D-190 — error contract of {@code PATCH /api/relay-deposits/{id}/retrieve}: 422 for a missing or wrong code only,
 * 404, 409, 403, 500 with a generic message — never one empty 400 for everything.
 */
@DisplayName("D-190 — PATCH /api/relay-deposits/{id}/retrieve error contract")
class RelayRetrieveErrorContractWebTest {

    private final UUID depositId = UUID.randomUUID();
    private final UUID hubId = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final RelayDepositUseCase deposits = mock(RelayDepositUseCase.class, inv -> inv.getMethod().isDefault() ? inv.callRealMethod() : org.mockito.Mockito.RETURNS_DEFAULTS.answer(inv));
    private final RelayPointAccessGuard guard = mock(RelayPointAccessGuard.class);

    private WebTestClient client() {
        TntSecurityContext ctx = TntSecurityContext.builder().userId(owner).build();
        RelayDeposit deposit = new RelayDeposit();
        deposit.setId(depositId);
        deposit.setRelayPointId(hubId);
        when(deposits.findById(depositId)).thenReturn(Mono.just(deposit));
        when(guard.requireOnPoint(eq(hubId), any(), any())).thenReturn(Mono.just(new GofpRelayPoint()));
        return WebTestClient.bindToController(new RelayDepositController(deposits, guard))
                .controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(
                        new GofpDeliveryControllerOwnershipTest.FixedContextResolver(ctx)))
                .build();
    }

    private WebTestClient.ResponseSpec retrieve(String query) {
        WebTestClient c = client();
        return c.patch().uri("/api/relay-deposits/" + depositId + "/retrieve" + query).exchange();
    }

    @Test
    void ok_200() {
        RelayDeposit retrieved = new RelayDeposit();
        retrieved.setId(depositId);
        when(deposits.markAsRetrieved(depositId, "123456")).thenReturn(Mono.just(retrieved));
        retrieve("?otpCode=123456").expectStatus().isOk();
    }

    @Test
    void theCodeInTheBodyIsUsedAndPreferredOverTheDeprecatedQueryParameter() {
        RelayDeposit retrieved = new RelayDeposit();
        retrieved.setId(depositId);
        when(deposits.markAsRetrieved(depositId, "654321")).thenReturn(Mono.just(retrieved));
        client().patch().uri("/api/relay-deposits/" + depositId + "/retrieve?otpCode=111111")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"otpCode\":\"654321\"}").exchange().expectStatus().isOk();
        org.mockito.Mockito.verify(deposits).markAsRetrieved(depositId, "654321");
        org.mockito.Mockito.verify(deposits, org.mockito.Mockito.never()).markAsRetrieved(depositId, "111111");
    }

    @Test
    void wrongCode_422_PICKUP_CODE_INVALID() {
        when(deposits.markAsRetrieved(depositId, "000000")).thenReturn(Mono.error(
                RelayRetrievalException.invalidCode("Code OTP incorrect pour le retrait.")));
        retrieve("?otpCode=000000").expectStatus().isEqualTo(422)
                .expectBody().jsonPath("$.code").isEqualTo("PICKUP_CODE_INVALID")
                .jsonPath("$.message").isEqualTo("Code OTP incorrect pour le retrait.");
    }

    @Test
    void missingCode_422_notABindingError() {
        when(deposits.markAsRetrieved(eq(depositId), isNull())).thenReturn(Mono.error(
                RelayRetrievalException.invalidCode("Un code OTP est requis pour récupérer le colis.")));
        retrieve("").expectStatus().isEqualTo(422)
                .expectBody().jsonPath("$.code").isEqualTo("PICKUP_CODE_INVALID");
    }

    @Test
    void unknownDeposit_404() {
        WebTestClient c = client();
        UUID unknown = UUID.randomUUID();
        when(deposits.findById(unknown)).thenReturn(Mono.empty());
        c.patch().uri("/api/relay-deposits/" + unknown + "/retrieve?otpCode=123456").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("RELAY_DEPOSIT_NOT_FOUND");
    }

    @Test
    void deliveryNotFound_404() {
        when(deposits.markAsRetrieved(depositId, "123456")).thenReturn(Mono.error(RelayRetrievalException.notFound(
                RelayRetrievalException.DELIVERY_NOT_FOUND, "Livraison introuvable", null)));
        retrieve("?otpCode=123456").expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("DELIVERY_NOT_FOUND");
    }

    @Test
    void alreadyRetrieved_409() {
        when(deposits.markAsRetrieved(depositId, "123456")).thenReturn(Mono.error(RelayRetrievalException.conflict(
                RelayRetrievalException.ALREADY_RETRIEVED, "Ce colis a déjà été retiré.", null)));
        retrieve("?otpCode=123456").expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("ALREADY_RETRIEVED");
    }

    @Test
    void accessDenied_403() {
        WebTestClient c = client();
        when(guard.requireOnPoint(eq(hubId), any(), any())).thenReturn(Mono.error(new AccessDeniedException("no")));
        c.patch().uri("/api/relay-deposits/" + depositId + "/retrieve?otpCode=123456").exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void internalFailure_500_genericMessage_neverAWrongCode() {
        when(deposits.markAsRetrieved(depositId, "123456")).thenReturn(Mono.error(
                RelayRetrievalException.failed(new RuntimeException("connection refused to db-host:5432"))));
        retrieve("?otpCode=123456").expectStatus().isEqualTo(500)
                .expectBody().jsonPath("$.code").isEqualTo("RELAY_RETRIEVAL_FAILED")
                .jsonPath("$.message").isEqualTo("Le retrait n'a pas pu être enregistré. Réessayez plus tard.");
    }
}
