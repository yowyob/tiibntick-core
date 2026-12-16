package com.yowyob.tiibntick.core.delivery.application.service;

import com.yowyob.tiibntick.core.delivery.application.port.out.AdminNameDirectoryPort;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryThresholdsPort;
import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort;
import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort.ParcelFilter;
import com.yowyob.tiibntick.core.delivery.domain.exception.AnnouncementNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MarketAdminServiceTest {

    private final MarketAdminQueryPort query = mock(MarketAdminQueryPort.class);
    private final DeliveryThresholdsPort thresholds = mock(DeliveryThresholdsPort.class);
    private final MarketAdminService service = new MarketAdminService(query, thresholds);

    @Test
    void pageSizeIsClampedTheStatusIsNormalisedAndTheTotalComesBack() {
        when(query.listAnnouncements(any(), any(), any(), any(), anyInt(), anyLong())).thenReturn(Flux.empty());
        when(query.countAnnouncements(any(), any(), any(), any())).thenReturn(Mono.just(7L));
        StepVerifier.create(service.announcements(" published ", null, null, null, 2, 10_000))
                .assertNext(p -> assertThat(p.items()).isEmpty()).verifyComplete();
        StepVerifier.create(service.announcements(" published ", null, null, null, 2, 10_000))
                .assertNext(p -> assertThat(p.total()).isEqualTo(7L)).verifyComplete();
        verify(query, org.mockito.Mockito.atLeastOnce())
                .listAnnouncements(eq("PUBLISHED"), eq(null), eq(null), eq(null), eq(100), eq(200L));
    }

    @Test
    void aBlankStatusIsNoFilterAndANegativePageIsTheFirst() {
        when(query.listDeliveries(any(), any(), any(), any(), any(), any(), anyInt(), anyLong()))
                .thenReturn(Flux.empty());
        when(query.countDeliveries(any(), any(), any(), any(), any(), any())).thenReturn(Mono.just(0L));
        StepVerifier.create(service.deliveries("  ", null, null, null, null, "  ", -3, 0))
                .assertNext(p -> assertThat(p.items()).isEmpty()).verifyComplete();
        verify(query).listDeliveries(eq(null), eq(null), eq(null), eq(null), eq(null), eq(null), eq(1), eq(0L));
    }

    @Test
    void theSearchTextIsTrimmedAndPassedToTheListAndToItsCount() {
        when(query.listDeliveries(any(), any(), any(), any(), any(), any(), anyInt(), anyLong()))
                .thenReturn(Flux.empty());
        when(query.countDeliveries(any(), any(), any(), any(), any(), any())).thenReturn(Mono.just(0L));
        StepVerifier.create(service.deliveries(null, null, null, null, "TNT-1", " tnt-2026 ", 0, 20))
                .expectNextCount(1).verifyComplete();
        verify(query).listDeliveries(eq(null), eq(null), eq(null), eq(null), eq("TNT-1"), eq("tnt-2026"), eq(20),
                eq(0L));
        verify(query).countDeliveries(eq(null), eq(null), eq(null), eq(null), eq("TNT-1"), eq("tnt-2026"));
    }

    @Test
    void anUnknownAnnouncementOrDeliveryIs404() {
        UUID id = UUID.randomUUID();
        when(query.getAnnouncement(id)).thenReturn(Mono.empty());
        when(query.getDelivery(id)).thenReturn(Mono.empty());
        StepVerifier.create(service.announcement(id)).expectError(AnnouncementNotFoundException.class).verify();
        StepVerifier.create(service.delivery(id)).expectError(DeliveryNotFoundException.class).verify();
    }

    @Test
    void statsSumTheCountsOfEveryStatus() {
        when(query.countAnnouncementsByStatus()).thenReturn(Mono.just(Map.of("PUBLISHED", 2L, "CANCELLED", 1L)));
        when(query.countDeliveriesByStatus()).thenReturn(Mono.just(Map.of("DELIVERED", 5L)));
        StepVerifier.create(service.stats()).assertNext(m -> {
            assertThat(m).containsEntry("announcementsTotal", 3L).containsEntry("deliveriesTotal", 5L);
        }).verifyComplete();
    }

    @Test
    void theRowsCarryReadableNamesWhenADirectoryIsWired() {
        UUID sender = UUID.randomUUID(), courier = UUID.randomUUID(), relay = UUID.randomUUID();
        Map<String, Object> row = new java.util.LinkedHashMap<>();
        row.put("id", UUID.randomUUID());
        row.put("sender_id", sender);
        row.put("delivery_person_id", courier);
        row.put("relay_hub_id", relay);
        when(query.listDeliveries(any(), any(), any(), any(), any(), any(), anyInt(), anyLong()))
                .thenReturn(Flux.just(row));
        when(query.countDeliveries(any(), any(), any(), any(), any(), any())).thenReturn(Mono.just(1L));
        AdminNameDirectoryPort directory = ids -> Mono.just(Map.of(sender, "Awa Nji", courier, "Paul Ebogo"));
        service.setNames(directory);
        StepVerifier.create(service.deliveries(null, null, null, null, null, null, 0, 20)).assertNext(p -> {
            Map<String, Object> out = p.items().get(0);
            assertThat(out).containsEntry("sender_name", "Awa Nji").containsEntry("delivery_person_name", "Paul Ebogo");
            assertThat(out).containsKey("relay_name").containsEntry("relay_name", null);
        }).verifyComplete();
    }

    @Test
    void aFailingDirectoryNeverFailsAList() {
        UUID sender = UUID.randomUUID();
        when(query.listDeliveries(any(), any(), any(), any(), any(), any(), anyInt(), anyLong()))
                .thenReturn(Flux.just(Map.of("sender_id", sender)));
        when(query.countDeliveries(any(), any(), any(), any(), any(), any())).thenReturn(Mono.just(1L));
        service.setNames(ids -> Mono.error(new IllegalStateException("directory down")));
        StepVerifier.create(service.deliveries(null, null, null, null, null, null, 0, 20))
                .assertNext(p -> assertThat(p.items()).hasSize(1)).verifyComplete();
    }

    @Test
    void anUnknownParcelIs404() {
        UUID id = UUID.randomUUID();
        when(query.getParcel(id)).thenReturn(Mono.empty());
        StepVerifier.create(service.parcel(id)).expectErrorSatisfies(e -> assertThat(
                ((ResponseStatusException) e).getStatusCode().value()).isEqualTo(404)).verify();
    }

    @Test
    void aParcelUnderDisputeOffersThreeActionsEachCarriedByItsDispute() {
        UUID parcel = UUID.randomUUID(), dispute = UUID.randomUUID();
        Map<String, Object> row = Map.of("id", parcel, "status", "UNDER_DISPUTE", "open_dispute_id", dispute);
        when(query.getParcel(parcel)).thenReturn(Mono.just(row));
        when(query.deliveriesOfParcel(parcel)).thenReturn(Flux.empty());
        when(query.incidentsOfParcel(parcel)).thenReturn(Flux.just(Map.of("id", "inc-1", "type", "DAMAGE")));
        when(query.disputesOfParcel(parcel)).thenReturn(Flux.just(Map.of("id", dispute, "reference", "DSP-1")));
        StepVerifier.create(service.parcel(parcel)).assertNext(p -> {
            assertThat((List<?>) p.get("incidents")).hasSize(1);
            assertThat((List<?>) p.get("disputes")).hasSize(1);
            List<?> actions = (List<?>) p.get("allowed_actions");
            assertThat(actions).hasSize(3);
            @SuppressWarnings("unchecked") Map<String, Object> first = (Map<String, Object>) actions.get(0);
            assertThat(first).containsEntry("via", "dispute").containsEntry("dispute_id", dispute);
        }).verifyComplete();
    }

    @Test
    void aParcelWithoutDisputeOffersNoActionAndTheActionRoutesRefuse() {
        UUID parcel = UUID.randomUUID();
        when(query.getParcel(parcel)).thenReturn(Mono.just(Map.of("id", parcel, "status", "IN_TRANSIT")));
        when(query.deliveriesOfParcel(parcel)).thenReturn(Flux.empty());
        when(query.incidentsOfParcel(parcel)).thenReturn(Flux.empty());
        when(query.disputesOfParcel(parcel)).thenReturn(Flux.empty());
        StepVerifier.create(service.parcel(parcel))
                .assertNext(p -> assertThat((List<?>) p.get("allowed_actions")).isEmpty()).verifyComplete();
        StepVerifier.create(service.parcelAction(parcel, "declare_lost", "colis introuvable"))
                .expectErrorSatisfies(e -> {
                    ResponseStatusException r = (ResponseStatusException) e;
                    assertThat(r.getStatusCode().value()).isEqualTo(409);
                    assertThat(r.getReason()).startsWith("TRANSITION_NOT_PERMITTED");
                }).verify();
    }

    @Test
    void anActionOnAParcelUnderDisputeSendsToItsDisputeAndNeedsAReasonAndAKnownAction() {
        UUID parcel = UUID.randomUUID(), dispute = UUID.randomUUID();
        when(query.getParcel(parcel)).thenReturn(Mono.just(
                Map.of("id", parcel, "status", "UNDER_DISPUTE", "open_dispute_id", dispute)));
        when(query.deliveriesOfParcel(parcel)).thenReturn(Flux.empty());
        when(query.incidentsOfParcel(parcel)).thenReturn(Flux.empty());
        when(query.disputesOfParcel(parcel)).thenReturn(Flux.empty());
        StepVerifier.create(service.parcelAction(parcel, "order_return", "retour demandé"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getReason())
                        .startsWith("RESOLVE_THROUGH_DISPUTE").contains(dispute.toString())).verify();
        StepVerifier.create(service.parcelAction(parcel, "order_return", " "))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value())
                        .isEqualTo(400)).verify();
        StepVerifier.create(service.parcelAction(parcel, "burn", "x"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value())
                        .isEqualTo(400)).verify();
    }

    @Test
    void theSupportQueueKnowsThreeTypesAndRefusesTheOthers() {
        when(thresholds.forAgency(any())).thenReturn(Mono.just(new DeliveryThresholdsPort.Thresholds(3, 2, 2)));
        when(query.listParcels(any(), anyInt(), anyLong())).thenReturn(Flux.empty());
        when(query.countParcels(any())).thenReturn(Mono.just(4L));
        StepVerifier.create(service.supportQueue("return_blocked", 0, 20))
                .assertNext(p -> assertThat(p.total()).isEqualTo(4L)).verifyComplete();
        verify(query).listParcels(eq(new ParcelFilter(null, null, null, null, null, null, 2)), eq(20), eq(0L));
        StepVerifier.create(service.supportQueue("nonsense", 0, 20)).expectError(ResponseStatusException.class)
                .verify();
    }

    @Test
    void parcelStatsCountBlockedReturnsAgainstTheThreshold() {
        when(thresholds.forAgency(any())).thenReturn(Mono.just(new DeliveryThresholdsPort.Thresholds(3, 2, 2)));
        when(query.countParcelsByStatus()).thenReturn(Mono.just(Map.of("DELIVERED", 3L, "RETURN_REQUESTED", 2L)));
        when(query.countBlockedReturns(2)).thenReturn(Mono.just(1L));
        StepVerifier.create(service.parcelStats()).assertNext(m -> assertThat(m).containsEntry("total", 5L)
                .containsEntry("blocked_returns", 1L).containsEntry("max_failed_returns", 2)).verifyComplete();
    }
}
