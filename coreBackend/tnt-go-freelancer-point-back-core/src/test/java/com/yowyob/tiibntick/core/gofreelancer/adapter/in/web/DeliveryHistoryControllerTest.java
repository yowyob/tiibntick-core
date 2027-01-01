package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryProofRepository;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryStatusJournal;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryStatusJournal.Change;
import com.yowyob.tiibntick.core.delivery.domain.model.entity.DeliveryProofRecord;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryTrackingDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.DeliveryUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.service.DeliveryStatusApplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-418 — the chain of states of the delivery of an announcement, for the people who may follow it. */
@DisplayName("Delivery history — the chain of states of an announcement's delivery")
class DeliveryHistoryControllerTest {

    static final UUID ANNOUNCEMENT = UUID.randomUUID();
    static final UUID DELIVERY = UUID.randomUUID();
    static final UUID COURIER = UUID.randomUUID();

    private final DeliveryStatusApplicationService access = mock(DeliveryStatusApplicationService.class);
    private final DeliveryUseCase deliveries = mock(DeliveryUseCase.class);
    private final DeliveryStatusJournal journal = mock(DeliveryStatusJournal.class);
    private final DeliveryProofRepository proofs = mock(DeliveryProofRepository.class);

    @BeforeEach
    void setUp() {
        when(access.assertCallerCanReadDeliveryOfAnnouncement(any(), any())).thenReturn(Mono.empty());
        DeliveryTrackingDTO dto = new DeliveryTrackingDTO();
        dto.setDeliveryId(DELIVERY);
        dto.setStatus(DeliveryStatus.DELIVERED);
        when(deliveries.trackDelivery(ANNOUNCEMENT)).thenReturn(Mono.just(dto));
        Instant t0 = Instant.parse("2027-01-01T08:00:00Z");
        when(journal.history(DELIVERY)).thenReturn(Flux.just(
                new Change(UUID.randomUUID(), DELIVERY, null, "CREATED", t0, null, 0, null, null, false, null,
                        new BigDecimal("2500.00"), "XAF"),
                new Change(UUID.randomUUID(), DELIVERY, "CREATED", "ASSIGNED", t0.plusSeconds(60), COURIER, 0, null, null,
                        false, null, new BigDecimal("2500.00"), "XAF"),
                new Change(UUID.randomUUID(), DELIVERY, "ASSIGNED", "DELIVERED", t0.plusSeconds(3600), COURIER, 1, null,
                        null, false, null, new BigDecimal("2500.00"), "XAF")));
        when(proofs.findByDeliveryId(DELIVERY)).thenReturn(Mono.just(new DeliveryProofRecord(UUID.randomUUID(), null, DELIVERY,
                null, "/files/photo.jpg", null, null, "/files/sign.png", null, null, 3.86, 11.52, COURIER, "CORE",
                t0.plusSeconds(3590), false, null, null)));
    }

    private WebTestClient client() {
        TntSecurityContext ctx = TntSecurityContext.builder().userId(UUID.randomUUID()).tenantId(UUID.randomUUID())
                .authenticated(true).roles(Set.of()).build();
        return WebTestClient.bindToController(new DeliveryHistoryController(access, deliveries, journal, proofs))
                .controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new RelayPointAccessControllerTest.FixedContextResolver(ctx)))
                .build();
    }

    @Test
    @DisplayName("the steps come oldest first, each with its context; the hand-over proof is on the delivered step only")
    void chainOfStates() {
        client().get().uri("/api/v1/deliveries/tracking/announcement/" + ANNOUNCEMENT + "/history")
                .exchange().expectStatus().isOk()
                .expectBody()
                .jsonPath("$.deliveryId").isEqualTo(DELIVERY.toString())
                .jsonPath("$.currentStatus").isEqualTo("DELIVERED")
                .jsonPath("$.steps.length()").isEqualTo(3)
                .jsonPath("$.steps[0].status").isEqualTo("CREATED")
                .jsonPath("$.steps[0].from").doesNotExist()
                .jsonPath("$.steps[1].status").isEqualTo("ASSIGNED")
                .jsonPath("$.steps[1].courierId").isEqualTo(COURIER.toString())
                .jsonPath("$.steps[1].proof").doesNotExist()
                .jsonPath("$.steps[2].status").isEqualTo("DELIVERED")
                .jsonPath("$.steps[2].attempts").isEqualTo(1)
                .jsonPath("$.steps[2].amount").isEqualTo(2500.0)
                .jsonPath("$.steps[2].proof.photoUrl").isEqualTo("/files/photo.jpg")
                .jsonPath("$.steps[2].proof.latitude").isEqualTo(3.86);
    }

    @Test
    @DisplayName("somebody who may not follow this announcement gets a 403 and nothing is read")
    void refusedWithoutAccess() {
        when(access.assertCallerCanReadDeliveryOfAnnouncement(any(), any()))
                .thenReturn(Mono.error(new AccessDeniedException("not a party")));
        client().get().uri("/api/v1/deliveries/tracking/announcement/" + ANNOUNCEMENT + "/history")
                .exchange().expectStatus().isForbidden();
        verifyNoInteractions(journal, proofs);
    }

    @Test
    @DisplayName("an announcement with no delivery yet has no history: 404, the journal is not read")
    void noDeliveryYet() {
        DeliveryTrackingDTO none = new DeliveryTrackingDTO();
        when(deliveries.trackDelivery(ANNOUNCEMENT)).thenReturn(Mono.just(none));
        client().get().uri("/api/v1/deliveries/tracking/announcement/" + ANNOUNCEMENT + "/history")
                .exchange().expectStatus().isNotFound();
        verify(journal, never()).history(any());
    }
}
