package com.yowyob.tiibntick.core.notify.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.persistence.InMemoryConsumedEvents;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import reactor.core.publisher.Mono;

@DisplayName("Kafka consumer of tnt.user.* in notify: one message per event, awaited, replay-proof")
class UserAccountEventConsumerTest {

    /** Records what is sent; can be told to fail. */
    private static final class Recorder implements INotifyUserUseCase {
        final List<UserNotification> sent = new ArrayList<>();
        final AtomicBoolean fail = new AtomicBoolean();

        @Override
        public Mono<List<String>> notifyUser(UserNotification n) {
            return Mono.defer(() -> fail.get() ? Mono.<List<String>>error(new IllegalStateException("gateway down"))
                    : Mono.fromSupplier(() -> {
                        sent.add(n);
                        return List.of("IN_APP");
                    }));
        }

        @Override
        public Mono<List<String>> notifyAddress(AddressNotification n) {
            return Mono.just(List.of());
        }
    }

    private final Recorder notifier = new Recorder();
    private final InMemoryConsumedEvents consumed = new InMemoryConsumedEvents();
    private final UserAccountEventConsumer consumer = new UserAccountEventConsumer(notifier,
            new ObjectMapper(), new NotifyProperties(), absent(), provide(consumed));

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> absent() {
        return new StaticListableBeanFactory().getBeanProvider((Class<T>) Object.class);
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provide(T bean) {
        StaticListableBeanFactory f = new StaticListableBeanFactory();
        f.addBean("b", bean);
        return (ObjectProvider<T>) f.getBeanProvider((Class<Object>) (Class<?>) bean.getClass());
    }

    private static ConsumerRecord<String, String> standing(UUID eventId, UUID user, String from, String to) {
        return new ConsumerRecord<>(TntTopics.USER_STANDING_CHANGED, 0, 0L, user.toString(), """
                {"eventId":"%s","userId":"%s","tenantId":"%s","from":"%s","to":"%s","reason":"Fraud","until":null,
                 "immediate":true,"decidedBy":"%s","occurredAt":%s}
                """.formatted(eventId, user, UUID.randomUUID(), from, to, UUID.randomUUID(),
                Instant.now().getEpochSecond() + ".0"));
    }

    private static ConsumerRecord<String, String> identity(UUID eventId, UUID user, String from, String to) {
        return new ConsumerRecord<>(TntTopics.USER_IDENTITY_CHANGED, 0, 0L, user.toString(), """
                {"eventId":"%s","userId":"%s","tenantId":"%s","from":"%s","to":"%s","reviewedBy":"%s","occurredAt":%s}
                """.formatted(eventId, user, UUID.randomUUID(), from, to, UUID.randomUUID(),
                Instant.now().getEpochSecond() + ".0"));
    }

    @Test
    @DisplayName("a ban is sent to the person before the listener returns")
    void banIsSentAndAwaited() {
        UUID user = UUID.randomUUID();
        consumer.onStandingChanged(standing(UUID.randomUUID(), user, "ACTIVE", "BANNED"));
        assertThat(notifier.sent).hasSize(1);
        assertThat(notifier.sent.get(0).userId()).isEqualTo(user);
        assertThat(notifier.sent.get(0).templateKey()).isEqualTo(UserAccountMessages.BANNED);
        assertThat(notifier.sent.get(0).params()).containsEntry("reason", "Fraud");
    }

    @Test
    @DisplayName("the same event delivered again, even long after, sends nothing more; another event for the same person does")
    void replayDoesNotResend() {
        UUID user = UUID.randomUUID();
        UUID event = UUID.randomUUID();
        consumer.onStandingChanged(standing(event, user, "ACTIVE", "BANNED"));
        consumer.onStandingChanged(standing(event, user, "ACTIVE", "BANNED"));
        consumer.onStandingChanged(standing(event, user, "ACTIVE", "BANNED"));
        assertThat(notifier.sent).hasSize(1);

        consumer.onStandingChanged(standing(UUID.randomUUID(), user, "BANNED", "ACTIVE"));
        assertThat(notifier.sent).hasSize(2);
        assertThat(notifier.sent.get(1).templateKey()).isEqualTo(UserAccountMessages.LIFTED);
    }

    @Test
    @DisplayName("a failed sending reaches the container and the event stays unhandled, so its retry sends")
    void failureIsRetriedNotSwallowed() {
        UUID user = UUID.randomUUID();
        UUID event = UUID.randomUUID();
        notifier.fail.set(true);
        assertThatThrownBy(() -> consumer.onStandingChanged(standing(event, user, "ACTIVE", "SUSPENDED")))
                .hasMessageContaining("gateway down");
        assertThat(consumed.alreadyHandled(event).block()).isFalse();

        notifier.fail.set(false);
        consumer.onStandingChanged(standing(event, user, "ACTIVE", "SUSPENDED"));
        assertThat(notifier.sent).hasSize(1);
        assertThat(consumed.alreadyHandled(event).block()).isTrue();
    }

    @Test
    @DisplayName("an unreadable record or an event without a valid person reaches the container (retries, then tnt.dlq)")
    void unreadableIsRefused() {
        assertThatThrownBy(() -> consumer.onStandingChanged(new ConsumerRecord<>(TntTopics.USER_STANDING_CHANGED, 0, 0L, "k", "not json")))
                .isNotNull();
        assertThatThrownBy(() -> consumer.onIdentityChanged(new ConsumerRecord<>(TntTopics.USER_IDENTITY_CHANGED, 0, 0L, "k",
                "{\"userId\":\"x\",\"from\":\"PENDING\",\"to\":\"VERIFIED\"}"))).isNotNull();
        assertThat(notifier.sent).isEmpty();
    }

    @Test
    @DisplayName("identity: verified and rejected are sent, a step of the review is not, and every event is marked handled")
    void identityEvents() {
        UUID user = UUID.randomUUID();
        UUID review = UUID.randomUUID();
        consumer.onIdentityChanged(identity(UUID.randomUUID(), user, "PENDING", "UNDER_REVIEW"));
        consumer.onIdentityChanged(identity(UUID.randomUUID(), user, "UNDER_REVIEW", "VERIFIED"));
        consumer.onIdentityChanged(identity(review, user, "VERIFIED", "REJECTED"));
        assertThat(notifier.sent).extracting(INotifyUserUseCase.UserNotification::templateKey)
                .containsExactly(UserAccountMessages.IDENTITY_VERIFIED, UserAccountMessages.IDENTITY_REJECTED);
        assertThat(consumed.alreadyHandled(review).block()).isTrue();
    }
}
