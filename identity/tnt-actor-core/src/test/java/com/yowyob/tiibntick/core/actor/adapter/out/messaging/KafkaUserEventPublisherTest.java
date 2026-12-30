package com.yowyob.tiibntick.core.actor.adapter.out.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.yowyob.kernel.event.application.port.in.PublishEventUseCase;
import com.yowyob.kernel.event.domain.model.DomainEventEnvelope;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.actor.domain.event.UserIdentityChangedEvent;
import com.yowyob.tiibntick.core.actor.domain.event.UserStandingChangedEvent;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;

class KafkaUserEventPublisherTest {

    private final PublishEventUseCase outbox = mock(PublishEventUseCase.class);
    private final KafkaUserEventPublisher publisher =
            new KafkaUserEventPublisher(outbox, new ObjectMapper().registerModule(new JavaTimeModule()));
    private final UUID user = UUID.randomUUID(), tenant = UUID.randomUUID();

    @Test
    void aStandingChangeGoesToTheUserTopicKeyedByThePerson() {
        when(outbox.publish(any())).thenReturn(Mono.empty());

        publisher.publishStandingChanged(new UserStandingChangedEvent(UUID.randomUUID(), user, tenant, "ACTIVE", "BANNED",
                "Fraud", null, true, UUID.randomUUID(), Instant.now())).block();

        var captor = ArgumentCaptor.forClass(DomainEventEnvelope.class);
        verify(outbox).publish(captor.capture());
        assertThat(captor.getValue().getKafkaTopic()).isEqualTo(TntTopics.USER_STANDING_CHANGED);
        assertThat(captor.getValue().getAggregateId()).isEqualTo(user.toString());
        assertThat(captor.getValue().getAggregateType()).isEqualTo("User");
        assertThat(captor.getValue().getPayload()).contains("\"to\":\"BANNED\"").contains("\"immediate\":true");
    }

    @Test
    void anIdentityChangeGoesToItsOwnTopic() {
        when(outbox.publish(any())).thenReturn(Mono.empty());

        publisher.publishIdentityChanged(new UserIdentityChangedEvent(UUID.randomUUID(), user, tenant, "UNDER_REVIEW",
                "VERIFIED", UUID.randomUUID(), Instant.now())).block();

        var captor = ArgumentCaptor.forClass(DomainEventEnvelope.class);
        verify(outbox).publish(captor.capture());
        assertThat(captor.getValue().getKafkaTopic()).isEqualTo(TntTopics.USER_IDENTITY_CHANGED);
    }
}
