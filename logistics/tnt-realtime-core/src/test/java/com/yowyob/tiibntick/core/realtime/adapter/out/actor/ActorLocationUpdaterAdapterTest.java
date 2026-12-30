package com.yowyob.tiibntick.core.realtime.adapter.out.actor;

import com.yowyob.tiibntick.core.actor.application.command.UpdateActorLocationCommand;
import com.yowyob.tiibntick.core.actor.application.port.in.IUpdateActorLocationUseCase;
import com.yowyob.tiibntick.core.actor.domain.model.ActorType;
import com.yowyob.tiibntick.core.actor.domain.model.LocationSource;
import com.yowyob.tiibntick.core.realtime.domain.model.GeoCoordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Audit 2026-12-25, BOOT-017: a GPS ping really reaches the actor profiles. */
@DisplayName("BOOT-017 — la position GPS met à jour les profils de l'acteur")
class ActorLocationUpdaterAdapterTest {

    IUpdateActorLocationUseCase useCase = mock(IUpdateActorLocationUseCase.class);
    ActorLocationUpdaterAdapter adapter = new ActorLocationUpdaterAdapter(useCase);
    GeoCoordinates here = new GeoCoordinates(4.05, 9.7, null, null);

    @Test
    void bothProfilesOfTheCourierAreUpdatedFromTheGps() {
        when(useCase.updateLocation(any())).thenReturn(Mono.empty());
        UUID actor = UUID.randomUUID(), tenant = UUID.randomUUID();
        StepVerifier.create(adapter.updateLocation(actor.toString(), tenant.toString(), here)).verifyComplete();

        ArgumentCaptor<UpdateActorLocationCommand> c = ArgumentCaptor.forClass(UpdateActorLocationCommand.class);
        verify(useCase, times(2)).updateLocation(c.capture());
        assertThat(c.getAllValues()).extracting(UpdateActorLocationCommand::actorType)
                .containsExactly(ActorType.PERMANENT_DELIVERER, ActorType.FREELANCER);
        assertThat(c.getValue().actorId()).isEqualTo(actor);
        assertThat(c.getValue().tenantId()).isEqualTo(tenant);
        assertThat(c.getValue().source()).isEqualTo(LocationSource.GPS);
        assertThat(c.getValue().latitude()).isEqualTo(4.05);
    }

    @Test
    void aFailureNeverBlocksThePingPipeline() {
        when(useCase.updateLocation(any())).thenReturn(Mono.error(new IllegalStateException("db down")));
        StepVerifier.create(adapter.updateLocation(UUID.randomUUID().toString(), UUID.randomUUID().toString(), here))
                .verifyComplete();
    }

    @Test
    void anIdentifierThatIsNotAUuidIsSkipped() {
        StepVerifier.create(adapter.updateLocation("not-a-uuid", UUID.randomUUID().toString(), here)).verifyComplete();
        verifyNoInteractions(useCase);
    }
}
