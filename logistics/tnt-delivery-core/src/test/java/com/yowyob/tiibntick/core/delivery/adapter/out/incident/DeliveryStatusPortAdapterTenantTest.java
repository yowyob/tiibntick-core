package com.yowyob.tiibntick.core.delivery.adapter.out.incident;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.delivery.application.service.DeliveryTransitionExecutor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Incident delivery port — the tenant of a delivery, from the delivery alone")
class DeliveryStatusPortAdapterTenantTest {

    private final DeliveryQueryUseCase query = mock(DeliveryQueryUseCase.class);
    private final DeliveryStatusPortAdapter adapter = new DeliveryStatusPortAdapter(
            mock(DeliveryRepository.class), mock(DeliveryTransitionExecutor.class), query);

    @Test
    @DisplayName("a delivery's tenant is found by its identity; an unknown or missing delivery gives nothing")
    void findsTheTenantByIdentity() {
        UUID delivery = UUID.randomUUID();
        UUID tenant = UUID.randomUUID();
        when(query.findDeliveryTenantId(delivery)).thenReturn(Mono.just(tenant));
        when(query.findDeliveryTenantId(org.mockito.ArgumentMatchers.argThat(id -> !delivery.equals(id))))
                .thenReturn(Mono.empty());

        StepVerifier.create(adapter.findMissionTenantId(delivery)).expectNext(tenant).verifyComplete();
        StepVerifier.create(adapter.findMissionTenantId(UUID.randomUUID())).verifyComplete();
        StepVerifier.create(adapter.findMissionTenantId(null)).verifyComplete();
    }
}
