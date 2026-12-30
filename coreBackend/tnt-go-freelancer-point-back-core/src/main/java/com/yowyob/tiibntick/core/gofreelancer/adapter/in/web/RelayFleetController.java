package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayFleetService;
import com.yowyob.tiibntick.core.resource.domain.model.Vehicle;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

/**
 * D-228 — the fleet of the caller's own relay point: vehicles of its Kernel agency and the independent couriers who drive
 * them. Ownership is the caller's current relay point (D-225: the token's {@code aid}, else the most recent), exactly like
 * the other {@code /mine} routes; the organisation and the agency never come from the request.
 */
@RestController
@RequestMapping("/api/v1/gofp/relay-point-profiles/mine/fleet")
@RequiredArgsConstructor
public class RelayFleetController {

    private final RelayFleetService fleet;

    public record VehicleBody(@Size(max = TntInputLimits.SHORT_TEXT) String registrationNumber, @Size(max = TntInputLimits.MEDIUM_TEXT) String brand, @Size(max = TntInputLimits.MEDIUM_TEXT) String model, int yearOfManufacture,
                              @Size(max = TntInputLimits.SHORT_TEXT) String type, double maxWeightKg, double maxVolumeM3, Boolean hasRefrigeration) {}

    public record DriverBody(UUID driverId) {}

    public record MaintenanceBody(@Size(max = TntInputLimits.SHORT_TEXT) String maintenanceType, @Size(max = TntInputLimits.LONG_TEXT) String reason, LocalDate scheduledDate,
                                  Double odometerThresholdKm, @Size(max = TntInputLimits.SHORT_TEXT) String technicianName) {}

    @GetMapping("/drivers")
    public Flux<RelayFleetService.DriverCandidate> drivers(@RequestParam(required = false) String q,
                                                           @RequestParam(required = false) Boolean assigned,
                                                           @CurrentUser(required = false) TntSecurityContext ctx) {
        return Boolean.TRUE.equals(assigned) ? fleet.fleetDrivers(ctx) : fleet.driverCandidates(ctx, q);
    }

    @GetMapping("/vehicles")
    public Flux<Vehicle> vehicles(@RequestParam(required = false) String status,
                                  @CurrentUser(required = false) TntSecurityContext ctx) {
        return fleet.vehicles(ctx, status);
    }

    @PostMapping("/vehicles")
    public Mono<Vehicle> register(@Valid @RequestBody VehicleBody body, @CurrentUser(required = false) TntSecurityContext ctx) {
        return fleet.register(ctx, new RelayFleetService.NewVehicle(body.registrationNumber(), body.brand(), body.model(),
                body.yearOfManufacture(), body.type(), body.maxWeightKg(), body.maxVolumeM3(),
                Boolean.TRUE.equals(body.hasRefrigeration())));
    }

    @PostMapping("/vehicles/{vehicleId}/driver")
    public Mono<Vehicle> assignDriver(@PathVariable UUID vehicleId, @Valid @RequestBody DriverBody body,
                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        return fleet.assignDriver(ctx, vehicleId, body.driverId());
    }

    @PostMapping("/vehicles/{vehicleId}/driver/release")
    public Mono<Vehicle> releaseDriver(@PathVariable UUID vehicleId, @CurrentUser(required = false) TntSecurityContext ctx) {
        return fleet.releaseDriver(ctx, vehicleId);
    }

    @PostMapping("/vehicles/{vehicleId}/maintenance")
    public Mono<Vehicle> sendToMaintenance(@PathVariable UUID vehicleId, @Valid @RequestBody MaintenanceBody body,
                                           @CurrentUser(required = false) TntSecurityContext ctx) {
        return fleet.sendToMaintenance(ctx, vehicleId, new RelayFleetService.Maintenance(body.maintenanceType(),
                body.reason(), body.scheduledDate(), body.odometerThresholdKm(), body.technicianName()));
    }

    @PostMapping("/vehicles/{vehicleId}/maintenance/complete")
    public Mono<Vehicle> endMaintenance(@PathVariable UUID vehicleId,
                                        @RequestParam(required = false) LocalDate completionDate,
                                        @CurrentUser(required = false) TntSecurityContext ctx) {
        return fleet.endMaintenance(ctx, vehicleId, completionDate);
    }

    @PostMapping("/vehicles/{vehicleId}/retire")
    public Mono<Vehicle> retire(@PathVariable UUID vehicleId, @CurrentUser(required = false) TntSecurityContext ctx) {
        return fleet.retire(ctx, vehicleId);
    }
}
