package com.yowyob.tiibntick.core.actor.adapter.in.kafka;

import com.yowyob.tiibntick.core.auth.adapter.in.web.AccountGateWebFilter;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.UUID;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** IDF-015: another instance's sanction drops the person from this instance's standing cache. */
class GateCacheKafkaInvalidationListenerTest {

    @SuppressWarnings("unchecked")
    private final ObjectProvider<AccountGateWebFilter> provider = mock(ObjectProvider.class);
    private final AccountGateWebFilter gate = mock(AccountGateWebFilter.class);
    private final GateCacheKafkaInvalidationListener listener = new GateCacheKafkaInvalidationListener(provider);

    GateCacheKafkaInvalidationListenerTest() {
        doAnswer(inv -> {
            inv.<Consumer<AccountGateWebFilter>>getArgument(0).accept(gate);
            return null;
        }).when(provider).ifAvailable(any());
    }

    @Test
    void aStandingEventEvictsThePersonFromTheLocalCache() {
        UUID user = UUID.randomUUID();
        listener.onStandingChanged(new ConsumerRecord<>("tnt.user.standing.changed", 0, 0L, user.toString(),
                "{\"userId\":\"" + user + "\",\"from\":\"ACTIVE\",\"to\":\"BANNED\"}"));
        verify(gate).invalidate(user);
    }

    @Test
    void anUnreadableOrIncompleteEventIsIgnoredWithoutFailingTheContainer() {
        listener.onStandingChanged(new ConsumerRecord<>("tnt.user.standing.changed", 0, 1L, "k", "not json"));
        listener.onStandingChanged(new ConsumerRecord<>("tnt.user.standing.changed", 0, 2L, "k", "{\"to\":\"BANNED\"}"));
        listener.onStandingChanged(new ConsumerRecord<>("tnt.user.standing.changed", 0, 3L, "k", "{\"userId\":\"nope\"}"));
        verify(gate, never()).invalidate(any());
    }
}
