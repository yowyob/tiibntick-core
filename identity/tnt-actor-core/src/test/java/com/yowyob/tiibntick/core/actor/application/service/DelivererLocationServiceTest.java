package com.yowyob.tiibntick.core.actor.application.service;

import com.yowyob.tiibntick.core.actor.application.command.UpdateActorLocationCommand;
import com.yowyob.tiibntick.core.actor.application.port.out.IActorEventPublisher;
import com.yowyob.tiibntick.core.actor.application.port.out.IDelivererRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IFreelancerRepository;
import com.yowyob.tiibntick.core.actor.domain.model.ActorType;
import com.yowyob.tiibntick.core.actor.domain.model.LocationSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** BOOT-017: a position is announced only for a profile that exists. */
@DisplayName("Position de l'acteur — événement seulement si le profil existe")
class DelivererLocationServiceTest {

    IDelivererRepository deliverers = mock(IDelivererRepository.class);
    IFreelancerRepository freelancers = mock(IFreelancerRepository.class);
    IActorEventPublisher events = mock(IActorEventPublisher.class);
    DelivererLocationService service = new DelivererLocationService(deliverers, freelancers, events);

    @Test
    void noProfileMeansNoEvent() {
        UUID t = UUID.randomUUID(), a = UUID.randomUUID();
        when(freelancers.updateLocation(any(), any(), any())).thenReturn(Mono.just(false));
        StepVerifier.create(service.updateLocation(
                new UpdateActorLocationCommand(t, a, ActorType.FREELANCER, 4.0, 9.0, null, LocationSource.GPS)))
                .verifyComplete();
        verify(freelancers, never()).save(any());
        verify(deliverers, never()).updateLocation(any(), any(), any());
        verifyNoInteractions(events);
    }

    @Test
    void anExistingProfileGetsOnlyItsPositionWrittenAndTheEventIsSent() {
        UUID t = UUID.randomUUID(), a = UUID.randomUUID();
        when(deliverers.updateLocation(any(), any(), any())).thenReturn(Mono.just(true));
        when(events.publishLocationUpdated(any())).thenReturn(Mono.empty());
        StepVerifier.create(service.updateLocation(
                new UpdateActorLocationCommand(t, a, ActorType.PERMANENT_DELIVERER, 4.0, 9.0, 5.0, LocationSource.GPS)))
                .verifyComplete();
        verify(deliverers).updateLocation(any(), any(), any());
        // the whole profile is never read nor rewritten by a ping
        verify(deliverers, never()).save(any());
        verify(deliverers, never()).findByActorId(any(), any());
        verify(events).publishLocationUpdated(any());
    }
}
