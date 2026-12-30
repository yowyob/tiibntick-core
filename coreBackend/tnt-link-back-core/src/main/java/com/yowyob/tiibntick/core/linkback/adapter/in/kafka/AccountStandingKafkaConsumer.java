package com.yowyob.tiibntick.core.linkback.adapter.in.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.EventPayloads;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.linkback.application.port.in.ApplyAccountStandingUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * Takes a suspended or banned person off the Link map (LA-3, D-292) and brings them back when the sanction ends:
 * consumes {@code tnt.user.standing.changed}. The flag is set from the new standing, so a replayed event changes
 * nothing; the record is acknowledged only once the flag is written (manual ack, module DLQ, like
 * {@link NetworkProjectionKafkaConsumer}). The reason of the sanction is never read here.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountStandingKafkaConsumer {

    private static final Set<String> KNOWN = Set.of("ACTIVE", "RESTRICTED", "SUSPENDED", "BANNED");

    private final ApplyAccountStandingUseCase standing;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = TntTopics.USER_STANDING_CHANGED, groupId = "tnt-link-back-core-account",
            containerFactory = "linkKafkaListenerContainerFactory")
    public void onStandingChanged(ConsumerRecord<String, String> record, Acknowledgment ack) throws Exception {
        JsonNode event = EventPayloads.parse(objectMapper, record.value());
        String to = event.path("to").asText(null);
        String user = event.path("userId").asText(null);
        if (to == null || !KNOWN.contains(to) || user == null) {
            log.warn("Standing event ignored: unreadable person or standing");
            ack.acknowledge();
            return;
        }
        long changed = standing.applyStanding(UUID.fromString(user), to).block();
        log.debug("Standing {} of person {}: {} Link node(s) changed", to, user, changed);
        ack.acknowledge();
    }
}
