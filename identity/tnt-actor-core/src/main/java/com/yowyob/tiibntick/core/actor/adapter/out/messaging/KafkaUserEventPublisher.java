package com.yowyob.tiibntick.core.actor.adapter.out.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.kernel.event.application.port.in.PublishEventUseCase;
import com.yowyob.kernel.event.domain.model.DomainEventEnvelope;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.actor.application.port.out.IUserEventPublisher;
import com.yowyob.tiibntick.core.actor.domain.event.UserIdentityChangedEvent;
import com.yowyob.tiibntick.core.actor.domain.event.UserStandingChangedEvent;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Outbox-backed publisher of the {@code user} aggregate events: persisted with the change, relayed to Kafka with retry. */
@Component
public class KafkaUserEventPublisher implements IUserEventPublisher {

    private final PublishEventUseCase publishEventUseCase;
    private final ObjectMapper objectMapper;

    public KafkaUserEventPublisher(PublishEventUseCase publishEventUseCase,
                                   @Qualifier("tntAuthObjectMapper") ObjectMapper objectMapper) {
        this.publishEventUseCase = publishEventUseCase;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> publishStandingChanged(UserStandingChangedEvent e) {
        return enqueue(TntTopics.USER_STANDING_CHANGED, e.eventId(), e.userId(), e.tenantId(), e.occurredAt(), e);
    }

    @Override
    public Mono<Void> publishIdentityChanged(UserIdentityChangedEvent e) {
        return enqueue(TntTopics.USER_IDENTITY_CHANGED, e.eventId(), e.userId(), e.tenantId(), e.occurredAt(), e);
    }

    private Mono<Void> enqueue(String topic, UUID eventId, UUID userId, UUID tenantId, Instant at, Object payload) {
        return Mono.fromCallable(() -> serialize(payload))
                .map(json -> DomainEventEnvelope.wrap()
                        .correlationId(eventId.toString())
                        .eventType(payload.getClass().getSimpleName())
                        .aggregateId(userId.toString())
                        .aggregateType("User")
                        .tenantId(tenantId == null ? null : tenantId.toString())
                        .solutionCode("TNT")
                        .payload(json)
                        .kafkaTopic(topic)
                        .occurredAt(LocalDateTime.ofInstant(at, ZoneOffset.UTC))
                        .build())
                .flatMap(publishEventUseCase::publish);
    }

    private String serialize(Object payload) throws JsonProcessingException {
        return objectMapper.writeValueAsString(payload);
    }
}
