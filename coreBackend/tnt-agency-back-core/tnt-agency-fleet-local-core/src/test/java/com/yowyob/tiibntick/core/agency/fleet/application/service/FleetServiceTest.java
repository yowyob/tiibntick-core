package com.yowyob.tiibntick.core.agency.fleet.application.service;

import com.yowyob.tiibntick.common.exception.TntConflictException;
import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.core.agency.fleet.adapter.out.clients.ResourceCorePort;
import com.yowyob.tiibntick.core.agency.fleet.adapter.out.persistence.AgencyVehicleR2dbcRepository;
import com.yowyob.tiibntick.core.agency.fleet.application.mapper.FleetMapper;
import com.yowyob.tiibntick.core.agency.fleet.domain.Vehicle;
import com.yowyob.tiibntick.core.agency.fleet.domain.vo.VehicleType;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyBranchService;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyRegistryService;
import com.yowyob.tiibntick.core.agency.workforce.adapter.out.persistence.DelivererR2dbcRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FleetServiceTest {

    private final AgencyVehicleR2dbcRepository vehicles = mock(AgencyVehicleR2dbcRepository.class);
    private final AgencyRegistryService registry = mock(AgencyRegistryService.class);
    private final AgencyBranchService branches = mock(AgencyBranchService.class);
    private final DelivererR2dbcRepository deliverers = mock(DelivererR2dbcRepository.class);
    private final ResourceCorePort resources = mock(ResourceCorePort.class);
    private final AgencyAccessGuard access = mock(AgencyAccessGuard.class);
    private final FleetService service = new FleetService(vehicles, registry, branches, deliverers, resources, access);

    private final UUID tenant = UUID.randomUUID(), agency = UUID.randomUUID();

    private Vehicle vehicle() {
        return Vehicle.add(UUID.randomUUID(), tenant, agency, null, "LT-123-AB", "Yamaha", "YBR", 2022, VehicleType.MOTORCYCLE, Instant.now());
    }

    private static ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "not a member");
    }

    @Test
    void aCallerOutsideTheAgencyCannotAddOrListVehicles() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.error(forbidden()));
        var input = new FleetService.AddInput(tenant, agency, null, "LT-1", "b", "m", 2020, VehicleType.CAR, UUID.randomUUID());
        StepVerifier.create(service.add(input)).expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.listByAgency(tenant, agency)).expectError(ResponseStatusException.class).verify();
        verify(vehicles, never()).save(any());
        verify(vehicles, never()).existsByLicensePlateAndTenantId(any(), any());
    }

    @Test
    void aLicensePlateAlreadyRegisteredInTheTenantIsAConflict() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        when(vehicles.existsByLicensePlateAndTenantId("LT-1", tenant)).thenReturn(Mono.just(true));
        var input = new FleetService.AddInput(tenant, agency, null, "LT-1", "b", "m", 2020, VehicleType.CAR, UUID.randomUUID());
        StepVerifier.create(service.add(input)).expectError(TntConflictException.class).verify();
        verify(vehicles, never()).save(any());
    }

    @Test
    void aVehicleOfAnotherAgencyCannotBeRetiredNorAssigned() {
        Vehicle v = vehicle();
        when(vehicles.findByIdAndTenantId(v.getId(), tenant)).thenReturn(Mono.just(FleetMapper.toEntity(v)));
        when(access.requireMember(tenant, agency)).thenReturn(Mono.error(forbidden()));
        StepVerifier.create(service.retire(tenant, v.getId())).expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.assign(tenant, v.getId(), UUID.randomUUID())).expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.getById(tenant, v.getId())).expectError(ResponseStatusException.class).verify();
        verify(vehicles, never()).save(any());
    }

    @Test
    void aMemberRetiresItsOwnVehicle() {
        Vehicle v = vehicle();
        when(vehicles.findByIdAndTenantId(v.getId(), tenant)).thenReturn(Mono.just(FleetMapper.toEntity(v)));
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        when(vehicles.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        StepVerifier.create(service.retire(tenant, v.getId())).assertNext(r -> assertThat(r.status()).isEqualTo("RETIRED")).verifyComplete();
    }

    @Test
    void anUnknownVehicleIsANotFound() {
        UUID id = UUID.randomUUID();
        when(vehicles.findByIdAndTenantId(id, tenant)).thenReturn(Mono.empty());
        StepVerifier.create(service.getById(tenant, id)).expectError(TntNotFoundException.class).verify();
    }

    @Test
    void aDelivererOfAnotherAgencyCannotDriveTheVehicle() {
        Vehicle v = vehicle();
        UUID delivererId = UUID.randomUUID();
        var deliverer = mock(com.yowyob.tiibntick.core.agency.workforce.adapter.out.persistence.entity.DelivererEntity.class);
        when(deliverer.getAgencyId()).thenReturn(UUID.randomUUID());
        when(vehicles.findByIdAndTenantId(v.getId(), tenant)).thenReturn(Mono.just(FleetMapper.toEntity(v)));
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        when(deliverers.findByIdAndTenantId(delivererId, tenant)).thenReturn(Mono.just(deliverer));
        StepVerifier.create(service.assign(tenant, v.getId(), delivererId))
                .expectError(com.yowyob.tiibntick.common.exception.TntValidationException.class).verify();
        verify(vehicles, never()).save(any());
    }

    @Test
    void d403_aMemberSetsThePicturesOfItsVehicleAndTheyComeBackThroughTheMapping() {
        Vehicle v = vehicle();
        when(vehicles.findByIdAndTenantId(v.getId(), tenant)).thenReturn(Mono.just(FleetMapper.toEntity(v)));
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        when(vehicles.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        StepVerifier.create(service.replacePhotos(tenant, v.getId(), java.util.List.of("https://x/a.jpg", "uploads/images/b.png")))
                .assertNext(r -> assertThat(r.photoUrls()).containsExactly("https://x/a.jpg", "uploads/images/b.png"))
                .verifyComplete();
        var captor = org.mockito.ArgumentCaptor.forClass(com.yowyob.tiibntick.core.agency.fleet.adapter.out.persistence.entity.VehicleEntity.class);
        verify(vehicles).save(captor.capture());
        assertThat(captor.getValue().getPhotoUrls()).isEqualTo("https://x/a.jpg\nuploads/images/b.png");
        assertThat(FleetMapper.toDomain(captor.getValue()).getPhotoUrls()).containsExactly("https://x/a.jpg", "uploads/images/b.png");
    }

    @Test
    void d403_aSeventhPictureIsAValidationErrorAndAStrangerCannotTouchThePictures() {
        Vehicle v = vehicle();
        when(vehicles.findByIdAndTenantId(v.getId(), tenant)).thenReturn(Mono.just(FleetMapper.toEntity(v)));
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        StepVerifier.create(service.replacePhotos(tenant, v.getId(), java.util.List.of("1", "2", "3", "4", "5", "6", "7")))
                .expectError(com.yowyob.tiibntick.common.exception.TntValidationException.class).verify();
        verify(vehicles, never()).save(any());
        when(access.requireMember(tenant, agency)).thenReturn(Mono.error(forbidden()));
        StepVerifier.create(service.replacePhotos(tenant, v.getId(), java.util.List.of("1"))).expectError(ResponseStatusException.class).verify();
        verify(vehicles, never()).save(any());
    }
}
