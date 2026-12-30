package com.yowyob.tiibntick.core.linkback.adapter.out.delivery;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Facts of a delivery for the reputation of its courier")
class DeliveryModuleReputationAdapterTest {

    private static final UUID TENANT = UUID.randomUUID();

    private final DeliveryQueryUseCase deliveries = mock(DeliveryQueryUseCase.class);
    private final DeliveryModuleReputationAdapter adapter = new DeliveryModuleReputationAdapter(deliveries);

    private Delivery delivery(UUID person) {
        Delivery d = Delivery.builder().id(UUID.randomUUID()).tenantId(TENANT).deliveryPersonId(person)
                .status(DeliveryStatus.DELIVERED).build();
        when(deliveries.findDeliveryById(TENANT, d.getId())).thenReturn(Mono.just(d));
        return d;
    }

    @Test
    @DisplayName("the courier is the actor behind his delivery-person row")
    void actorOfTheCourier() {
        UUID person = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        Delivery d = delivery(person);
        when(deliveries.resolveActorIdForDeliveryPerson(TENANT, person)).thenReturn(Mono.just(actor));

        StepVerifier.create(adapter.facts(TENANT, d.getId()))
                .assertNext(f -> assertThat(f.courierId()).isEqualTo(actor))
                .verifyComplete();
    }

    @Test
    @DisplayName("a courier without a known actor is rated under his delivery-person id, the event is not lost")
    void unknownActorFallsBackToThePersonId() {
        UUID person = UUID.randomUUID();
        Delivery d = delivery(person);
        when(deliveries.resolveActorIdForDeliveryPerson(TENANT, person)).thenReturn(Mono.error(
                DeliveryNotFoundException.ofDeliveryPerson("Delivery person not found: " + person)));

        StepVerifier.create(adapter.facts(TENANT, d.getId()))
                .assertNext(f -> {
                    assertThat(f.courierId()).isEqualTo(person);
                    assertThat(f.delivered()).isTrue();
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("any other failure is still reported, never swallowed")
    void otherFailuresPropagate() {
        UUID person = UUID.randomUUID();
        Delivery d = delivery(person);
        when(deliveries.resolveActorIdForDeliveryPerson(TENANT, person))
                .thenReturn(Mono.error(new IllegalStateException("database down")));

        StepVerifier.create(adapter.facts(TENANT, d.getId())).expectError(IllegalStateException.class).verify();
    }
}
