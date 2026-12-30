package com.yowyob.tiibntick.core.notify.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.EventPayloads;
import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.application.port.out.IConsumedEventsPort;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.persistence.InMemoryConsumedEvents;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Tells a person that their standing or their identity verification changed (LA-3, D-290): consumes
 * {@code tnt.user.standing.changed} (restricted, suspended, banned, lifted) and {@code tnt.user.identity.changed}
 * (verified, rejected) and sends one message to that person through {@link INotifyUserUseCase} (the automatic sending
 * engine: rules, sobriety, retries). The text is a template rendered in the person's own language.
 *
 * <p>Each listener awaits its work, so a failure reaches the container (retries, then {@code tnt.dlq}). A replayed
 * event does not send twice: the event id is recorded once the message is handed over ({@link IConsumedEventsPort}).
 * The reason typed by the administrator is sent to the person only and never written to a log.
 */
@Component("notifyUserAccountEventConsumer")
public class UserAccountEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(UserAccountEventConsumer.class);

    private final INotifyUserUseCase notifier;
    private final ObjectMapper objectMapper;
    private final NotifyProperties properties;
    private final ReactiveListenerSupport listenerSupport;
    private final IConsumedEventsPort consumed;

    public UserAccountEventConsumer(INotifyUserUseCase notifier,
                                    @Qualifier("tntObjectMapper") ObjectMapper objectMapper,
                                    NotifyProperties properties,
                                    ObjectProvider<ReactiveListenerSupport> listenerSupport,
                                    ObjectProvider<IConsumedEventsPort> consumed) {
        this.notifier = notifier;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.listenerSupport = listenerSupport.getIfAvailable(ReactiveListenerSupport::withDefaultTimeout);
        this.consumed = consumed.getIfAvailable(InMemoryConsumedEvents::new);
    }

    @KafkaListener(topics = TntTopics.USER_STANDING_CHANGED,
            groupId = "${tnt.kafka.consumer.groups.notify:tnt-notify-core}",
            containerFactory = "notifyKafkaListenerContainerFactory")
    public void onStandingChanged(ConsumerRecord<String, String> record) {
        listenerSupport.await(handle(TntTopics.USER_STANDING_CHANGED, record.value(), UserAccountMessages::standing));
    }

    @KafkaListener(topics = TntTopics.USER_IDENTITY_CHANGED,
            groupId = "${tnt.kafka.consumer.groups.notify:tnt-notify-core}",
            containerFactory = "notifyKafkaListenerContainerFactory")
    public void onIdentityChanged(ConsumerRecord<String, String> record) {
        listenerSupport.await(handle(TntTopics.USER_IDENTITY_CHANGED, record.value(), UserAccountMessages::identity));
    }

    private Mono<Void> handle(String topic, String value,
                              BiFunction<JsonNode, String, Optional<UserNotification>> message) {
        return Mono.fromCallable(() -> EventPayloads.parse(objectMapper, value))
                .flatMap(event -> {
                    UUID eventId = UserAccountMessages.uuid(event, "eventId");
                    Mono<Boolean> seen = eventId == null ? Mono.just(false) : consumed.alreadyHandled(eventId);
                    return seen.flatMap(done -> {
                        if (done) {
                            log.debug("Event {} of {} already handled: no second message", eventId, topic);
                            return Mono.<Void>empty();
                        }
                        Optional<UserNotification> toSend = message.apply(event, properties.getKernel().getDefaultTenantId());
                        Mono<Void> sent = toSend.isEmpty() ? Mono.<Void>empty()
                                : notifier.notifyUser(toSend.get()).then();
                        return sent.then(eventId == null ? Mono.<Void>empty() : consumed.markHandled(eventId, topic));
                    });
                });
    }
}
