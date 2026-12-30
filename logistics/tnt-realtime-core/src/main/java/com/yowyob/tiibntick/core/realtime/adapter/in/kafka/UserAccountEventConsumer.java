package com.yowyob.tiibntick.core.realtime.adapter.in.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.realtime.application.port.in.IBroadcastNotificationUseCase;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Tells the open sessions of a person that their account changed (LA-3, D-291): consumes
 * {@code tnt.user.standing.changed} and {@code tnt.user.identity.changed} and pushes one {@link AccountEventPayload}
 * on the person's own stream ({@code GET /api/v1/realtime/sse/notifications}, event {@code notification}), so that the
 * apps show or remove the account banner without reloading.
 *
 * <p>Only the person's own stream receives it. The payload holds the state, the previous state, the reason typed by
 * the administrator (sanctions only; the reason of a lifting is an internal note and is not pushed) and the end date;
 * never who decided. The push states a fact, so a replayed event only repeats it. The broadcast is awaited: a failure is
 * retried by the container, then dead-lettered to {@code tnt.dlq}.
 */
@Component("realtimeUserAccountEventConsumer")
public class UserAccountEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(UserAccountEventConsumer.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    static final String STANDING = "ACCOUNT_STANDING";
    static final String IDENTITY = "ACCOUNT_IDENTITY";

    private final IBroadcastNotificationUseCase broadcast;
    private final ObjectMapper objectMapper;

    public UserAccountEventConsumer(IBroadcastNotificationUseCase broadcast, ObjectMapper objectMapper) {
        this.broadcast = broadcast;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = TntTopics.USER_STANDING_CHANGED,
            groupId = "${tnt.kafka.consumer.groups.realtime:tnt-realtime-core}",
            containerFactory = "realtimeKafkaListenerContainerFactory"
    )
    public void onStandingChanged(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) throws Exception {
        JsonNode event = objectMapper.readTree(record.value());
        String to = text(event, "to");
        // The reason typed for a lifting is an internal note: only a sanction carries its reason to the person.
        String reason = "ACTIVE".equals(to) ? null : text(event, "reason");
        String until = "ACTIVE".equals(to) ? null : iso(event.get("until"));
        push(event, new AccountEventPayload(STANDING, to, text(event, "from"), reason, until, iso(event.get("occurredAt"))));
        acknowledgment.acknowledge();
    }

    @KafkaListener(
            topics = TntTopics.USER_IDENTITY_CHANGED,
            groupId = "${tnt.kafka.consumer.groups.realtime:tnt-realtime-core}",
            containerFactory = "realtimeKafkaListenerContainerFactory"
    )
    public void onIdentityChanged(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) throws Exception {
        JsonNode event = objectMapper.readTree(record.value());
        push(event, new AccountEventPayload(IDENTITY, text(event, "to"), text(event, "from"), null, null,
                iso(event.get("occurredAt"))));
        acknowledgment.acknowledge();
    }

    private void push(JsonNode event, AccountEventPayload payload) {
        String user = text(event, "userId");
        if (user == null || payload.state() == null || !isUuid(user)) {
            throw new IllegalArgumentException("Account event without a valid userId or state");
        }
        log.debug("Account event {} pushed to the sessions of {}", payload.type(), user);
        ReactiveListenerSupport.awaitBounded(
                broadcast.broadcastToUser(user, payload).then(Mono.just(true)), TIMEOUT);
    }

    private static boolean isUuid(String value) {
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() || value.asText().isBlank() ? null : value.asText();
    }

    /** An instant written as ISO text or, with the default Jackson settings, as decimal seconds; always ISO out. */
    private static String iso(JsonNode value) {
        if (value == null || value.isNull() || value.isMissingNode()) {
            return null;
        }
        try {
            return value.isNumber() ? Instant.ofEpochSecond(value.decimalValue().longValue()).toString()
                    : Instant.parse(value.asText()).toString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * What the person's stream receives. {@code type} tells the apps what changed ({@code ACCOUNT_STANDING}:
     * {@code state} is ACTIVE, RESTRICTED, SUSPENDED or BANNED; {@code ACCOUNT_IDENTITY}: PENDING, UNDER_REVIEW,
     * VERIFIED or REJECTED). {@code reason} and {@code until} are set for a sanction only.
     */
    record AccountEventPayload(String type, String state, String previousState, String reason, String until,
                               String occurredAt) {
    }
}
