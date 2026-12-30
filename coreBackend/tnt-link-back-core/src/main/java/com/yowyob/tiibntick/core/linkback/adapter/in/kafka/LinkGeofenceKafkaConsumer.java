package com.yowyob.tiibntick.core.linkback.adapter.in.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageProximityUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Entries and exits of relay points, as the realtime geofence sees them (the zone's linked entity is the hub). */
@Slf4j
@Component
@RequiredArgsConstructor
public class LinkGeofenceKafkaConsumer {

    private final ManageProximityUseCase proximity;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = TntTopics.REALTIME_GEOFENCE_TRIGGERED, groupId = "tnt-link-back-core-geofence",
            containerFactory = "linkKafkaListenerContainerFactory")
    public void onGeofence(ConsumerRecord<String, String> record, Acknowledgment ack) throws Exception {
        JsonNode payload = objectMapper.readTree(record.value());
        // GeofenceTriggerEvent nests the crossing in "trigger".
        JsonNode trigger = payload.has("trigger") ? payload.path("trigger") : payload;
        UUID hubId = uuid(trigger.path("linkedEntityId"));
        UUID actorId = uuid(trigger.path("actorId"));
        UUID tenantId = uuid(trigger.path("tenantId"));
        String direction = trigger.path("direction").asText("");
        if (!"RELAY_HUB".equals(trigger.path("zoneType").asText()) || hubId == null || actorId == null || tenantId == null
                || !("ENTER".equals(direction) || "EXIT".equals(direction))) {
            ack.acknowledge();
            return;
        }
        proximity.onHubCrossing(tenantId, hubId, actorId, "ENTER".equals(direction)).block();
        ack.acknowledge();
    }

    private static UUID uuid(JsonNode n) {
        try {
            return n == null || n.isMissingNode() || n.isNull() || n.asText().isBlank() ? null : UUID.fromString(n.asText());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
