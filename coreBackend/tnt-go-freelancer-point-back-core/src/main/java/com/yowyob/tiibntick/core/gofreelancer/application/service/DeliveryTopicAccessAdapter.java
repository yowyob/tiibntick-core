package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.realtime.application.port.out.IDeliveryTopicAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Who may follow a delivery on the real-time topics (audit 2026-12-25, F3): the parties of the delivery and staff, the
 * same rule as the reading of the delivery itself.
 */
@Component
@RequiredArgsConstructor
public class DeliveryTopicAccessAdapter implements IDeliveryTopicAccess {

    private final DeliveryStatusApplicationService deliveries;

    @Override
    public Mono<Boolean> mayFollow(TntSecurityContext ctx, String deliveryId) {
        UUID id;
        try {
            id = UUID.fromString(deliveryId);
        } catch (IllegalArgumentException notAnId) {
            return Mono.just(false);
        }
        return deliveries.assertCallerCanReadDelivery(id, ctx)
                .thenReturn(true)
                .onErrorResume(e -> e instanceof AccessDeniedException || e instanceof IllegalArgumentException,
                        e -> Mono.just(false));
    }
}
