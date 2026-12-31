package com.yowyob.tiibntick.core.agency.fleet.domain;

import com.yowyob.tiibntick.core.agency.fleet.domain.vo.VehicleSource;
import com.yowyob.tiibntick.core.agency.fleet.domain.vo.VehicleStatus;
import com.yowyob.tiibntick.core.agency.fleet.domain.vo.VehicleType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/** Ported from tnt-agency {@code Vehicle}. */
public class Vehicle {

    private final UUID id;
    private final UUID tenantId;
    private final UUID agencyId;
    private UUID branchId;
    private UUID assignedDelivererId;
    private final String licensePlate;
    private final String brand;
    private final String model;
    private final int year;
    private final VehicleType vehicleType;
    private VehicleStatus status;
    private Instant assignedAt;
    private Instant maintenanceStartedAt;
    private UUID coreVehicleId;
    private VehicleSource source;
    private String fleetmanVehicleId;
    private Instant lastSyncedAt;
    private final Instant createdAt;
    private Instant updatedAt;
    private long version;
    /** D-403: the pictures of the vehicle (URLs from the media upload), six at most. */
    private List<String> photoUrls = new ArrayList<>();

    /** D-403: a vehicle has at most this many pictures. */
    public static final int MAX_PHOTOS = 6;
    private static final int MAX_URL_LENGTH = 1024;

    public Vehicle(UUID id, UUID tenantId, UUID agencyId, UUID branchId, UUID assignedDelivererId,
                   String licensePlate, String brand, String model, int year,
                   VehicleType vehicleType, VehicleStatus status,
                   Instant assignedAt, Instant maintenanceStartedAt, UUID coreVehicleId,
                   VehicleSource source, String fleetmanVehicleId, Instant lastSyncedAt,
                   Instant createdAt, Instant updatedAt, long version, List<String> photoUrls) {
        this(id, tenantId, agencyId, branchId, assignedDelivererId, licensePlate, brand, model, year, vehicleType,
                status, assignedAt, maintenanceStartedAt, coreVehicleId, source, fleetmanVehicleId, lastSyncedAt,
                createdAt, updatedAt, version);
        this.photoUrls = photoUrls == null ? new ArrayList<>() : new ArrayList<>(photoUrls);
    }

    public Vehicle(UUID id, UUID tenantId, UUID agencyId, UUID branchId, UUID assignedDelivererId,
                   String licensePlate, String brand, String model, int year,
                   VehicleType vehicleType, VehicleStatus status,
                   Instant assignedAt, Instant maintenanceStartedAt, UUID coreVehicleId,
                   VehicleSource source, String fleetmanVehicleId, Instant lastSyncedAt,
                   Instant createdAt, Instant updatedAt, long version) {
        this.id = id;
        this.tenantId = tenantId;
        this.agencyId = agencyId;
        this.branchId = branchId;
        this.assignedDelivererId = assignedDelivererId;
        this.licensePlate = licensePlate;
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.vehicleType = vehicleType;
        this.status = status;
        this.assignedAt = assignedAt;
        this.maintenanceStartedAt = maintenanceStartedAt;
        this.coreVehicleId = coreVehicleId;
        this.source = source != null ? source : VehicleSource.AGENCY;
        this.fleetmanVehicleId = fleetmanVehicleId;
        this.lastSyncedAt = lastSyncedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
    }

    public static Vehicle add(UUID id, UUID tenantId, UUID agencyId, UUID branchId,
                              String licensePlate, String brand, String model,
                              int year, VehicleType type, Instant now) {
        return add(id, tenantId, agencyId, branchId, licensePlate, brand, model, year, type,
                VehicleSource.AGENCY, null, now);
    }

    public static Vehicle add(UUID id, UUID tenantId, UUID agencyId, UUID branchId,
                              String licensePlate, String brand, String model,
                              int year, VehicleType type, VehicleSource source,
                              String fleetmanVehicleId, Instant now) {
        return new Vehicle(id, tenantId, agencyId, branchId, null,
                licensePlate, brand, model, year, type,
                VehicleStatus.AVAILABLE, null, null, null,
                source != null ? source : VehicleSource.AGENCY, fleetmanVehicleId, now,
                now, now, 0L);
    }

    public void assign(UUID delivererId, Instant now) {
        if (status != VehicleStatus.AVAILABLE) {
            throw new IllegalStateException("Vehicle is not available for assignment");
        }
        this.assignedDelivererId = delivererId;
        this.status = VehicleStatus.ASSIGNED;
        this.assignedAt = now;
        this.updatedAt = now;
    }

    public void unassign(Instant now) {
        this.assignedDelivererId = null;
        // only an assigned vehicle becomes available again: a retired one stays retired, one in maintenance stays there
        if (this.status == VehicleStatus.ASSIGNED) {
            this.status = VehicleStatus.AVAILABLE;
        }
        this.assignedAt = null;
        this.updatedAt = now;
    }

    public void sendToMaintenance(Instant now) {
        if (status == VehicleStatus.RETIRED) {
            throw new IllegalStateException("A retired vehicle cannot be sent to maintenance");
        }
        this.status = VehicleStatus.IN_MAINTENANCE;
        this.assignedDelivererId = null;
        this.assignedAt = null;
        this.maintenanceStartedAt = now;
        this.updatedAt = now;
    }

    public void returnFromMaintenance(Instant now) {
        if (status != VehicleStatus.IN_MAINTENANCE) {
            throw new IllegalStateException("Vehicle is not in maintenance");
        }
        this.status = VehicleStatus.AVAILABLE;
        this.maintenanceStartedAt = null;
        this.updatedAt = now;
    }

    public void retire(Instant now) {
        this.status = VehicleStatus.RETIRED;
        this.assignedDelivererId = null;
        this.assignedAt = null;
        this.updatedAt = now;
    }

    public void linkCoreVehicle(UUID coreVehicleId, Instant now) {
        if (coreVehicleId == null) {
            throw new IllegalArgumentException("coreVehicleId is required");
        }
        this.coreVehicleId = coreVehicleId;
        this.updatedAt = now;
    }

    public void linkFleetMan(String fleetmanVehicleId, VehicleSource source, Instant now) {
        if (fleetmanVehicleId == null || fleetmanVehicleId.isBlank()) {
            throw new IllegalArgumentException("fleetmanVehicleId is required");
        }
        this.fleetmanVehicleId = fleetmanVehicleId;
        if (source != null) {
            this.source = source;
        }
        this.lastSyncedAt = now;
        this.updatedAt = now;
    }

    /**
     * D-403: replaces the pictures of the vehicle. At most {@link #MAX_PHOTOS}; blank entries and duplicates are
     * dropped; each is an {@code http(s)} URL or a path of the Core (no other scheme, no data URL), 1024 characters at
     * most.
     */
    public void replacePhotos(List<String> urls, Instant now) {
        LinkedHashSet<String> clean = new LinkedHashSet<>();
        if (urls != null) {
            for (String raw : urls) {
                if (raw == null || raw.isBlank()) continue;
                String u = raw.trim();
                if (u.length() > MAX_URL_LENGTH) {
                    throw new IllegalArgumentException("A picture address is at most " + MAX_URL_LENGTH + " characters");
                }
                if (u.chars().anyMatch(c -> c < 0x20 || c == 0x7F)) {
                    throw new IllegalArgumentException("A picture address cannot hold control characters");
                }
                boolean web = u.regionMatches(true, 0, "http://", 0, 7) || u.regionMatches(true, 0, "https://", 0, 8);
                boolean path = !u.contains(":") && !u.startsWith("//");
                if (!web && !path) {
                    throw new IllegalArgumentException("A picture address must be an http(s) URL or a path");
                }
                clean.add(u);
            }
        }
        if (clean.size() > MAX_PHOTOS) {
            throw new IllegalArgumentException("A vehicle has at most " + MAX_PHOTOS + " pictures");
        }
        this.photoUrls = new ArrayList<>(clean);
        this.updatedAt = now;
    }

    public List<String> getPhotoUrls() { return List.copyOf(photoUrls); }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getAgencyId() { return agencyId; }
    public UUID getBranchId() { return branchId; }
    public UUID getAssignedDelivererId() { return assignedDelivererId; }
    public String getLicensePlate() { return licensePlate; }
    public String getBrand() { return brand; }
    public String getModel() { return model; }
    public int getYear() { return year; }
    public VehicleType getVehicleType() { return vehicleType; }
    public VehicleStatus getStatus() { return status; }
    public Instant getAssignedAt() { return assignedAt; }
    public Instant getMaintenanceStartedAt() { return maintenanceStartedAt; }
    public UUID getCoreVehicleId() { return coreVehicleId; }
    public VehicleSource getSource() { return source; }
    public String getFleetmanVehicleId() { return fleetmanVehicleId; }
    public Instant getLastSyncedAt() { return lastSyncedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}
