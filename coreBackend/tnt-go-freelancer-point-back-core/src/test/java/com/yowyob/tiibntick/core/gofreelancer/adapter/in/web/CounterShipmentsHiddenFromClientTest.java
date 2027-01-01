package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AnnouncementUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointShipmentRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.service.AnnouncementAccessGuard;
import com.yowyob.tiibntick.core.gofreelancer.application.service.CounterShipmentMask;
import com.yowyob.tiibntick.core.gofreelancer.application.service.FreelancerWhereaboutsResolver;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * D-422 — what was taken at a relay point counter belongs to that point: it is not in the client lists of the person who typed
 * it (their GO profile), but the couriers still see it among the open announcements.
 */
@DisplayName("Counter shipments: hidden from the client profile, visible to couriers")
class CounterShipmentsHiddenFromClientTest {

    private final UUID me = UUID.randomUUID();
    private final UUID mine = UUID.randomUUID();
    private final UUID atCounter = UUID.randomUUID();
    private final AnnouncementUseCase useCase = mock(AnnouncementUseCase.class);

    private static AnnouncementResponseDTO announcement(UUID id) {
        AnnouncementResponseDTO a = new AnnouncementResponseDTO();
        a.setId(id);
        return a;
    }

    private WebTestClient client() {
        GofpRelayPointShipmentRepository links = mock(GofpRelayPointShipmentRepository.class);
        when(links.announcementIdsLinkedAmong(any())).thenReturn(Flux.just(atCounter));
        AnnouncementAccessGuard guard = mock(AnnouncementAccessGuard.class);
        when(guard.clientIdFor(any(), any())).thenReturn(Mono.just(me));
        when(guard.canSeeFullDetails(any(), any())).thenReturn(Mono.just(true));
        when(useCase.getAnnouncementsByClientId(me)).thenReturn(Flux.just(announcement(mine), announcement(atCounter)));
        when(useCase.getNearbyAnnouncements(any())).thenReturn(Flux.just(announcement(mine), announcement(atCounter)));
        when(useCase.getNearbyAnnouncementsFor(any(), any())).thenCallRealMethod();
        FreelancerWhereaboutsResolver whereabouts = mock(FreelancerWhereaboutsResolver.class);
        when(whereabouts.resolve(any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(new com.yowyob.tiibntick.core.gofreelancer.application.port.in.query.NearbyCriteria(
                        4.05, 9.76, 15, null)));
        var controller = new AnnouncementController(useCase, whereabouts, guard,
                new CounterShipmentMask(links));
        TntSecurityContext ctx = TntSecurityContext.builder().userId(me).build();
        return WebTestClient.bindToController(controller)
                .argumentResolvers(cfg -> cfg.addCustomResolver(new NearbyAnnouncementsRouteTest.Fixed(ctx))).build();
    }

    @Test
    @DisplayName("GET /mine and /client/{id}: the announcement taken at a counter is left out")
    void clientListsLeaveItOut() {
        WebTestClient client = client();   // stubbed once: a second stubbing would call the real default method
        for (String uri : new String[] {"/api/announcements/mine", "/api/announcements/client/" + me}) {
            client.get().uri(uri).exchange().expectStatus().isOk().expectBody()
                    .jsonPath("$.length()").isEqualTo(1).jsonPath("$[0].id").isEqualTo(mine.toString());
        }
    }

    @Test
    @DisplayName("GET /nearby (the courier's view): both announcements are there, the counter one too")
    void couriersStillSeeIt() {
        client().get().uri("/api/announcements/nearby?lat=4.05&lng=9.76").exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.length()").isEqualTo(2);
    }
}
