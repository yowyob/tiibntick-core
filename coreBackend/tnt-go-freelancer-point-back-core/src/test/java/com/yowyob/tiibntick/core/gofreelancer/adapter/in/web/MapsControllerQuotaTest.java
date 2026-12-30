package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.MapsService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.GeocodeMatch;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MapsControllerQuotaTest {

    private final MapsService maps = mock(MapsService.class);
    private final MapsController controller = new MapsController(maps);

    private static TntSecurityContext person(UUID id) {
        TntSecurityContext ctx = mock(TntSecurityContext.class);
        when(ctx.userId()).thenReturn(id);
        return ctx;
    }

    @Test
    void aPersonOverTheQuotaGets429WhileAnotherPersonIsNotAffected() {
        ReflectionTestUtils.setField(controller, "perMinute", 3);
        when(maps.geocode("douala")).thenReturn(Flux.empty());
        TntSecurityContext busy = person(UUID.randomUUID());
        for (int i = 0; i < 3; i++) {
            StepVerifier.create(controller.geocode("douala", busy)).verifyComplete();
        }
        StepVerifier.create(controller.geocode("douala", busy))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(429))
                .verify();
        StepVerifier.create(controller.geocode("douala", person(UUID.randomUUID()))).verifyComplete();
    }

    @Test
    void aCallWithoutAnIdentifiedPersonIsNeverCounted() {
        ReflectionTestUtils.setField(controller, "perMinute", 1);
        when(maps.geocode("x")).thenReturn(Flux.<GeocodeMatch>empty());
        for (int i = 0; i < 5; i++) {
            StepVerifier.create(controller.geocode("x", null)).verifyComplete();
        }
    }
}
