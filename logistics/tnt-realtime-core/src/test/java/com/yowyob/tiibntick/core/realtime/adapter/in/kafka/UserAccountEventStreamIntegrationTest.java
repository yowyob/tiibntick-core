package com.yowyob.tiibntick.core.realtime.adapter.in.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.realtime.adapter.in.sse.UserNotificationSseController;
import com.yowyob.tiibntick.core.realtime.adapter.out.websocket.RedisBackedWebSocketBroadcaster;
import com.yowyob.tiibntick.core.realtime.adapter.out.websocket.WebSocketSessionRegistry;
import com.yowyob.tiibntick.core.realtime.application.service.NotificationBroadcastApplicationService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.listener.ReactiveRedisMessageListenerContainer;
import org.springframework.kafka.support.Acknowledgment;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import reactor.core.Disposable;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * LA-3 (D-291) end to end on a real Redis: a standing event handed to the consumer reaches the SSE stream of that
 * person, with the state and the reason, and never the stream of somebody else.
 */
@Testcontainers
@Tag("integration")
@DisplayName("Account events on the per-user SSE stream (Redis)")
class UserAccountEventStreamIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine")).withExposedPorts(6379);

    private final UUID user = UUID.randomUUID();

    private NotificationBroadcastApplicationService service() {
        LettuceConnectionFactory factory = new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(6379));
        factory.afterPropertiesSet();
        return new NotificationBroadcastApplicationService(new RedisBackedWebSocketBroadcaster(
                new WebSocketSessionRegistry(), new ReactiveStringRedisTemplate(factory),
                new ReactiveRedisMessageListenerContainer((ReactiveRedisConnectionFactory) factory),
                new ObjectMapper(), new SimpleMeterRegistry()));
    }

    private static TntUserIdentity identity(UUID userId) {
        return new TntUserIdentity(userId, UUID.randomUUID(), UUID.randomUUID(), null, null, Set.of(), false);
    }

    /** Redis pub-sub keeps no backlog: the Kafka record is handed again until the subscriber has got one. */
    private Disposable deliverRepeatedly(UserAccountEventConsumer consumer, ConsumerRecord<String, String> record) {
        Acknowledgment ack = mock(Acknowledgment.class);
        return Schedulers.boundedElastic().schedulePeriodically(() -> {
            try {
                consumer.onStandingChanged(record, ack);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }, 200, 200, TimeUnit.MILLISECONDS);
    }

    private ConsumerRecord<String, String> ban(UUID person) {
        return new ConsumerRecord<>(TntTopics.USER_STANDING_CHANGED, 0, 0L, person.toString(), """
                {"eventId":"%s","userId":"%s","tenantId":"%s","from":"ACTIVE","to":"BANNED","reason":"Fraud","until":null,
                 "immediate":true,"decidedBy":"%s","occurredAt":1766000000.5}
                """.formatted(UUID.randomUUID(), person, UUID.randomUUID(), UUID.randomUUID()));
    }

    @Test
    @DisplayName("a ban reaches the open session of the person as an ACCOUNT_STANDING notification, without the decider")
    void banReachesThePersonStream() {
        NotificationBroadcastApplicationService service = service();
        UserAccountEventConsumer consumer = new UserAccountEventConsumer(service, new ObjectMapper());
        UserNotificationSseController controller = new UserNotificationSseController(service);
        Disposable[] delivery = new Disposable[1];
        try {
            StepVerifier.create(controller.notificationsOfCurrentUser(identity(user))
                            .doOnSubscribe(s -> delivery[0] = deliverRepeatedly(consumer, ban(user)))
                            .filter(ev -> ev.event() != null)
                            .take(1))
                    .assertNext(ev -> {
                        assertThat(ev.event()).isEqualTo("notification");
                        assertThat(ev.data()).contains("\"type\":\"ACCOUNT_STANDING\"", "\"state\":\"BANNED\"",
                                "\"previousState\":\"ACTIVE\"", "\"reason\":\"Fraud\"").doesNotContain("decidedBy");
                    })
                    .expectComplete()
                    .verify(Duration.ofSeconds(20));
        } finally {
            if (delivery[0] != null) {
                delivery[0].dispose();
            }
        }
    }

    @Test
    @DisplayName("the stream of another person hears nothing")
    void anotherPersonHearsNothing() {
        NotificationBroadcastApplicationService service = service();
        UserAccountEventConsumer consumer = new UserAccountEventConsumer(service, new ObjectMapper());
        UserNotificationSseController controller = new UserNotificationSseController(service);
        Disposable[] delivery = new Disposable[1];
        try {
            StepVerifier.create(controller.notificationsOfCurrentUser(identity(UUID.randomUUID()))
                            .doOnSubscribe(s -> delivery[0] = deliverRepeatedly(consumer, ban(user)))
                            .filter(ev -> ev.event() != null)
                            .take(Duration.ofSeconds(2)))
                    .expectNextCount(0)
                    .expectComplete()
                    .verify(Duration.ofSeconds(10));
        } finally {
            if (delivery[0] != null) {
                delivery[0].dispose();
            }
        }
    }
}
