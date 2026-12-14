package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.common.exception.TntValidationException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

/** A validation failure of the common core is a 422 (as documented), not the catch-all's 500. */
class GlobalExceptionHandlerValidationTest {

    @Test
    void tntValidationExceptionIs422() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/v1/deliveries/x/proofs"));
        StepVerifier.create(new GlobalExceptionHandler()
                        .handleTntValidation(new TntValidationException("Proof fileId is required"), exchange))
                .assertNext(r -> assertThat(r.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY))
                .verifyComplete();
    }
}
