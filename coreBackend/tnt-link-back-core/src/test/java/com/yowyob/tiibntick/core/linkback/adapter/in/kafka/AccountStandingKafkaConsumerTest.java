package com.yowyob.tiibntick.core.linkback.adapter.in.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.linkback.application.port.in.ApplyAccountStandingUseCase;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Link: a sanction takes a person off the map (LA-3)")
class AccountStandingKafkaConsumerTest {

    private final ApplyAccountStandingUseCase standing = mock(ApplyAccountStandingUseCase.class);
    private final Acknowledgment ack = mock(Acknowledgment.class);
    private final AccountStandingKafkaConsumer consumer = new AccountStandingKafkaConsumer(standing, new ObjectMapper());
    private final UUID user = UUID.randomUUID();

    private static ConsumerRecord<String, String> record(String json) {
        return new ConsumerRecord<>("tnt.user.standing.changed", 0, 0L, "k", json);
    }

    private String event(String to) {
        return """
                {"eventId":"%s","userId":"%s","tenantId":"%s","from":"ACTIVE","to":"%s","reason":"secret reason",
                 "until":null,"immediate":false,"decidedBy":"%s","occurredAt":1766000000.5}
                """.formatted(UUID.randomUUID(), user, UUID.randomUUID(), to, UUID.randomUUID());
    }

    @Test
    @DisplayName("the new standing of the person is applied, then the record is acknowledged")
    void standingIsApplied() throws Exception {
        when(standing.applyStanding(any(), anyString())).thenReturn(Mono.just(2L));
        consumer.onStandingChanged(record(event("BANNED")), ack);
        verify(standing).applyStanding(user, "BANNED");
        verify(ack).acknowledge();
        consumer.onStandingChanged(record(event("ACTIVE")), ack);
        verify(standing).applyStanding(user, "ACTIVE");
    }

    @Test
    @DisplayName("an unknown standing changes nothing and is acknowledged")
    void unknownStandingIsIgnored() throws Exception {
        consumer.onStandingChanged(record(event("SOMETHING_NEW")), ack);
        verify(standing, never()).applyStanding(any(), anyString());
        verify(ack).acknowledge();
    }

    @Test
    @DisplayName("a failure is not acknowledged: it goes to the retries then the dead-letter topic")
    void failureIsNotAcknowledged() {
        when(standing.applyStanding(any(), anyString())).thenReturn(Mono.error(new IllegalStateException("db down")));
        assertThatThrownBy(() -> consumer.onStandingChanged(record(event("BANNED")), ack)).hasMessageContaining("db down");
        assertThatThrownBy(() -> consumer.onStandingChanged(record("not json"), ack)).isNotNull();
        verify(ack, never()).acknowledge();
    }

    @Test
    @DisplayName("only a suspension or a ban hides")
    void whatHides() {
        assertThat(ApplyAccountStandingUseCase.hides("SUSPENDED")).isTrue();
        assertThat(ApplyAccountStandingUseCase.hides("BANNED")).isTrue();
        assertThat(ApplyAccountStandingUseCase.hides("RESTRICTED")).isFalse();
        assertThat(ApplyAccountStandingUseCase.hides("ACTIVE")).isFalse();
    }
}
