package com.yowyob.tiibntick.core.gofreelancer.adapter.in.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RecipientDeliveryEvents;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Parcel left at its destination relay: events reaching the recipient (D-315 Q5)")
class RecipientDeliveryEventConsumerTest {

    private final RecipientDeliveryEvents events = mock(RecipientDeliveryEvents.class);
    private final RecipientDeliveryEventConsumer consumer = new RecipientDeliveryEventConsumer(events, new ObjectMapper(),
            new StaticListableBeanFactory().getBeanProvider(com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport.class));
    private final UUID eventId = UUID.randomUUID(), delivery = UUID.randomUUID(), tenant = UUID.randomUUID(),
            hub = UUID.randomUUID();
    private final Instant until = Instant.parse("2026-12-30T10:00:00Z");

    private ConsumerRecord<String, String> record(String eventType, String status, String previous, String trigger,
                                                   String alertType) {
        String body = "{\"eventId\":\"" + eventId + "\",\"schemaVersion\":1,\"aggregateType\":\"DELIVERY\","
                + "\"eventType\":\"" + eventType + "\",\"aggregateId\":\"" + delivery + "\",\"tenantId\":\"" + tenant + "\","
                + "\"trigger\":" + (trigger == null ? "null" : "\"" + trigger + "\"") + ","
                + "\"previousState\":{\"status\":" + (previous == null ? "null" : "\"" + previous + "\"") + "},"
                + "\"payload\":{\"status\":\"" + status + "\",\"relayHubId\":\"" + hub + "\","
                + "\"relayStorageExpiresAt\":" + (status.equals("AT_RELAY_HUB") ? "\"" + until + "\"" : "null") + "},"
                + "\"details\":{\"alertType\":" + (alertType == null ? "null" : "\"" + alertType + "\"") + "}}";
        return new ConsumerRecord<>(TntTopics.DELIVERY_EVENTS, 0, 0L, delivery.toString(), body);
    }

    @Test
    @DisplayName("arrival at the destination relay: the recipient and the sender are told where and until when")
    void arrival() throws Exception {
        when(events.onWaitingAtRelay(any(), any(), any(), any(), any(), anyBoolean())).thenReturn(Mono.just(1));
        consumer.onDeliveryEvent(record("DeliveryAtRelayHub", "AT_RELAY_HUB", "IN_TRANSIT", "RELAY_DEPOSIT", null));
        verify(events).onWaitingAtRelay(eventId, delivery, tenant, hub, until, false);
    }

    @Test
    @DisplayName("a storage reminder is a reminder, not a first notice")
    void reminder() throws Exception {
        when(events.onWaitingAtRelay(any(), any(), any(), any(), any(), anyBoolean())).thenReturn(Mono.just(1));
        consumer.onDeliveryEvent(record("DeliveryAlertRaised", "AT_RELAY_HUB", "AT_RELAY_HUB", "RELAY_STORAGE_REMINDER",
                "RELAY_STORAGE_EXPIRING"));
        verify(events).onWaitingAtRelay(eventId, delivery, tenant, hub, until, true);
    }

    @Test
    @DisplayName("failure for storage expiry: the parcel goes back to the sender")
    void expiry() throws Exception {
        when(events.onReturned(any(), any(), any())).thenReturn(Mono.just(1));
        consumer.onDeliveryEvent(record("DeliveryFailed", "FAILED", "AT_RELAY_HUB", "RELAY_STORAGE_EXPIRED", null));
        verify(events).onReturned(eventId, delivery, tenant);
    }

    @Test
    @DisplayName("other events are ignored: a failed attempt (told elsewhere), another alert, a deposit at an intermediate relay")
    void others() throws Exception {
        consumer.onDeliveryEvent(record("DeliveryFailed", "FAILED", "OUT_FOR_DELIVERY", "FAILED_ATTEMPT", null));
        consumer.onDeliveryEvent(record("DeliveryAlertRaised", "IN_TRANSIT", "IN_TRANSIT", "WATCH", "GPS_SIGNAL_LOST"));
        // an intermediate relay has no storage deadline
        String intermediate = record("DeliveryAtRelayHub", "AT_RELAY_HUB", "IN_TRANSIT", "RELAY_DEPOSIT", null).value()
                .replace("\"relayStorageExpiresAt\":\"" + until + "\"", "\"relayStorageExpiresAt\":null");
        consumer.onDeliveryEvent(new ConsumerRecord<>(TntTopics.DELIVERY_EVENTS, 0, 0L, delivery.toString(), intermediate));
        consumer.onDeliveryEvent(record("DeliveryAtRelayHub", "AT_RELAY_HUB", "AT_RELAY_HUB", "RELAY_DEPOSIT", null));
        verifyNoInteractions(events);
    }
}
