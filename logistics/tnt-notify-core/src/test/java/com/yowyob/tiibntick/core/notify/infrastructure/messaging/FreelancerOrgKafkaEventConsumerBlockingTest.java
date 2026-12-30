package com.yowyob.tiibntick.core.notify.infrastructure.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.out.IOrgRecipientPort;
import java.util.UUID;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Lot L7: the notification work is awaited; a failed send or an unreadable record reaches the container. */
class FreelancerOrgKafkaEventConsumerBlockingTest {

    private final INotifyUserUseCase notifier = mock(INotifyUserUseCase.class);
    private final IOrgRecipientPort recipients = mock(IOrgRecipientPort.class);
    private final UUID org = UUID.randomUUID();
    private final FreelancerOrgKafkaEventConsumer consumer = new FreelancerOrgKafkaEventConsumer(notifier, recipients,
            new ObjectMapper(), new NotifyProperties(), ReactiveListenerSupport.withDefaultTimeout());

    private static ConsumerRecord<String, String> record(String json) {
        return new ConsumerRecord<>("tnt.admin.freelancer_org.suspended", 0, 0L, "k", json);
    }

    @Test
    void theMessageIsHandedToTheEngineBeforeTheListenerReturns() {
        AtomicInteger sent = new AtomicInteger();
        when(recipients.ownerOf(org)).thenReturn(Mono.just(UUID.randomUUID()));
        when(notifier.notifyUser(any()))
                .thenAnswer(i -> Mono.fromRunnable(sent::incrementAndGet).then(Mono.empty()));

        consumer.handleOrgSuspended(record("{\"tenantId\":\"t\",\"orgId\":\"" + org + "\",\"reason\":\"r\"}"));

        assertThat(sent).hasValue(1);
    }

    @Test
    void aFailedSendOrAnUnreadableRecordReachesTheContainer() {
        when(recipients.ownerOf(org)).thenReturn(Mono.just(UUID.randomUUID()));
        when(notifier.notifyUser(any())).thenReturn(Mono.error(new IllegalStateException("gateway down")));
        assertThatThrownBy(() -> consumer.handleOrgUnsuspended(record("{\"tenantId\":\"t\",\"orgId\":\"" + org + "\"}")))
                .hasMessageContaining("gateway down");
        assertThatThrownBy(() -> consumer.handleKycRejected(record("not json"))).isNotNull();
    }
}
