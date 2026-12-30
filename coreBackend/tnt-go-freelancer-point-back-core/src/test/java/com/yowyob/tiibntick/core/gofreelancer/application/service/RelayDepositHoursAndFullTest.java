package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryLifecycleUseCase;
import com.yowyob.tiibntick.core.geo.application.service.RelayScheduleService;
import com.yowyob.tiibntick.core.geo.domain.exception.RelayClosedException;
import com.yowyob.tiibntick.core.geo.domain.exception.RelayFullException;
import com.yowyob.tiibntick.core.geo.domain.exception.RelayHubStateException;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayHubPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayDepositRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayPointSubscriptionRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.inventory.application.port.in.CancelHubDepositUseCase;
import com.yowyob.tiibntick.core.inventory.application.port.in.DepositHubPackageUseCase;
import com.yowyob.tiibntick.core.inventory.application.port.in.FindHubPackagesUseCase;
import com.yowyob.tiibntick.core.inventory.application.port.in.PickupHubPackageUseCase;
import com.yowyob.tiibntick.core.inventory.domain.model.HubPackageEntry;
import com.yowyob.tiibntick.core.trust.application.port.in.RecordCustodyTransferUseCase;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** D-374 (a closed relay refuses the retrieval, staff override) and D-379 (RELAY_FULL answer) on the Go relay deposit. */
class RelayDepositHoursAndFullTest {

    final FindHubPackagesUseCase findHubPackages = mock(FindHubPackagesUseCase.class);
    final PickupHubPackageUseCase pickup = mock(PickupHubPackageUseCase.class);
    final RelayScheduleService schedules = mock(RelayScheduleService.class);
    final DeliveryRepository deliveries = mock(DeliveryRepository.class);
    RelayDepositService service;

    final UUID depositId = UUID.randomUUID();
    final UUID hubId = UUID.randomUUID();
    final UUID staff = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new RelayDepositService(mock(RelayDepositRepository.class), deliveries,
                mock(com.yowyob.tiibntick.core.gofreelancer.application.service.OtpService.class),
                mock(RecordCustodyTransferUseCase.class),
                mock(com.yowyob.tiibntick.core.gofreelancer.application.service.NotificationService.class),
                mock(GofpRelayPointRepository.class), mock(GofpUserRepository.class), mock(ISettlementUseCase.class),
                mock(IDeliveryNeedRepository.class), mock(RelayPointSubscriptionRepository.class),
                mock(DepositHubPackageUseCase.class), pickup, findHubPackages, mock(IRelayHubPort.class),
                mock(DeliveryLifecycleUseCase.class), mock(CancelHubDepositUseCase.class),
                mock(com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort.class));
        service.setSchedules(schedules);
        UUID packet = UUID.randomUUID();
        when(findHubPackages.findEntry(depositId)).thenReturn(Mono.just(HubPackageEntry.rehydrate(depositId,
                UUID.randomUUID(), hubId, packet, "TRK-1", null, Instant.now(), null, null, null, null, false,
                UUID.randomUUID(), new BigDecimal("500.00"), null, "XAF")));
    }

    @Test
    void aClosedRelayRefusesTheRetrievalBeforeAnyCheckOrSideEffect() {
        when(schedules.requireOpen(eq(hubId), eq("WITHDRAWAL"), any(), any())).thenReturn(Mono.error(
                new RelayClosedException(hubId, Instant.parse("2026-12-28T07:00:00Z"), "OUTSIDE_HOURS")));
        StepVerifier.create(service.markAsRetrieved(depositId, "123456"))
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(RelayClosedException.class);
                    assertThat(((RelayClosedException) e).nextOpening()).isEqualTo(Instant.parse("2026-12-28T07:00:00Z"));
                }).verify();
        verify(pickup, never()).pickupPackage(anyString(), any());
        verify(deliveries, never()).findByDeliveryNeedId(any());
    }

    @Test
    void theStaffReasonAndAuthorAreHandedToTheCalendar() {
        when(schedules.requireOpen(any(), anyString(), any(), any())).thenReturn(Mono.empty());
        // the code is then checked as usual: a missing one is refused, proving the override only lifted the hours
        StepVerifier.create(service.markAsRetrieved(depositId, "", "Neighbour collects, agreed with the owner", staff))
                .expectError(com.yowyob.tiibntick.core.gofreelancer.domain.exception.RelayRetrievalException.class)
                .verify();
        verify(schedules).requireOpen(hubId, "WITHDRAWAL", "Neighbour collects, agreed with the owner", staff);
    }

    @Test
    void aHubAtCapacityBecomesRelayFullButAnotherRefusalIsKept() {
        GofpRelayPoint rp = GofpRelayPoint.builder().id(UUID.randomUUID()).coreRelayPointId(hubId).build();
        var full = new RelayHubStateException("RelayHub " + hubId
                + " has no available slots (occupancy=10/10, status=FULL, approval=APPROVED)");
        StepVerifier.create(service.fullAsRelayFull(full, rp))
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(RelayFullException.class);
                    assertThat(((RelayFullException) e).capacity()).isEqualTo(10);
                    assertThat(((RelayFullException) e).relayId()).isEqualTo(hubId);
                }).verify();

        var suspended = new RelayHubStateException("RelayHub " + hubId
                + " has no available slots (occupancy=3/10, status=ACTIVE, approval=SUSPENDED)");
        StepVerifier.create(service.fullAsRelayFull(suspended, rp)).expectErrorMatches(e -> e == suspended).verify();
        var other = new IllegalStateException("boom");
        StepVerifier.create(service.fullAsRelayFull(other, rp)).expectErrorMatches(e -> e == other).verify();
    }
}
