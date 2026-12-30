package com.yowyob.tiibntick.core.gofreelancer.adapter.out.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Aggregate key of the matching events (GOFP-008)")
class GofpEventAggregateIdTest {

    @Test
    @DisplayName("the events of one announcement or one need share the same key")
    void announcementOrNeedIsTheKey() {
        UUID announcement = UUID.randomUUID(), need = UUID.randomUUID();
        assertThat(GofpEventPublisherPortAdapter.aggregateIdOf(Map.of("announcementId", announcement.toString(), "x", 1)))
                .isEqualTo(announcement.toString());
        assertThat(GofpEventPublisherPortAdapter.aggregateIdOf(Map.of("deliveryNeedId", need.toString()))).isEqualTo(need.toString());
    }

    @Test
    @DisplayName("an event about nothing known keeps a random key")
    void unknownPayloadGetsARandomKey() {
        String a = GofpEventPublisherPortAdapter.aggregateIdOf(Map.of("other", "x"));
        String b = GofpEventPublisherPortAdapter.aggregateIdOf("a string");
        assertThat(a).isNotEqualTo(b);
        assertThat(UUID.fromString(a)).isNotNull();
    }
}
