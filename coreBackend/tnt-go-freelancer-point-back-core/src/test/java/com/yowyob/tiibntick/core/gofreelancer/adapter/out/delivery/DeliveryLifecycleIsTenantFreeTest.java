package com.yowyob.tiibntick.core.gofreelancer.adapter.out.delivery;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryLifecycleUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CancelDeliveryCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.ConfirmPickupCommand;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.service.TenantContextHolder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * D-208 / « le multi-tenant ne concerne plus Go-Freelancer » : a delivery is driven by its own id. The tenant Go
 * computes (the market tenant) only places a NEW row; an existing delivery is driven in the tenant it really lives
 * in, so a courier is never answered « not found » because of the tenant of a token or of an older row.
 */
@DisplayName("Go drives a delivery by its id, whatever tenant it lives in")
class DeliveryLifecycleIsTenantFreeTest {

    private final DeliveryLifecycleUseCase lifecycle = mock(DeliveryLifecycleUseCase.class);
    private final DeliveryQueryUseCase query = mock(DeliveryQueryUseCase.class);
    private final DeliveryLifecyclePortAdapter adapter = new DeliveryLifecyclePortAdapter(lifecycle, query);

    private final UUID market = TenantContextHolder.marketTenant();
    private final UUID otherTenant = UUID.randomUUID();
    private final UUID delivery = UUID.randomUUID();
    private final UUID courier = UUID.randomUUID();

    private Delivery picked(DeliveryStatus status) {
        return Delivery.builder().id(delivery).tenantId(otherTenant).status(status).build();
    }

    @Test
    @DisplayName("pickup of a delivery left in another tenant is confirmed in THAT tenant")
    void pickupInTheRealTenant() {
        when(query.findDeliveryTenantId(delivery)).thenReturn(Mono.just(otherTenant));
        when(lifecycle.confirmPickup(any())).thenReturn(Mono.just(picked(DeliveryStatus.PICKED_UP)));

        StepVerifier.create(adapter.confirmPickup(market, delivery, courier))
                .assertNext(s -> assertThat(s.status()).isEqualTo("PICKED_UP")).verifyComplete();

        ArgumentCaptor<ConfirmPickupCommand> cmd = ArgumentCaptor.forClass(ConfirmPickupCommand.class);
        verify(lifecycle).confirmPickup(cmd.capture());
        assertThat(cmd.getValue().tenantId()).isEqualTo(otherTenant);
    }

    @Test
    @DisplayName("a delivery whose tenant is not recorded falls back to the tenant the caller computed")
    void unknownTenantFallsBack() {
        when(query.findDeliveryTenantId(delivery)).thenReturn(Mono.empty());
        when(lifecycle.cancelDelivery(any())).thenReturn(Mono.just(picked(DeliveryStatus.CANCELLED)));

        StepVerifier.create(adapter.cancel(market, delivery, courier, "client changed his mind"))
                .expectNextCount(1).verifyComplete();

        ArgumentCaptor<CancelDeliveryCommand> cmd = ArgumentCaptor.forClass(CancelDeliveryCommand.class);
        verify(lifecycle).cancelDelivery(cmd.capture());
        assertThat(cmd.getValue().tenantId()).isEqualTo(market);
    }

    @Test
    @DisplayName("without any tenant the market tenant is used, never a null")
    void noTenantAtAllIsTheMarket() {
        when(query.findDeliveryTenantId(delivery)).thenReturn(Mono.empty());
        when(lifecycle.confirmPickup(any())).thenReturn(Mono.just(picked(DeliveryStatus.PICKED_UP)));

        StepVerifier.create(adapter.confirmPickup(null, delivery, courier)).expectNextCount(1).verifyComplete();

        ArgumentCaptor<ConfirmPickupCommand> cmd = ArgumentCaptor.forClass(ConfirmPickupCommand.class);
        verify(lifecycle).confirmPickup(cmd.capture());
        assertThat(cmd.getValue().tenantId()).isEqualTo(market);
    }

    @Test
    @DisplayName("a courier's missions and delivered count do not depend on the tenant")
    void courierLoadIsTenantFree() {
        Delivery done = Delivery.builder().id(UUID.randomUUID()).tenantId(otherTenant)
                .status(DeliveryStatus.DELIVERED).build();
        Delivery running = Delivery.builder().id(UUID.randomUUID()).tenantId(otherTenant)
                .status(DeliveryStatus.IN_TRANSIT).build();
        when(query.findDeliveriesByDeliveryPersonAnyTenant(courier)).thenReturn(Flux.just(done, running));

        StepVerifier.create(adapter.countDelivered(market, List.of(courier))).expectNext(1L).verifyComplete();
        StepVerifier.create(adapter.findByDeliveryPerson(market, courier).count()).expectNext(2L).verifyComplete();
    }
}
