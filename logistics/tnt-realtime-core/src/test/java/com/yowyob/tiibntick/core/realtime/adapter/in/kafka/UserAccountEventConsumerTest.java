package com.yowyob.tiibntick.core.realtime.adapter.in.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.realtime.application.port.in.IBroadcastNotificationUseCase;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.support.Acknowledgment;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** LA-3 (D-291): the open sessions of a person hear about a change of their account. */
class UserAccountEventConsumerTest {

    private final IBroadcastNotificationUseCase broadcast = mock(IBroadcastNotificationUseCase.class);
    private final UserAccountEventConsumer consumer = new UserAccountEventConsumer(broadcast, new ObjectMapper());
    private final Acknowledgment ack = mock(Acknowledgment.class);
    private final UUID user = UUID.randomUUID();

    private ConsumerRecord<String, String> standing(String from, String to, String reason, String until) {
        return new ConsumerRecord<>(TntTopics.USER_STANDING_CHANGED, 0, 0L, user.toString(), """
                {"eventId":"%s","userId":"%s","tenantId":"%s","from":"%s","to":"%s","reason":%s,"until":%s,
                 "immediate":true,"decidedBy":"%s","occurredAt":1766000000.5}
                """.formatted(UUID.randomUUID(), user, UUID.randomUUID(), from, to,
                reason == null ? "null" : "\"" + reason + "\"", until == null ? "null" : until, UUID.randomUUID()));
    }

    @Test
    @DisplayName("a suspension is pushed on the person's own stream with state, reason and end, never who decided")
    void suspensionIsPushedToThePerson() throws Exception {
        when(broadcast.broadcastToUser(anyString(), any())).thenReturn(Mono.empty());
        consumer.onStandingChanged(standing("ACTIVE", "SUSPENDED", "Late deliveries", "1767225600"), ack);

        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(broadcast).broadcastToUser(eq(user.toString()), payload.capture());
        assertThat(payload.getValue()).isEqualTo(new UserAccountEventConsumer.AccountEventPayload(
                "ACCOUNT_STANDING", "SUSPENDED", "ACTIVE", "Late deliveries", "2026-01-01T00:00:00Z",
                "2025-12-17T19:33:20Z"));
        verify(ack).acknowledge();
    }

    @Test
    @DisplayName("a lifting is pushed without the reason typed for it (an internal note) and without end date")
    void liftingCarriesNoReason() throws Exception {
        when(broadcast.broadcastToUser(anyString(), any())).thenReturn(Mono.empty());
        consumer.onStandingChanged(standing("BANNED", "ACTIVE", "Appeal accepted, ticket 42", null), ack);

        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(broadcast).broadcastToUser(eq(user.toString()), payload.capture());
        var pushed = (UserAccountEventConsumer.AccountEventPayload) payload.getValue();
        assertThat(pushed.state()).isEqualTo("ACTIVE");
        assertThat(pushed.reason()).isNull();
        assertThat(pushed.until()).isNull();
    }

    @Test
    @DisplayName("an identity decision is pushed as its own type")
    void identityIsPushed() throws Exception {
        when(broadcast.broadcastToUser(anyString(), any())).thenReturn(Mono.empty());
        consumer.onIdentityChanged(new ConsumerRecord<>(TntTopics.USER_IDENTITY_CHANGED, 0, 0L, user.toString(), """
                {"eventId":"%s","userId":"%s","tenantId":"%s","from":"UNDER_REVIEW","to":"VERIFIED","reviewedBy":"%s",
                 "occurredAt":"2026-12-24T10:00:00Z"}
                """.formatted(UUID.randomUUID(), user, UUID.randomUUID(), UUID.randomUUID())), ack);

        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(broadcast).broadcastToUser(eq(user.toString()), payload.capture());
        assertThat(payload.getValue()).isEqualTo(new UserAccountEventConsumer.AccountEventPayload(
                "ACCOUNT_IDENTITY", "VERIFIED", "UNDER_REVIEW", null, null, "2026-12-24T10:00:00Z"));
    }

    @Test
    @DisplayName("a failed broadcast reaches the container and the record is not acknowledged")
    void failureIsNotSwallowed() {
        when(broadcast.broadcastToUser(anyString(), any())).thenReturn(Mono.error(new IllegalStateException("redis down")));
        assertThatThrownBy(() -> consumer.onStandingChanged(standing("ACTIVE", "BANNED", "Fraud", null), ack))
                .hasMessageContaining("redis down");
        verify(ack, never()).acknowledge();
    }

    @Test
    @DisplayName("an event without a valid person is refused, nothing is pushed")
    void invalidEvent() {
        assertThatThrownBy(() -> consumer.onStandingChanged(new ConsumerRecord<>(TntTopics.USER_STANDING_CHANGED, 0, 0L, "k",
                "{\"userId\":\"nope\",\"from\":\"ACTIVE\",\"to\":\"BANNED\"}"), ack)).isInstanceOf(IllegalArgumentException.class);
        verify(broadcast, never()).broadcastToUser(anyString(), any());
    }
}
