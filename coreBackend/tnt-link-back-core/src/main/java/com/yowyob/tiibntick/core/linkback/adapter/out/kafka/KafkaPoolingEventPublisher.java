package com.yowyob.tiibntick.core.linkback.adapter.out.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.linkback.application.port.out.PoolingEventPublisher;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
public class KafkaPoolingEventPublisher implements PoolingEventPublisher {

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    public KafkaPoolingEventPublisher(@Qualifier("linkKafkaTemplate") KafkaTemplate<String, String> kafka, ObjectMapper mapper) {
        this.kafka = kafka;
        this.mapper = mapper;
    }

    @Override
    public void publish(String eventType, PoolingSuggestion s) {
        try {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("eventType", eventType);
            event.put("suggestionId", s.getId());
            event.put("tenantId", s.getTenantId());
            event.put("deliveryId", s.getDeliveryId());
            event.put("giverId", s.getGiverId());
            event.put("takerId", s.getTakerId());
            event.put("hubId", s.getHubId());
            event.put("status", s.getStatus().name());
            event.put("responsibleId", s.getResponsibleId());
            event.put("occurredAt", Instant.now().toString());
            kafka.send(TntTopics.LINK_POOLING_EVENTS, s.getId().toString(), mapper.writeValueAsString(event));
        } catch (Exception e) {
            // The suggestion itself is saved and visible: a lost notification must not undo a transfer step.
            log.warn("Pooling event {} for suggestion {} not published: {}", eventType, s.getId(), e.getMessage());
        }
    }
}
