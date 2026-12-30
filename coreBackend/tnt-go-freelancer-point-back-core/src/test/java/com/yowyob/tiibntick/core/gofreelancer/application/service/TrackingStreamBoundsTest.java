package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryTrackingDTO;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

@DisplayName("Live tracking streams are bounded (GOFPM-015)")
class TrackingStreamBoundsTest {

    private static DeliveryTrackingDTO at(DeliveryStatus status) {
        DeliveryTrackingDTO dto = new DeliveryTrackingDTO();
        dto.setStatus(status);
        return dto;
    }

    @Test
    @DisplayName("the stream ends on the update that closes the delivery")
    void endsWithTheDelivery() {
        StepVerifier.create(DeliveryApplicationService.bounded(Flux.just(at(DeliveryStatus.IN_TRANSIT), at(DeliveryStatus.DELIVERED), at(DeliveryStatus.IN_TRANSIT))))
                .expectNextCount(2).verifyComplete();
        StepVerifier.create(DeliveryApplicationService.bounded(Flux.just(at(DeliveryStatus.CANCELLED), at(DeliveryStatus.IN_TRANSIT))))
                .expectNextCount(1).verifyComplete();
    }

    @Test
    @DisplayName("a stream that never meets a final state still stops after its maximum life")
    void endsAfterItsMaximumLife() {
        StepVerifier.withVirtualTime(() -> DeliveryApplicationService.bounded(Flux.interval(Duration.ofSeconds(5)).map(i -> at(DeliveryStatus.IN_TRANSIT))))
                .thenAwait(DeliveryApplicationService.MAX_STREAM_LIFE.plusSeconds(1))
                .thenConsumeWhile(d -> true)
                .verifyComplete();
        assertThat(DeliveryApplicationService.MAX_STREAM_LIFE).isLessThanOrEqualTo(Duration.ofHours(1));
    }
}
