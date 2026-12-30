package com.yowyob.tiibntick.core.linkback.adapter.in.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageReputationUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** A delivered parcel feeds the courier's reputation, the zone ranking and the challenges (D-247). */
@Slf4j
@Component
@RequiredArgsConstructor
public class LinkReputationKafkaConsumer {

    private final ManageReputationUseCase reputation;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = TntTopics.DELIVERY_EVENTS, groupId = "tnt-link-back-core-reputation",
            containerFactory = "linkKafkaListenerContainerFactory")
    public void onDeliveryEvent(ConsumerRecord<String, String> record, Acknowledgment ack) throws Exception {
        JsonNode root = objectMapper.readTree(record.value());
        if (!"DeliveryDelivered".equals(root.path("eventType").asText())) {
            ack.acknowledge();
            return;
        }
        UUID tenantId = UUID.fromString(root.path("tenantId").asText());
        UUID deliveryId = UUID.fromString(root.path("aggregateId").asText());
        reputation.onDelivered(tenantId, deliveryId)
                .doOnNext(outcome -> log.debug("Link reputation for delivery {}: {}", deliveryId, outcome))
                .block();
        ack.acknowledge();
    }
}
