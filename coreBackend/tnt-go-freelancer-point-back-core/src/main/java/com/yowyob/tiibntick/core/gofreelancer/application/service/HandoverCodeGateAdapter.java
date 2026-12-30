package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.delivery.application.port.out.HandoverCodeGate;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Plugs the hand-over codes of the Go layer into the {@code /pickup} and {@code /complete} routes of delivery-core
 * (audit 2026-12-25, F4): a delivery cannot be certified there without the right code.
 */
@Component
@RequiredArgsConstructor
public class HandoverCodeGateAdapter implements HandoverCodeGate {

    private final DeliveryStatusApplicationService statuses;

    @Override
    public Mono<Void> require(UUID tenantId, UUID deliveryId, Step step, String code) {
        return statuses.requireHandoverCode(tenantId, deliveryId,
                step == Step.PICKUP ? HandoverStep.PICKUP : HandoverStep.DELIVERY, code);
    }
}
