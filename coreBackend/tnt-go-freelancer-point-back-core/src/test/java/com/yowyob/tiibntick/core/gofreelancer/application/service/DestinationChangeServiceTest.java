package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DestinationChangeRequestStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DestinationChangeRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Change of place after the pickup: who answers, once, and what is stored (D-342)")
class DestinationChangeServiceTest {

    private final DestinationChangeRequestStore requests = mock(DestinationChangeRequestStore.class);
    private final ParcelParties parties = mock(ParcelParties.class);
    private final com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort notifications =
            mock(com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort.class);
    private final com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort core =
            mock(com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort.class);
    private final com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository needs =
            mock(com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository.class);
    private final com.yowyob.tiibntick.core.gofreelancer.application.port.in.AddressUseCase addresses =
            mock(com.yowyob.tiibntick.core.gofreelancer.application.port.in.AddressUseCase.class);
    private final com.yowyob.tiibntick.core.gofreelancer.application.port.out.RecipientChangeJournalPort journal =
            mock(com.yowyob.tiibntick.core.gofreelancer.application.port.out.RecipientChangeJournalPort.class);
    private final RecipientNotificationService recipientNotices = mock(RecipientNotificationService.class);
    private final DestinationChangeService service = new DestinationChangeService(
            mock(DeliveryNeedApplicationService.class), needs,
            parties, requests, addresses,
            mock(com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository.class),
            mock(com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository.class),
            mock(CourierCardService.class), mock(DestinationChangePricing.class), core,
            journal,
            recipientNotices, notifications, mock(org.springframework.beans.factory.ObjectProvider.class));

    private final UUID tenant = UUID.randomUUID(), sender = UUID.randomUUID(), courier = UUID.randomUUID(),
            needId = UUID.randomUUID(), requestId = UUID.randomUUID();

    private DestinationChangeRequest pending() {
        return new DestinationChangeRequest(requestId, needId, UUID.randomUUID(), sender, courier, Instant.now(),
                DestinationChangeRequest.ADDRESS, UUID.randomUUID(), null, "Bastos, Yaoundé", "AFTER_PICKUP",
                BigDecimal.ONE, BigDecimal.ONE, new BigDecimal("200"), "XAF", "x", DestinationChangeRequest.PENDING,
                Instant.now().plusSeconds(600), null);
    }

    @Test
    @DisplayName("a courier who is no longer the elected one cannot accept: the request lapses and nothing moves")
    void replacedCourierCannotAccept() {
        DestinationChangeRequest r = pending();
        when(requests.findById(requestId)).thenReturn(Mono.just(r));
        ParcelParties.Context ctx = new ParcelParties.Context(null, null, sender, UUID.randomUUID(), null, java.util.List.of());
        when(parties.ofAnyId(needId)).thenReturn(Mono.just(ctx));
        when(requests.move(eq(requestId), eq(DestinationChangeRequest.PENDING), eq(DestinationChangeRequest.EXPIRED), any()))
                .thenReturn(Mono.just(true));
        when(notifications.notifyUser(any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());

        assertThatThrownBy(() -> service.respond(tenant, requestId, courier, true).block())
                .isInstanceOf(CodedStatusException.class).hasMessageContaining("plus le livreur");
        verify(requests, never()).move(any(), eq(DestinationChangeRequest.PENDING), eq(DestinationChangeRequest.ACCEPTED), any());
        verify(core, never()).redirect(any(), any(), any());
    }

    private ParcelParties.Context openParcel(com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed need) {
        var delivery = new com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery();
        delivery.setId(UUID.randomUUID());
        return new ParcelParties.Context(delivery, need, sender, courier, null, java.util.List.of());
    }

    private void acceptPath(DestinationChangeRequest r, ParcelParties.Context ctx) {
        when(requests.findById(requestId)).thenReturn(Mono.just(r));
        when(parties.ofAnyId(needId)).thenReturn(Mono.just(ctx));
        when(requests.move(eq(requestId), any(), any(), any())).thenReturn(Mono.just(true));
        var dto = mock(com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO.class);
        when(addresses.getAddressById(r.newAddressId())).thenReturn(Mono.just(dto));
        when(journal.record(any())).thenReturn(Mono.empty());
        when(notifications.notifyUser(any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("GOFP-010: when the core refuses the new place the need is not changed and the request is put back to pending")
    void coreRefusalLeavesTheNeedUntouched() {
        DestinationChangeRequest r = pending();
        var need = new com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed();
        UUID oldAddress = UUID.randomUUID();
        need.setId(needId);
        need.setDeliveryAddressId(oldAddress);
        acceptPath(r, openParcel(need));
        when(core.redirect(any(), any(), any())).thenReturn(Mono.error(new IllegalStateException("core says no")));
        when(recipientNotices.onPlaceChanged(any(), any(), any(), any())).thenReturn(Mono.empty());

        assertThatThrownBy(() -> service.respond(tenant, requestId, courier, true).block()).hasMessageContaining("core says no");

        assertThat(need.getDeliveryAddressId()).isEqualTo(oldAddress);
        verify(needs, never()).save(any());
        verify(journal, never()).record(any());
        verify(requests).move(eq(requestId), eq(DestinationChangeRequest.ACCEPTED), eq(DestinationChangeRequest.PENDING), any());
    }

    @Test
    @DisplayName("GOFP-010: once the core has the new place, the need follows and the journal keeps the real 'before'")
    void needFollowsTheCore() {
        DestinationChangeRequest r = pending();
        var need = new com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed();
        UUID oldAddress = UUID.randomUUID();
        need.setId(needId);
        need.setDeliveryAddressId(oldAddress);
        acceptPath(r, openParcel(need));
        when(core.redirect(any(), any(), any())).thenReturn(Mono.just(mock(com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort.CoreDeliveryState.class)));
        when(needs.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(recipientNotices.onPlaceChanged(any(), any(), any(), any())).thenReturn(Mono.empty());

        service.respond(tenant, requestId, courier, true).block();

        assertThat(need.getDeliveryAddressId()).isEqualTo(r.newAddressId());
        var line = org.mockito.ArgumentCaptor.forClass(com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientChange.class);
        verify(journal).record(line.capture());
        assertThat(line.getValue().beforeSnapshot()).contains(oldAddress.toString());
    }

    @Test
    @DisplayName("another courier cannot answer someone else's request")
    void strangerCannotAnswer() {
        when(requests.findById(requestId)).thenReturn(Mono.just(pending()));
        assertThatThrownBy(() -> service.respond(tenant, requestId, UUID.randomUUID(), true).block())
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }

    @Test
    @DisplayName("texts longer than their columns are cut, never sent to the database as they are")
    void clipsToTheColumns() {
        assertThat(DestinationChangeService.clip("x".repeat(400), DestinationChangeService.PLACE_LABEL_MAX)).hasSize(300);
        assertThat(DestinationChangeService.clip("court", 300)).isEqualTo("court");
        assertThat(DestinationChangeService.clip(null, 300)).isNull();
    }
}
