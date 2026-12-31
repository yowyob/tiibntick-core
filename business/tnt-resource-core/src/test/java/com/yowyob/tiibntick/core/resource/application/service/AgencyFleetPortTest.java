package com.yowyob.tiibntick.core.resource.application.service;

import com.yowyob.tiibntick.core.resource.application.port.out.KernelActorPort;
import com.yowyob.tiibntick.core.resource.application.port.out.ResourceAllocationRepository;
import com.yowyob.tiibntick.core.resource.application.port.out.ResourceEventPublisherPort;
import com.yowyob.tiibntick.core.resource.application.port.out.VehicleLocationPort;
import com.yowyob.tiibntick.core.resource.application.port.out.VehicleMaintenanceRecordRepository;
import com.yowyob.tiibntick.core.resource.application.port.out.VehicleRepository;
import com.yowyob.tiibntick.core.resource.domain.exception.VehicleNotFoundException;
import com.yowyob.tiibntick.core.resource.domain.model.Vehicle;
import com.yowyob.tiibntick.core.resource.domain.model.VehicleStatus;
import com.yowyob.tiibntick.core.resource.domain.model.VehicleType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-228 — the agency fleet port: no role check, but never a vehicle outside the agency it is called for. */
@DisplayName("Agency fleet port")
class AgencyFleetPortTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID ORG = UUID.randomUUID();
    private static final UUID AGENCY = UUID.randomUUID();
    private static final UUID OTHER_AGENCY = UUID.randomUUID();

    private final VehicleRepository vehicles = mock(VehicleRepository.class);
    private final ResourceEventPublisherPort events = mock(ResourceEventPublisherPort.class);
    private final VehicleLocationPort location = mock(VehicleLocationPort.class);
    private final VehicleApplicationService service = new VehicleApplicationService(vehicles,
            mock(VehicleMaintenanceRecordRepository.class), mock(ResourceAllocationRepository.class),
            location, events, mock(KernelActorPort.class));

    private final Vehicle inAgency = Vehicle.register(TENANT, ORG, AGENCY, "AG-1", "Yamaha", "Crypton", 2022,
            VehicleType.MOTORCYCLE, 60, 0.3);
    private final Vehicle elsewhere = Vehicle.register(TENANT, ORG, OTHER_AGENCY, "OT-1", "Toyota", "Hilux", 2020,
            VehicleType.CAR, 900, 3);

    @Test
    @DisplayName("retiring a vehicle of another agency is 'not found' and nothing is saved")
    void foreignVehicleIsNotFound() {
        when(vehicles.findById(TENANT, elsewhere.id())).thenReturn(Mono.just(elsewhere));
        StepVerifier.create(service.retireInAgency(TENANT, AGENCY, elsewhere.id()))
                .expectError(VehicleNotFoundException.class).verify();
        verify(vehicles, never()).save(any());
    }

    @Test
    @DisplayName("an unknown agency (null) never matches")
    void nullAgencyNeverMatches() {
        when(vehicles.findById(TENANT, inAgency.id())).thenReturn(Mono.just(inAgency));
        StepVerifier.create(service.unassignInAgency(TENANT, null, inAgency.id()))
                .expectError(VehicleNotFoundException.class).verify();
    }

    @Test
    @DisplayName("a vehicle of the agency is retired through the same logic as the guarded use case")
    void ownVehicleIsRetired() {
        when(vehicles.findById(TENANT, inAgency.id())).thenReturn(Mono.just(inAgency));
        when(vehicles.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(events.publish(any(com.yowyob.tiibntick.core.resource.domain.event.VehicleRetiredEvent.class)))
                .thenReturn(Mono.empty());
        when(location.evictLocation(any())).thenReturn(Mono.empty());
        StepVerifier.create(service.retireInAgency(TENANT, AGENCY, inAgency.id()))
                .expectNextMatches(v -> v.status() == VehicleStatus.RETIRED).verifyComplete();
    }

    @Test
    @DisplayName("the listing is scoped to the agency")
    void listingIsScoped() {
        when(vehicles.findByAgency(TENANT, AGENCY)).thenReturn(Flux.just(inAgency));
        StepVerifier.create(service.listOfAgency(TENANT, AGENCY, null)).expectNext(inAgency).verifyComplete();
        verify(vehicles, never()).findByAgency(TENANT, OTHER_AGENCY);
    }

    @Test
    @DisplayName("D-406: pictures are replaced on a vehicle of the agency only, six at most, and saved")
    void photosOfTheAgencyVehicleOnly() {
        when(vehicles.findById(TENANT, inAgency.id())).thenReturn(Mono.just(inAgency));
        when(vehicles.findById(TENANT, elsewhere.id())).thenReturn(Mono.just(elsewhere));
        when(vehicles.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));

        StepVerifier.create(service.replacePhotosInAgency(TENANT, AGENCY, inAgency.id(),
                java.util.List.of("uploads/images/vehicule_a.jpg", "uploads/images/vehicule_b.png")))
                .assertNext(v -> org.assertj.core.api.Assertions.assertThat(v.photoUrls())
                        .containsExactly("uploads/images/vehicule_a.jpg", "uploads/images/vehicule_b.png"))
                .verifyComplete();

        StepVerifier.create(service.replacePhotosInAgency(TENANT, AGENCY, elsewhere.id(), java.util.List.of("uploads/images/x.jpg")))
                .expectError(VehicleNotFoundException.class).verify();

        java.util.List<String> seven = java.util.stream.IntStream.range(0, 7).mapToObj(i -> "uploads/images/v" + i + ".jpg").toList();
        StepVerifier.create(service.replacePhotosInAgency(TENANT, AGENCY, inAgency.id(), seven))
                .expectError(IllegalArgumentException.class).verify();
    }
}
