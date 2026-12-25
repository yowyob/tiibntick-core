package com.yowyob.tiibntick.bootstrap.config;

import com.yowyob.tiibntick.common.exception.TntConflictException;
import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.common.exception.TntUnauthorizedException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;

class TntGlobalExceptionHandlerUpstreamTest {

    private final TntGlobalExceptionHandler handler = new TntGlobalExceptionHandler();

    @Test
    void aKernelRefusalIsABadGateway_neverForwardedAsAnAuthenticationFailure() {
        var kernel403 = WebClientResponseException.create(403, "Forbidden", HttpHeaders.EMPTY,
                "{\"errorCode\":\"CLIENT_APPLICATION_SERVICE_NOT_ALLOWED\"}".getBytes(StandardCharsets.UTF_8), null);
        StepVerifier.create(handler.handleKernelResponse(kernel403)).assertNext(pd -> {
            assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY.value());
            assertThat(pd.getDetail()).contains("403").contains("CLIENT_APPLICATION_SERVICE_NOT_ALLOWED");
            assertThat(pd.getProperties()).containsEntry("upstreamStatus", 403);
        }).verifyComplete();
    }

    @Test
    void aLongKernelBodyIsTruncated() {
        var kernel500 = WebClientResponseException.create(500, "Server Error", HttpHeaders.EMPTY,
                "x".repeat(5000).getBytes(StandardCharsets.UTF_8), null);
        StepVerifier.create(handler.handleKernelResponse(kernel500))
                .assertNext(pd -> assertThat(pd.getDetail().length()).isLessThan(400)).verifyComplete();
    }

    @Test
    void aTimeoutIsAGatewayTimeoutAndAnOpenCircuitIsServiceUnavailable() {
        StepVerifier.create(handler.handleKernelTimeout(new TimeoutException("5s")))
                .assertNext(pd -> assertThat(pd.getStatus()).isEqualTo(504)).verifyComplete();
        var open = CallNotPermittedException.createCallNotPermittedException(CircuitBreaker.ofDefaults("t"));
        StepVerifier.create(handler.handleKernelCircuitOpen(open))
                .assertNext(pd -> assertThat(pd.getStatus()).isEqualTo(503)).verifyComplete();
    }

    @Test
    void domainExceptionsCarryTheirHttpStatusAndDetailInsteadOfFallingThroughAs500() {
        StepVerifier.create(handler.handleTntConflict(
                        new TntConflictException("BRANCH_CODE_TAKEN", "Une antenne utilise déjà ce code.")))
                .assertNext(pd -> {
                    assertThat(pd.getStatus()).isEqualTo(409);
                    assertThat(pd.getDetail()).isEqualTo("Une antenne utilise déjà ce code.");
                    assertThat(pd.getProperties()).containsEntry("errorCode", "BRANCH_CODE_TAKEN");
                }).verifyComplete();

        StepVerifier.create(handler.handleTntValidation(
                        new TntValidationException("KERNEL_AGENCY_REQUIRED", "Choisissez l'agence Kernel.", null)))
                .assertNext(pd -> {
                    assertThat(pd.getStatus()).isEqualTo(422);
                    assertThat(pd.getDetail()).isEqualTo("Choisissez l'agence Kernel.");
                }).verifyComplete();

        StepVerifier.create(handler.handleTntNotFound(
                        new TntNotFoundException("BRANCH_NOT_FOUND", "Introuvable")))
                .assertNext(pd -> assertThat(pd.getStatus()).isEqualTo(404)).verifyComplete();

        StepVerifier.create(handler.handleTntUnauthorized(
                        new TntUnauthorizedException("FORBIDDEN", "Accès refusé")))
                .assertNext(pd -> assertThat(pd.getStatus()).isEqualTo(403)).verifyComplete();
    }
}
