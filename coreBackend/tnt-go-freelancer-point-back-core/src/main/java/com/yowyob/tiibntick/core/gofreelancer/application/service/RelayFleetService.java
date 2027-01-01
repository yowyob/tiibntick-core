package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.RelayFleetException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import com.yowyob.tiibntick.core.resource.application.port.in.AgencyFleetUseCase;
import com.yowyob.tiibntick.core.resource.application.port.in.AssignVehicleCommand;
import com.yowyob.tiibntick.core.resource.application.port.in.CreateVehicleCommand;
import com.yowyob.tiibntick.core.resource.application.port.in.SendVehicleToMaintenanceCommand;
import com.yowyob.tiibntick.core.resource.domain.exception.VehicleNotFoundException;
import com.yowyob.tiibntick.core.resource.domain.exception.VehicleStatusTransitionException;
import com.yowyob.tiibntick.core.resource.domain.model.MaintenanceType;
import com.yowyob.tiibntick.core.resource.domain.model.Vehicle;
import com.yowyob.tiibntick.core.resource.domain.model.VehicleStatus;
import com.yowyob.tiibntick.core.resource.domain.model.VehicleType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

/**
 * D-228 — the fleet of a relay point (the owner's mini-organisation): vehicles of the relay's Kernel agency, driven by
 * independent couriers. The generic fleet routes ({@code /api/resources/vehicles}) only check the tenant; since the tenant
 * is now unique (D-211) they would let any account act on any agency's vehicles. These routes therefore derive the
 * organisation and the agency <b>from the caller's own current relay point</b> — never from the request — and refuse any
 * vehicle that is not in that agency (answered as "not found", so that another point's fleet is never revealed).
 */
@Service
@RequiredArgsConstructor
public class RelayFleetService {

    private final RelayPointAccessGuard guard;
    private final GofpFreelancerRepository freelancers;
    private final GofpUserRepository users;
    private final AgencyFleetUseCase fleet;
    private final RelayPointTeamService team;

    public record NewVehicle(String registrationNumber, String brand, String model, int yearOfManufacture,
                             String type, double maxWeightKg, double maxVolumeM3, boolean hasRefrigeration) {}

    public record Maintenance(String maintenanceType, String reason, LocalDate scheduledDate,
                              Double odometerThresholdKm, String technicianName) {}

    /** An independent courier the owner may put at the wheel: no contact details, only what is needed to choose. */
    public record DriverCandidate(UUID id, String firstName, String lastName, Double rating, Integer totalDeliveries,
                                  String availability) {}

    /**
     * Approved, active couriers whose name contains {@code q} (at least two letters, at most {@value #MAX_CANDIDATES}).
     * The owner picks from this list instead of typing an identifier; phone and e-mail are never returned.
     */
    public Flux<DriverCandidate> driverCandidates(TntSecurityContext ctx, String q) {
        String needle = q == null ? "" : q.trim().toLowerCase(java.util.Locale.ROOT);
        if (needle.length() < 2) {
            return point(ctx, a -> a.hasPermission("relay-point-fleet", "write")).thenMany(Flux.empty());
        }
        return point(ctx, a -> a.hasPermission("relay-point-fleet", "write")).thenMany(freelancers.findAllByStatusAndIsActive(FreelancerStatus.APPROVED, true))
                .concatMap(f -> f.getCoreUserId() == null ? Mono.empty()
                        : users.findByCoreUserId(f.getCoreUserId()).map(u -> new DriverCandidate(f.getCoreFreelancerId(),
                                u.getFirstName(), u.getLastName(), f.getRating(), f.getTotalDeliveries(),
                                f.getAvailabilityStatus())))
                .filter(c -> ((c.firstName() == null ? "" : c.firstName()) + " "
                        + (c.lastName() == null ? "" : c.lastName())).toLowerCase(java.util.Locale.ROOT).contains(needle))
                .take(MAX_CANDIDATES);
    }

    static final int MAX_CANDIDATES = 20;

    /**
     * The couriers who drive this fleet today (names only, whatever their current approval): the screen shows who is at
     * the wheel of each vehicle. Limited to the drivers of the caller's own agency vehicles.
     */
    public Flux<DriverCandidate> fleetDrivers(TntSecurityContext ctx) {
        return point(ctx, a -> a.hasPermission("relay-point-fleet", "read")).flatMapMany(rp -> fleet.listOfAgency(ctx.tenantId(), rp.getKernelAgencyId(), VehicleStatus.ASSIGNED))
                .map(Vehicle::assignedDelivererId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .concatMap(id -> freelancers.findByCoreFreelancerId(id)
                        .flatMap(f -> f.getCoreUserId() == null ? Mono.empty()
                                : users.findByCoreUserId(f.getCoreUserId()).map(u -> new DriverCandidate(
                                        f.getCoreFreelancerId(), u.getFirstName(), u.getLastName(), f.getRating(),
                                        f.getTotalDeliveries(), f.getAvailabilityStatus()))));
    }

    /**
     * The caller's current relay point and his authority on it, ready to hold a fleet (approved, with its Kernel agency),
     * once he holds {@code needed} (the permission is written as a literal at the call site; 403 otherwise).
     */
    private Mono<RelayPointAccessGuard.Access> access(TntSecurityContext ctx,
                                                      java.util.function.Predicate<RelayPointAccessGuard.Authority> needed) {
        return guard.currentAccess(ctx)
                .switchIfEmpty(Mono.error(RelayFleetException::noRelayPoint))
                .flatMap(a -> {
                    if (!needed.test(a.authority())) {
                        return Mono.error(new org.springframework.security.access.AccessDeniedException(
                                "Your role does not allow this on this relay point"));
                    }
                    GofpRelayPoint rp = a.point();
                    if (rp.getStatus() != RelayPointStatus.APPROVED) {
                        return Mono.error(RelayFleetException.notReady("The relay point is not approved yet"));
                    }
                    if (rp.getKernelAgencyId() == null || rp.getKernelOrganizationId() == null) {
                        return Mono.error(RelayFleetException.notReady("The relay point has no Kernel agency yet"));
                    }
                    return Mono.just(a);
                });
    }

    private Mono<GofpRelayPoint> point(TntSecurityContext ctx,
                                       java.util.function.Predicate<RelayPointAccessGuard.Authority> needed) {
        return access(ctx, needed).map(RelayPointAccessGuard.Access::point);
    }

    /** Whether this courier still drives a vehicle of the point (after a release or a retirement). */
    private Mono<Boolean> stillDrives(TntSecurityContext ctx, GofpRelayPoint rp, UUID driverId) {
        return fleet.listOfAgency(ctx.tenantId(), rp.getKernelAgencyId(), VehicleStatus.ASSIGNED)
                .any(v -> driverId.equals(v.assignedDelivererId()));
    }

    /** The courier at the wheel of this vehicle before a change, empty when none. */
    private Mono<UUID> driverOf(TntSecurityContext ctx, GofpRelayPoint rp, UUID vehicleId) {
        return fleet.listOfAgency(ctx.tenantId(), rp.getKernelAgencyId(), null)
                .filter(v -> vehicleId.equals(v.id()) && v.assignedDelivererId() != null)
                .map(Vehicle::assignedDelivererId)
                .next();
    }

    /** The vehicles of the point; a member who may only read the fleet (a driver) sees the ones he drives. */
    public Flux<Vehicle> vehicles(TntSecurityContext ctx, String status) {
        VehicleStatus filter = status == null || status.isBlank() ? null : VehicleStatus.valueOf(status);
        return access(ctx, a -> a.hasPermission("relay-point-fleet", "read")).flatMapMany(a -> {
            Flux<Vehicle> all = fleet.listOfAgency(ctx.tenantId(), a.point().getKernelAgencyId(), filter);
            if (a.authority().hasPermission("relay-point-fleet", "write")) {
                return all;
            }
            return freelancers.findByCoreUserId(ctx.userId())
                    .flatMapMany(me -> all.filter(v -> me.getCoreFreelancerId() != null
                            && me.getCoreFreelancerId().equals(v.assignedDelivererId())));
        });
    }

    public Mono<Vehicle> register(TntSecurityContext ctx, NewVehicle v) {
        return point(ctx, a -> a.hasPermission("relay-point-fleet", "write")).flatMap(rp -> fleet.registerInAgency(new CreateVehicleCommand(ctx.tenantId(),
                rp.getKernelOrganizationId(), rp.getKernelAgencyId(), v.registrationNumber(), v.brand(), v.model(),
                v.yearOfManufacture(), VehicleType.valueOf(v.type()), v.maxWeightKg(), v.maxVolumeM3(),
                v.hasRefrigeration())));
    }

    /** Puts an approved, active independent courier at the wheel (the courier id is the {@code coreFreelancerId}). */
    public Mono<Vehicle> assignDriver(TntSecurityContext ctx, UUID vehicleId, UUID driverId) {
        return point(ctx, a -> a.hasPermission("relay-point-fleet", "write"))
                .flatMap(rp -> eligibleDriver(driverId)
                        .flatMap(driver -> fleet.assignInAgency(rp.getKernelAgencyId(),
                                new AssignVehicleCommand(ctx.tenantId(), vehicleId, driver, null)))
                        // the courier becomes a driver of the point (INDEPENDENT, from the fleet); best-effort role
                        .flatMap(v -> team.driverAssigned(ctx, rp, driverId).onErrorResume(e -> Mono.empty()).thenReturn(v)))
                .onErrorMap(VehicleNotFoundException.class, RelayFleetException::vehicleNotFound)
                .onErrorMap(VehicleStatusTransitionException.class, e -> stateRefused(e));
    }

    private Mono<UUID> eligibleDriver(UUID driverId) {
        if (driverId == null) {
            return Mono.error(RelayFleetException.driverNotEligible("A driver is required"));
        }
        return freelancers.findByCoreFreelancerId(driverId)
                .filter(f -> f.getStatus() == FreelancerStatus.APPROVED && Boolean.TRUE.equals(f.getIsActive()))
                // D-420: a courier who paused their availability is not put at the wheel (they would receive no mission)
                .flatMap(f -> f.isPaused()
                        ? Mono.<UUID>error(RelayFleetException.driverNotEligible(
                                "This courier paused their availability: they must resume it first"))
                        : Mono.just(f.getCoreFreelancerId()))
                .switchIfEmpty(Mono.error(RelayFleetException.driverNotEligible(
                        "This courier is unknown, not approved or not active")));
    }

    public Mono<Vehicle> releaseDriver(TntSecurityContext ctx, UUID vehicleId) {
        return point(ctx, a -> a.hasPermission("relay-point-fleet", "write"))
                .flatMap(rp -> driverOf(ctx, rp, vehicleId).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty())
                        .flatMap(previous -> fleet.unassignInAgency(ctx.tenantId(), rp.getKernelAgencyId(), vehicleId)
                                .flatMap(v -> driverLeft(ctx, rp, previous.orElse(null)).thenReturn(v))))
                .onErrorMap(VehicleNotFoundException.class, RelayFleetException::vehicleNotFound)
                .onErrorMap(VehicleStatusTransitionException.class, e -> stateRefused(e));
    }

    /** The courier no longer has this vehicle: he leaves the team if the fleet was his only link to the point. */
    private Mono<Void> driverLeft(TntSecurityContext ctx, GofpRelayPoint rp, UUID previousDriver) {
        if (previousDriver == null) {
            return Mono.empty();
        }
        return stillDrives(ctx, rp, previousDriver)
                .flatMap(still -> team.driverReleased(ctx, rp, previousDriver, still))
                .onErrorResume(e -> Mono.empty());
    }

    public Mono<Vehicle> sendToMaintenance(TntSecurityContext ctx, UUID vehicleId, Maintenance m) {
        return point(ctx, a -> a.hasPermission("relay-point-fleet", "write"))
                .flatMap(rp -> fleet.sendToMaintenanceInAgency(rp.getKernelAgencyId(),
                        new SendVehicleToMaintenanceCommand(ctx.tenantId(), vehicleId,
                                MaintenanceType.valueOf(m.maintenanceType()), m.reason(), m.scheduledDate(),
                                m.odometerThresholdKm(), m.technicianName())))
                .onErrorMap(VehicleNotFoundException.class, RelayFleetException::vehicleNotFound)
                .onErrorMap(VehicleStatusTransitionException.class, e -> stateRefused(e));
    }

    public Mono<Vehicle> endMaintenance(TntSecurityContext ctx, UUID vehicleId, LocalDate date) {
        return point(ctx, a -> a.hasPermission("relay-point-fleet", "write"))
                .flatMap(rp -> fleet.completeMaintenanceInAgency(ctx.tenantId(), rp.getKernelAgencyId(), vehicleId,
                        date != null ? date : LocalDate.now()))
                .onErrorMap(VehicleNotFoundException.class, RelayFleetException::vehicleNotFound)
                .onErrorMap(VehicleStatusTransitionException.class, e -> stateRefused(e));
    }

    public Mono<Vehicle> retire(TntSecurityContext ctx, UUID vehicleId) {
        return point(ctx, a -> a.hasPermission("relay-point-fleet", "retire"))
                .flatMap(rp -> driverOf(ctx, rp, vehicleId).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty())
                        .flatMap(previous -> fleet.retireInAgency(ctx.tenantId(), rp.getKernelAgencyId(), vehicleId)
                                .flatMap(v -> driverLeft(ctx, rp, previous.orElse(null)).thenReturn(v))))
                .onErrorMap(VehicleNotFoundException.class, RelayFleetException::vehicleNotFound)
                .onErrorMap(VehicleStatusTransitionException.class, e -> stateRefused(e));
    }

    /**
     * D-406 — a vehicle of the caller's own point, for someone who may write on the fleet; "not found" when it is not in
     * the point's fleet (another point's fleet is never revealed).
     */
    public Mono<Vehicle> vehicleOfPoint(TntSecurityContext ctx, UUID vehicleId) {
        return point(ctx, a -> a.hasPermission("relay-point-fleet", "write"))
                .flatMap(rp -> fleet.listOfAgency(ctx.tenantId(), rp.getKernelAgencyId(), null)
                        .filter(v -> vehicleId.equals(v.id())).next())
                .switchIfEmpty(Mono.error(() -> RelayFleetException.vehicleNotFound(new VehicleNotFoundException(vehicleId))));
    }

    /** D-406 — replaces the pictures of one vehicle of the point (six at most; {@link IllegalArgumentException} otherwise). */
    public Mono<Vehicle> replacePhotos(TntSecurityContext ctx, UUID vehicleId, java.util.List<String> photoUrls) {
        return point(ctx, a -> a.hasPermission("relay-point-fleet", "write"))
                .flatMap(rp -> fleet.replacePhotosInAgency(ctx.tenantId(), rp.getKernelAgencyId(), vehicleId, photoUrls))
                .onErrorMap(VehicleNotFoundException.class, RelayFleetException::vehicleNotFound);
    }

    private static RelayFleetException stateRefused(VehicleStatusTransitionException e) {
        return RelayFleetException.vehicleState("The vehicle's current state does not allow this change", e);
    }
}
