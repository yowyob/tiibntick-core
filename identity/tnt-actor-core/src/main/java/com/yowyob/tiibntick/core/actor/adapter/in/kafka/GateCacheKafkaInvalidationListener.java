package com.yowyob.tiibntick.core.actor.adapter.in.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.auth.adapter.in.web.AccountGateWebFilter;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * A sanction or a lifting takes effect on EVERY instance at once (audit IDF-015): the standing event is already
 * published for the other products, and each instance drops the person from its own in-memory standing cache when it
 * sees it. Without this, the other instances served a banned person until the 60 s cache expired.
 *
 * <p>Every instance must see every event: one consumer group per instance, starting at the end of the topic (a shared
 * group would deliver a message to a single instance). The cache still expires by itself as a safety net.
 */
@Component
public class GateCacheKafkaInvalidationListener {

    private static final Logger log = LoggerFactory.getLogger(GateCacheKafkaInvalidationListener.class);

    private final ObjectProvider<AccountGateWebFilter> gate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GateCacheKafkaInvalidationListener(ObjectProvider<AccountGateWebFilter> gate) {
        this.gate = gate;
    }

    @KafkaListener(
            topics = TntTopics.USER_STANDING_CHANGED,
            groupId = "#{'tnt-gate-cache-' + T(java.util.UUID).randomUUID()}",
            properties = "auto.offset.reset=latest",
            containerFactory = "actorKafkaListenerContainerFactory")
    public void onStandingChanged(ConsumerRecord<String, String> record) {
        try {
            invalidate(record.value());
        } catch (Exception e) {
            // Not rethrown: the effect is a local cache eviction, and the cache expires by itself within its TTL.
            log.warn("Gate cache invalidation event unreadable at {}-{}@{}: {}",
                    record.topic(), record.partition(), record.offset(), e.toString());
        }
    }

    /** Package-visible for the unit test. */
    void invalidate(String payload) throws Exception {
        JsonNode event = objectMapper.readTree(payload);
        JsonNode user = event.path("userId");
        UUID userId = user.isMissingNode() || user.isNull() ? null : UUID.fromString(user.asText());
        if (userId == null) {
            return;
        }
        gate.ifAvailable(g -> g.invalidate(userId));
    }
}
