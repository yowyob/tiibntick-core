package com.yowyob.tiibntick.core.delivery.application.service;

import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Relay storage watch: the early reminders are a courtesy that never blocks the end of storage")
class RelayStorageServiceTest {

    private final DeliveryRepository repository = mock(DeliveryRepository.class);
    private final RelayStorageService service = new RelayStorageService(repository, mock(DeliveryTransitionExecutor.class));

    @Test
    @DisplayName("a failing early reminder query counts zero instead of failing the whole watch (the expiry still runs)")
    void earlyReminderFailureIsContained() {
        when(repository.findRelayStorageEarlyReminderDue(any(), anyInt())).thenReturn(Flux.error(new IllegalStateException("column missing")));
        when(repository.findRelayStorageReminderDue(any(), anyInt())).thenReturn(Flux.empty());
        when(repository.findRelayStorageExpired(any(), anyInt())).thenReturn(Flux.empty());
        Instant now = Instant.now();

        assertThat(service.sendDueEarlyReminders(now).block()).isZero();
        assertThat(service.sendDueReminders(now).block()).isZero();
        assertThat(service.expireStorage(now).block()).isZero();
    }
}
