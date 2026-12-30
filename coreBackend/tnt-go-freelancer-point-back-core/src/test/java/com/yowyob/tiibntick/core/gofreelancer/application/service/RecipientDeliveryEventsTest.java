package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Left at the relay: who is told, once per event (D-315 Q5)")
class RecipientDeliveryEventsTest {

    private final UUID tenant = UUID.randomUUID(), deliveryId = UUID.randomUUID(), needId = UUID.randomUUID(),
            hub = UUID.randomUUID();
    private final DeliveryRepository deliveries = mock(DeliveryRepository.class);
    private final IDeliveryNeedRepository needs = mock(IDeliveryNeedRepository.class);
    private final GofpRelayPointRepository relays = mock(GofpRelayPointRepository.class);
    private final RecipientNotificationService notifications = mock(RecipientNotificationService.class);
    private final RecipientDeliveryEvents events = new RecipientDeliveryEvents(deliveries, needs, relays, notifications);
    private final DeliveryNeed need = DeliveryNeed.builder().id(needId).userId(UUID.randomUUID()).build();
    private final Instant until = Instant.parse("2026-12-30T10:00:00Z");

    @BeforeEach
    void setUp() {
        Delivery delivery = new Delivery();
        delivery.setId(deliveryId);
        delivery.setDeliveryNeedId(needId);
        when(deliveries.findById(deliveryId)).thenReturn(Mono.just(delivery));
        when(needs.findById(needId)).thenReturn(Mono.just(need));
        GofpRelayPoint relay = new GofpRelayPoint();
        relay.setName("Relais Bastos");
        when(relays.findByCoreRelayPointId(hub)).thenReturn(Mono.just(relay));
        when(notifications.onHeldAtRelay(any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyBoolean()))
                .thenReturn(Mono.empty());
        when(notifications.onAttemptResult(any(), any(), any(), any())).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("the relay's name and the end date reach the notice; the same event twice is told once")
    void waiting() {
        UUID eventId = UUID.randomUUID();
        assertThat(events.onWaitingAtRelay(eventId, deliveryId, tenant, hub, until, false).block()).isEqualTo(1);
        verify(notifications).onHeldAtRelay(eq(tenant), eq(need), any(), eq("Relais Bastos"), eq(until), eq(false));
        assertThat(events.onWaitingAtRelay(eventId, deliveryId, tenant, hub, until, false).block()).isZero();
        verify(notifications, org.mockito.Mockito.times(1)).onHeldAtRelay(any(), any(), any(), any(), any(),
                org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    @DisplayName("a return is told as a failure for good; a delivery without a need says nothing")
    void returnedAndUnknown() {
        assertThat(events.onReturned(UUID.randomUUID(), deliveryId, tenant).block()).isEqualTo(1);
        verify(notifications).onAttemptResult(eq(tenant), eq(need), any(), eq("FAILED"));

        UUID other = UUID.randomUUID();
        when(deliveries.findById(other)).thenReturn(Mono.empty());
        assertThat(events.onReturned(UUID.randomUUID(), other, tenant).block()).isZero();
        verify(notifications, never()).onAttemptResult(any(), eq(null), any(), any());
    }

    @Test
    @DisplayName("an event whose handling failed is handled again when Kafka redelivers it, not skipped as a duplicate")
    void failedEventIsHandledOnRedelivery() {
        UUID eventId = UUID.randomUUID();
        when(needs.findById(needId)).thenReturn(Mono.error(new IllegalStateException("db down")), Mono.just(need));
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> events.onWaitingAtRelay(eventId, deliveryId, tenant, hub, until, false).block())
                .hasMessageContaining("db down");
        assertThat(events.onWaitingAtRelay(eventId, deliveryId, tenant, hub, until, false).block()).isEqualTo(1);
        verify(notifications).onHeldAtRelay(eq(tenant), eq(need), any(), eq("Relais Bastos"), eq(until), eq(false));
    }
}
