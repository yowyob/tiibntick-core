package com.yowyob.tiibntick.core.delivery.application.service;

import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort;
import com.yowyob.tiibntick.core.delivery.domain.exception.AnnouncementNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MarketAdminServiceTest {

    private final MarketAdminQueryPort query = mock(MarketAdminQueryPort.class);
    private final MarketAdminService service = new MarketAdminService(query);

    @Test
    void pageSizeIsClampedAndTheStatusIsNormalised() {
        when(query.listAnnouncements(any(), any(), any(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyLong())).thenReturn(Flux.empty());

        StepVerifier.create(service.announcements(" published ", null, null, 2, 10_000)).expectNext(List.of())
                .verifyComplete();

        verify(query).listAnnouncements(eq("PUBLISHED"), eq(null), eq(null), eq(100), eq(200L));
    }

    @Test
    void aBlankStatusIsNoFilterAndANegativePageIsTheFirst() {
        when(query.listDeliveries(any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyLong())).thenReturn(Flux.empty());

        StepVerifier.create(service.deliveries("  ", null, null, null, null, -3, 0)).expectNext(List.of())
                .verifyComplete();

        verify(query).listDeliveries(eq(null), eq(null), eq(null), eq(null), eq(null), eq(1), eq(0L));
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
}
