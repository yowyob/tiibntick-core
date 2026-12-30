package com.yowyob.tiibntick.core.gofreelancer.adapter.out.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.kernel.event.application.port.in.PublishEventUseCase;
import com.yowyob.kernel.event.domain.model.DomainEventEnvelope;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IEventPublisherPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Outbound adapter implementing IEventPublisherPort via yow-event-kernel outbox.
 * Replaces the raw KafkaTemplate approach — events are persisted transactionally
 * before being forwarded to Kafka by the outbox poller.
 *
 * @author François-Charles ATANGA
 */
@Slf4j
@Component
public class GofpEventPublisherPortAdapter implements IEventPublisherPort {

    private static final String SOLUTION_CODE = "TNT";

    private final PublishEventUseCase publishEventUseCase;
    private final ObjectMapper objectMapper;

    public GofpEventPublisherPortAdapter(
            PublishEventUseCase publishEventUseCase,
            @Qualifier("tntObjectMapper") ObjectMapper objectMapper) {
        this.publishEventUseCase = publishEventUseCase;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> publish(String topic, Object payload) {
        return Mono.fromCallable(() -> objectMapper.writeValueAsString(payload))
                .map(json -> DomainEventEnvelope.wrap()
                        .correlationId(UUID.randomUUID().toString())
                        .eventType(payload.getClass().getSimpleName())
                        .aggregateId(aggregateIdOf(payload))
                        .aggregateType("GofpEvent")
                        .tenantId(SOLUTION_CODE)
                        .solutionCode(SOLUTION_CODE)
                        .payload(json)
                        .kafkaTopic(topic)
                        .occurredAt(LocalDateTime.now())
                        .build())
                .flatMap(publishEventUseCase::publish)
                .doOnError(e -> log.error("Failed to publish event to topic {}: {}", topic, e.getMessage()));
    }

    /**
     * The aggregate an event is about, so that the events of one announcement or one need share a key (and an order on
     * their partition). A random identifier per event, as before, gave no order at all (audit 2026-12-25, GOFP-008).
     */
    static String aggregateIdOf(Object payload) {
        if (payload instanceof java.util.Map<?, ?> map) {
            for (String key : new String[]{"announcementId", "deliveryNeedId", "needId"}) {
                Object value = map.get(key);
                if (value != null && !value.toString().isBlank()) {
                    return value.toString();
                }
            }
        }
        return UUID.randomUUID().toString();
    }
}
