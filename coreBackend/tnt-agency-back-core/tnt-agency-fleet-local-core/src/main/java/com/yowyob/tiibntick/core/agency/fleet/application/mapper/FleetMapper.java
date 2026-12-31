package com.yowyob.tiibntick.core.agency.fleet.application.mapper;

import com.yowyob.tiibntick.core.agency.fleet.adapter.out.persistence.entity.VehicleEntity;
import com.yowyob.tiibntick.core.agency.fleet.domain.Vehicle;
import com.yowyob.tiibntick.core.agency.fleet.domain.vo.VehicleSource;
import com.yowyob.tiibntick.core.agency.fleet.domain.vo.VehicleStatus;
import com.yowyob.tiibntick.core.agency.fleet.domain.vo.VehicleType;

public final class FleetMapper {

    private FleetMapper() {}

    public static VehicleEntity toEntity(Vehicle v) {
        VehicleEntity e = new VehicleEntity();
        e.setId(v.getId());
        e.setTenantId(v.getTenantId());
        e.setAgencyId(v.getAgencyId());
        e.setBranchId(v.getBranchId());
        e.setAssignedDelivererId(v.getAssignedDelivererId());
        e.setLicensePlate(v.getLicensePlate());
        e.setBrand(v.getBrand());
        e.setModel(v.getModel());
        e.setYear(v.getYear());
        e.setVehicleType(v.getVehicleType().name());
        e.setStatus(v.getStatus().name());
        e.setAssignedAt(v.getAssignedAt());
        e.setMaintenanceStartedAt(v.getMaintenanceStartedAt());
        e.setCoreVehicleId(v.getCoreVehicleId());
        e.setSource(v.getSource() != null ? v.getSource().name() : VehicleSource.AGENCY.name());
        e.setFleetmanVehicleId(v.getFleetmanVehicleId());
        e.setLastSyncedAt(v.getLastSyncedAt());
        e.setPhotoUrls(v.getPhotoUrls().isEmpty() ? null : String.join("\n", v.getPhotoUrls()));
        e.setCreatedAt(v.getCreatedAt());
        e.setUpdatedAt(v.getUpdatedAt());
        e.setVersion(v.getVersion());
        return e;
    }

    /**
     * The entity of a vehicle that already exists in the database. Persistable entities default to {@code isNew=true};
     * without {@code markNotNew()}, saving a vehicle that was read (assign, retire, link, pictures…) would INSERT it
     * again and fail on its primary key (found by the integration test of D-403).
     */
    public static VehicleEntity toPersisted(Vehicle v) {
        VehicleEntity e = toEntity(v);
        e.markNotNew();
        return e;
    }

    public static Vehicle toDomain(VehicleEntity e) {
        VehicleSource source = VehicleSource.AGENCY;
        if (e.getSource() != null && !e.getSource().isBlank()) {
            source = VehicleSource.valueOf(e.getSource());
        }
        return new Vehicle(
                e.getId(), e.getTenantId(), e.getAgencyId(), e.getBranchId(),
                e.getAssignedDelivererId(), e.getLicensePlate(), e.getBrand(), e.getModel(),
                e.getYear() != null ? e.getYear() : 0,
                VehicleType.valueOf(e.getVehicleType()),
                VehicleStatus.valueOf(e.getStatus()),
                e.getAssignedAt(), e.getMaintenanceStartedAt(), e.getCoreVehicleId(),
                source, e.getFleetmanVehicleId(), e.getLastSyncedAt(),
                e.getCreatedAt(), e.getUpdatedAt(),
                e.getVersion() != null ? e.getVersion() : 0L,
                e.getPhotoUrls() == null || e.getPhotoUrls().isBlank() ? java.util.List.of()
                        : java.util.Arrays.stream(e.getPhotoUrls().split("\n")).filter(l -> !l.isBlank()).toList());
    }
}
