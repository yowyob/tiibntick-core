package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryStatusUpdateDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.DeliveryUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.service.DeliveryStatusApplicationService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-192 — the REST API reads the former name AT_RELAY_POINT as AT_RELAY_HUB; an unknown value stays a 400. */
@DisplayName("D-192 — AT_RELAY_POINT alias on PATCH /api/v1/deliveries/{id}/status")
class DeliveryStatusAliasWebTest {

    private final UUID deliveryId = UUID.randomUUID();
    private final UUID courier = UUID.randomUUID();
    private final DeliveryStatusApplicationService status = mock(DeliveryStatusApplicationService.class);

    private WebTestClient.ResponseSpec patch(String body) {
        TntSecurityContext ctx = TntSecurityContext.builder().userId(courier).build();
        when(status.assertCallerIsAssignedDeliveryPerson(eq(deliveryId), eq(courier))).thenReturn(Mono.empty());
        when(status.updateStatus(eq(deliveryId), any())).thenReturn(Mono.just(new Delivery()));
        return WebTestClient.bindToController(new GofpDeliveryController(mock(DeliveryUseCase.class), status))
                .controllerAdvice(new GlobalExceptionHandler())
                // the application decodes with Jackson 2 (TntWebFluxConfig), where @JsonDeserialize lives
                .httpMessageCodecs(c -> c.defaultCodecs().jackson2JsonDecoder(
                        new org.springframework.http.codec.json.Jackson2JsonDecoder(
                                new com.fasterxml.jackson.databind.ObjectMapper())))
                .argumentResolvers(cfg -> cfg.addCustomResolver(
                        new GofpDeliveryControllerOwnershipTest.FixedContextResolver(ctx)))
                .build()
                .patch().uri("/api/v1/deliveries/{id}/status", deliveryId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange();
    }

    @Test
    void formerName_isReadAsAtRelayHub() {
        patch("{\"status\":\"AT_RELAY_POINT\",\"relayPointId\":\"" + UUID.randomUUID() + "\"}").expectStatus().isOk();
        ArgumentCaptor<DeliveryStatusUpdateDTO> dto = ArgumentCaptor.forClass(DeliveryStatusUpdateDTO.class);
        verify(status).updateStatus(eq(deliveryId), dto.capture());
        assertThat(dto.getValue().getStatus()).isEqualTo(DeliveryStatus.AT_RELAY_HUB);
    }

    @Test
    void currentName_unchanged() {
        patch("{\"status\":\"AT_RELAY_HUB\",\"relayPointId\":\"" + UUID.randomUUID() + "\"}").expectStatus().isOk();
        ArgumentCaptor<DeliveryStatusUpdateDTO> dto = ArgumentCaptor.forClass(DeliveryStatusUpdateDTO.class);
        verify(status).updateStatus(eq(deliveryId), dto.capture());
        assertThat(dto.getValue().getStatus()).isEqualTo(DeliveryStatus.AT_RELAY_HUB);
    }

    @Test
    void unknownValue_400_explicit() {
        patch("{\"status\":\"TELEPORTED\"}").expectStatus().isBadRequest()
                .expectBody().jsonPath("$.message").value(m -> assertThat(String.valueOf(m)).contains("TELEPORTED"));
        verify(status, never()).updateStatus(any(), any());
    }
}
