package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class LinkBackExceptionHandlerTest {

    private final LinkBackExceptionHandler handler = new LinkBackExceptionHandler();

    @Test
    void unknownTrackingCodeMapsTo404WithoutLeakingTheCode() {
        StepVerifier.create(handler.handleDeliveryNotFound(new DeliveryNotFoundException("TNT-SECRET")))
                .assertNext(pd -> {
                    assertThat(pd.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
                    assertThat(pd.getDetail()).doesNotContain("TNT-SECRET");
                })
                .verifyComplete();
    }
}
