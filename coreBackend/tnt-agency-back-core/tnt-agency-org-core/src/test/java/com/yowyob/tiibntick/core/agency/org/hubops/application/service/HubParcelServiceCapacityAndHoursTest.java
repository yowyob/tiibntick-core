package com.yowyob.tiibntick.core.agency.org.hubops.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.agency.eventing.application.port.AgencyEventPublisher;
import com.yowyob.tiibntick.core.agency.eventing.domain.event.RelayHubCapacityAlert;
import com.yowyob.tiibntick.core.agency.org.adapter.out.clients.TrustPort;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRelayHubR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRelayHubEntity;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.out.clients.InventoryCorePort;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.out.persistence.HubParcelRecordR2dbcRepository;
import com.yowyob.tiibntick.core.geo.application.service.RelayScheduleService;
import com.yowyob.tiibntick.core.geo.domain.exception.RelayClosedException;
import com.yowyob.tiibntick.core.geo.domain.exception.RelayFullException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** D-379 (full relay, 409 RELAY_FULL with nearby relays, forced with a logged reason, alert at 90 %) and D-374 (hours). */
class HubParcelServiceCapacityAndHoursTest {

    static final UUID TENANT = UUID.randomUUID();
    static final UUID HUB = UUID.randomUUID();

    HubParcelRecordR2dbcRepository parcels = mock(HubParcelRecordR2dbcRepository.class);
    AgencyRelayHubR2dbcRepository hubs = mock(AgencyRelayHubR2dbcRepository.class);
    InventoryCorePort inventory = mock(InventoryCorePort.class);
    HubOccupancyService occupancy = mock(HubOccupancyService.class);
    AgencyEventPublisher events = mock(AgencyEventPublisher.class);
    TrustPort trust = mock(TrustPort.class);
    RelayScheduleService schedules = mock(RelayScheduleService.class);
    HubParcelService service;

    private AgencyRelayHubEntity hub(int capacity, int occupancy) {
        AgencyRelayHubEntity h = new AgencyRelayHubEntity();
        h.setId(HUB);
        h.setTenantId(TENANT);
        h.setName("Relay A");
        h.setCoreHubId(UUID.randomUUID());
        h.setCapacityUnits(capacity);
        h.setCurrentOccupancy(occupancy);
        h.setLatitude(4.05);
        h.setLongitude(9.70);
        return h;
    }

    @BeforeEach
    void setUp() {
        service = new HubParcelService(parcels, hubs, inventory, occupancy, events, trust);
        service.setSchedules(schedules);
        when(schedules.requireOpen(any(), anyString(), any(), any())).thenReturn(Mono.empty());
        when(events.publish(any())).thenReturn(Mono.empty());
        when(schedules.logOverride(any(), anyString(), anyString(), any(), anyString())).thenReturn(Mono.empty());
        when(parcels.save(any())).thenReturn(Mono.empty());
    }

    private HubParcelService.DepositInput deposit(String overrideReason) {
        return new HubParcelService.DepositInput(TENANT, HUB, null, "TNT-9", UUID.randomUUID(), null, null,
                overrideReason, UUID.randomUUID());
    }

    @Test
    void aFullRelayRefusesTheDepositAndProposesNearbyRelaysWithRoom() {
        AgencyRelayHubEntity full = hub(10, 10);
        when(hubs.findByIdAndTenantId(HUB, TENANT)).thenReturn(Mono.just(full));
        when(hubs.reserveOccupancy(HUB, TENANT)).thenReturn(Mono.just(0));
        AgencyRelayHubEntity near = hub(8, 3);
        near.setId(UUID.randomUUID());
        near.setName("Relay B");
        near.setLatitude(4.06);
        near.setLongitude(9.71);
        AgencyRelayHubEntity far = hub(8, 3);
        far.setId(UUID.randomUUID());
        far.setLatitude(5.5);
        far.setLongitude(10.5);
        when(hubs.findNearbyWithRoom(eq(TENANT), eq(HUB), anyDouble(), anyDouble(), anyInt()))
                .thenReturn(Flux.just(near, far));

        StepVerifier.create(service.deposit(deposit(null)))
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(RelayFullException.class);
                    RelayFullException full1 = (RelayFullException) e;
                    assertThat(full1.capacity()).isEqualTo(10);
                    assertThat(full1.nearby()).hasSize(1);
                    assertThat(full1.nearby().get(0).name()).isEqualTo("Relay B");
                    assertThat(full1.nearby().get(0).availableSlots()).isEqualTo(5);
                    assertThat(full1.nearby().get(0).distanceKm()).isBetween(1.0, 3.0);
                }).verify();
        verify(inventory, never()).depositPackage(any());
        verify(parcels, never()).save(any());
    }

    @Test
    void aShortReasonIsNotAnOverride() {
        when(hubs.findByIdAndTenantId(HUB, TENANT)).thenReturn(Mono.just(hub(10, 10)));
        when(hubs.reserveOccupancy(HUB, TENANT)).thenReturn(Mono.just(0));
        when(hubs.findNearbyWithRoom(any(), any(), anyDouble(), anyDouble(), anyInt())).thenReturn(Flux.empty());
        StepVerifier.create(service.deposit(deposit("ok"))).expectError(RelayFullException.class).verify();
        verify(schedules, never()).logOverride(any(), eq("FULL"), anyString(), any(), anyString());
    }

    @Test
    void theStaffForcesAFullRelayWithALoggedReasonAndTheCounterStaysAtCapacity() {
        when(hubs.findByIdAndTenantId(HUB, TENANT)).thenReturn(Mono.just(hub(10, 10)));
        when(hubs.reserveOccupancy(HUB, TENANT)).thenReturn(Mono.just(0));
        when(occupancy.adjustOccupancy(TENANT, HUB, 1)).thenReturn(Mono.just(hub(10, 10)));
        when(inventory.depositPackage(any())).thenReturn(Mono.error(new IllegalStateException("stop here")));

        StepVerifier.create(service.deposit(deposit("Parcel of a regular customer, floor storage")))
                .expectError(IllegalStateException.class).verify();
        verify(schedules).logOverride(eq(HUB), eq("FULL"), eq("DEPOSIT"), any(), eq("Parcel of a regular customer, floor storage"));
        verify(occupancy).adjustOccupancy(TENANT, HUB, 1);
    }

    @Test
    void theNinetiethPercentRaisesOneAlertAndTheTenthParcelOfTenIsFull() {
        when(hubs.findByIdAndTenantId(HUB, TENANT)).thenReturn(Mono.just(hub(10, 8)), Mono.just(hub(10, 9)));
        when(hubs.reserveOccupancy(HUB, TENANT)).thenReturn(Mono.just(1));
        when(inventory.depositPackage(any())).thenReturn(Mono.error(new IllegalStateException("stop here")));
        StepVerifier.create(service.deposit(deposit(null))).expectError(IllegalStateException.class).verify();
        verify(events).publish(org.mockito.ArgumentMatchers.argThat(ev -> ev instanceof RelayHubCapacityAlert a
                && a.occupancy() == 9 && a.capacity() == 10 && !a.full()));
    }

    @Test
    void aClosedRelayRefusesBeforeAnyPlaceIsTaken() {
        when(hubs.findByIdAndTenantId(HUB, TENANT)).thenReturn(Mono.just(hub(10, 2)));
        when(schedules.requireOpen(eq(HUB), eq("DEPOSIT"), any(), any()))
                .thenReturn(Mono.error(new RelayClosedException(HUB, Instant.parse("2026-12-28T07:00:00Z"), "OUTSIDE_HOURS")));
        StepVerifier.create(service.deposit(deposit(null))).expectError(RelayClosedException.class).verify();
        verify(hubs, never()).reserveOccupancy(any(), any());
    }

    @Test
    void aRelayWithoutDeclaredCapacityIsNotLimited() {
        when(hubs.findByIdAndTenantId(HUB, TENANT)).thenReturn(Mono.just(hub(0, 0)));
        when(occupancy.adjustOccupancy(TENANT, HUB, 1)).thenReturn(Mono.just(hub(0, 0)));
        when(inventory.depositPackage(any())).thenReturn(Mono.error(new IllegalStateException("stop here")));
        StepVerifier.create(service.deposit(deposit(null))).expectError(IllegalStateException.class).verify();
        verify(hubs, never()).reserveOccupancy(any(), any());
    }

    @Test
    void distanceIsGreatCircle() {
        assertThat(HubParcelService.distanceKm(4.05, 9.70, 4.05, 9.70)).isZero();
        assertThat(HubParcelService.distanceKm(0, 0, 0, 1)).isBetween(111.0, 111.4);
    }

    private static double anyDouble() {
        return org.mockito.ArgumentMatchers.anyDouble();
    }
}
