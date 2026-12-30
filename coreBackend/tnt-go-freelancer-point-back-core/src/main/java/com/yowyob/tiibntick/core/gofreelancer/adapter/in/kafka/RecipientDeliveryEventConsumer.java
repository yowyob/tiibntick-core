package com.yowyob.tiibntick.core.gofreelancer.adapter.in.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import com.yowyob.tiibntick.common.kafka.TntAggregateEvent;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RecipientDeliveryEvents;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Events of {@code tnt.delivery.events} that concern the recipient and the sender of a parcel left at its destination
 * relay (D-315 Q5): arrival at the relay, storage reminders ({@code DeliveryAlertRaised(RELAY_STORAGE_EXPIRING)}),
 * and the failure for storage expiry (row D12, the parcel goes back). The other events are ignored. Blocking (lot L7 rule).
 */
@Slf4j
@Component
public class RecipientDeliveryEventConsumer {

    static final String ALERT_RAISED = "DeliveryAlertRaised";
    static final String RELAY_STORAGE_EXPIRING = "RELAY_STORAGE_EXPIRING";
    static final String AT_RELAY_HUB = "AT_RELAY_HUB";
    static final String FAILED = "FAILED";
    static final String STORAGE_EXPIRED_TRIGGER = "RELAY_STORAGE_EXPIRED";

    private final RecipientDeliveryEvents events;
    private final ObjectMapper objectMapper;
    private final ReactiveListenerSupport listenerSupport;

    public RecipientDeliveryEventConsumer(RecipientDeliveryEvents events,
                                          @Qualifier("tntObjectMapper") ObjectMapper objectMapper,
                                          ObjectProvider<ReactiveListenerSupport> listenerSupport) {
        this.events = events;
        this.objectMapper = objectMapper;
        this.listenerSupport = listenerSupport.getIfAvailable(ReactiveListenerSupport::withDefaultTimeout);
    }

    @KafkaListener(
            topics = TntTopics.DELIVERY_EVENTS,
            groupId = "tnt-gofp-recipient-events",
            containerFactory = "gofpJsonKafkaListenerContainerFactory")
    public void onDeliveryEvent(ConsumerRecord<String, String> record) throws Exception {
        JsonNode root = objectMapper.readTree(record.value());
        if (!TntAggregateEvent.isAggregateEvent(root)) {
            return;
        }
        UUID eventId = UUID.fromString(root.path("eventId").asText());
        UUID deliveryId = UUID.fromString(root.path("aggregateId").asText());
        UUID tenantId = root.hasNonNull("tenantId") ? UUID.fromString(root.path("tenantId").asText()) : null;
        JsonNode payload = root.path("payload");
        String status = payload.path("status").asText(null);
        String trigger = root.path("trigger").asText(null);
        Instant until = payload.hasNonNull("relayStorageExpiresAt") ? Instant.parse(payload.path("relayStorageExpiresAt").asText()) : null;
        UUID relayHub = payload.hasNonNull("relayHubId") ? UUID.fromString(payload.path("relayHubId").asText()) : null;

        Integer told = null;
        if (ALERT_RAISED.equals(root.path("eventType").asText())
                && RELAY_STORAGE_EXPIRING.equals(root.path("details").path("alertType").asText())) {
            told = listenerSupport.await(events.onWaitingAtRelay(eventId, deliveryId, tenantId, relayHub, until, true));
        } else if (AT_RELAY_HUB.equals(status) && until != null
                && !AT_RELAY_HUB.equals(root.path("previousState").path("status").asText(null))) {
            // a deposit at a relay that is the destination (the storage deadline exists only there)
            told = listenerSupport.await(events.onWaitingAtRelay(eventId, deliveryId, tenantId, relayHub, until, false));
        } else if (FAILED.equals(status) && STORAGE_EXPIRED_TRIGGER.equals(trigger)) {
            told = listenerSupport.await(events.onReturned(eventId, deliveryId, tenantId));
        }
        if (told != null) {
            log.debug("Delivery {}: {} recipient notice(s)", deliveryId, told);
        }
    }
}
