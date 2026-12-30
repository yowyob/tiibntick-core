package com.yowyob.tiibntick.core.linkback.adapter.in.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.NetworkNodeProjectionUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.LinkHubSource;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Feeds the Link network from the platform's own events (D-239): actor positions and statuses, and
 * hub changes. Manual ack and the module DLQ, like {@link GpsPositionKafkaConsumer}: a record is
 * acknowledged only once the projection is written, and the projection is idempotent.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NetworkProjectionKafkaConsumer {

    private final NetworkNodeProjectionUseCase projection;
    private final LinkHubSource hubSource;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = TntTopics.ACTOR_LOCATION_UPDATED, groupId = "tnt-link-back-core-projection",
            containerFactory = "linkKafkaListenerContainerFactory")
    public void onActorLocation(ConsumerRecord<String, String> record, Acknowledgment ack) {
        JsonNode payload = parse(record.value());
        Optional<NodeRefType> refType = refTypeOf(payload.path("actorType").asText(null));
        if (refType.isEmpty() || !payload.hasNonNull("latitude") || !payload.hasNonNull("longitude")) {
            ack.acknowledge();
            return;
        }
        projection.projectActorPosition(uuid(payload, "tenantId"), uuid(payload, "actorId"), refType.get(),
                        GeoPoint.of(payload.path("latitude").asDouble(), payload.path("longitude").asDouble()),
                        instant(payload.path("occurredAt")))
                .then().block();
        ack.acknowledge();
    }

    @KafkaListener(topics = TntTopics.REALTIME_GPS_POSITION_UPDATED, groupId = "tnt-link-back-core-projection",
            containerFactory = "linkKafkaListenerContainerFactory")
    public void onGpsFix(ConsumerRecord<String, String> record, Acknowledgment ack) {
        JsonNode payload = parse(record.value());
        JsonNode coordinates = payload.path("coordinates");
        String delivererId = payload.path("delivererId").asText(null);
        if (delivererId == null || delivererId.isBlank() || !coordinates.hasNonNull("latitude")
                || !coordinates.hasNonNull("longitude")) {
            ack.acknowledge();
            return;
        }
        String missionId = payload.path("missionId").asText(null);
        projection.projectGpsFix(uuid(payload, "tenantId"), UUID.fromString(delivererId),
                        GeoPoint.of(coordinates.path("latitude").asDouble(), coordinates.path("longitude").asDouble()),
                        payload.hasNonNull("bearing") ? payload.path("bearing").asDouble() : null,
                        missionId != null && !missionId.isBlank(), seenAt(payload.path("occurredAt")))
                .then().block();
        ack.acknowledge();
    }

    @KafkaListener(topics = TntTopics.ACTOR_STATUS_CHANGED, groupId = "tnt-link-back-core-projection",
            containerFactory = "linkKafkaListenerContainerFactory")
    public void onActorStatus(ConsumerRecord<String, String> record, Acknowledgment ack) {
        JsonNode payload = parse(record.value());
        boolean operational = "ACTIVE".equalsIgnoreCase(payload.path("newStatus").asText(""));
        projection.projectActorOperational(uuid(payload, "tenantId"), uuid(payload, "actorId"), operational)
                .then().block();
        ack.acknowledge();
    }

    @KafkaListener(topics = TntTopics.ORGANIZATION_HUB_UPDATED, groupId = "tnt-link-back-core-projection",
            containerFactory = "linkKafkaListenerContainerFactory")
    public void onHubUpdated(ConsumerRecord<String, String> record, Acknowledgment ack) {
        JsonNode payload = parse(record.value());
        UUID tenantId = uuid(payload, "tenantId");
        UUID hubId = uuid(payload, "hubId");
        hubSource.findHub(tenantId, hubId)
                .flatMap(hub -> projection.projectHub(tenantId, hub.hubId(), hub.refType(), hub.name(),
                        hub.location(), hub.status(), hub.capacity()))
                .then().block();
        ack.acknowledge();
    }

    /** Only the actors that move around the network become nodes; managers do not. */
    static Optional<NodeRefType> refTypeOf(String actorType) {
        if (actorType == null) {
            return Optional.empty();
        }
        return switch (actorType.trim().toUpperCase()) {
            case "PERMANENT_DELIVERER" -> Optional.of(NodeRefType.DELIVERER);
            case "FREELANCER", "FREELANCER_OWNER", "FREELANCER_SUB" -> Optional.of(NodeRefType.FREELANCER);
            case "RELAY_OPERATOR" -> Optional.of(NodeRefType.RELAY_OPERATOR);
            case "CLIENT" -> Optional.of(NodeRefType.CLIENT);
            default -> Optional.empty();
        };
    }

    /** The realtime events write their time as a Jackson array (year, month, day, hour...) or an ISO string. */
    static Instant seenAt(JsonNode node) {
        if (node.isArray() && node.size() >= 6) {
            int[] p = new int[7];
            for (int i = 0; i < node.size() && i < 7; i++) {
                p[i] = node.get(i).asInt();
            }
            return java.time.LocalDateTime.of(p[0], Math.max(p[1], 1), Math.max(p[2], 1), p[3], p[4], p[5], p[6])
                    .toInstant(java.time.ZoneOffset.UTC);
        }
        if (node.isTextual()) {
            try {
                return java.time.LocalDateTime.parse(node.asText()).toInstant(java.time.ZoneOffset.UTC);
            } catch (Exception ignored) {
                return Instant.now();
            }
        }
        return Instant.now();
    }

    private static UUID uuid(JsonNode payload, String field) {
        return UUID.fromString(payload.path(field).asText());
    }

    private JsonNode parse(String value) {
        try {
            return objectMapper.readTree(value);
        } catch (Exception e) {
            throw new IllegalArgumentException("Malformed actor event payload", e);
        }
    }

    /** Instants serialize as epoch seconds (a number) or as an ISO string, depending on the mapper. */
    static Instant instant(JsonNode node) {
        if (node.isNumber()) {
            double seconds = node.asDouble();
            return Instant.ofEpochMilli((long) (seconds * 1000));
        }
        if (node.isTextual()) {
            try {
                return Instant.parse(node.asText());
            } catch (Exception ignored) {
                return Instant.now();
            }
        }
        return Instant.now();
    }
}
