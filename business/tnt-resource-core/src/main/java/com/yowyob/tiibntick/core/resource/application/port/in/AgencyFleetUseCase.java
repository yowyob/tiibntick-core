package com.yowyob.tiibntick.core.resource.application.port.in;

import com.yowyob.tiibntick.core.resource.domain.model.Vehicle;
import com.yowyob.tiibntick.core.resource.domain.model.VehicleStatus;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Inbound port (D-228): the fleet of <b>one agency</b>, for a caller whose right over that agency is proven by something
 * other than a role — the owner of a TiiBnTick POINT relay point over its own Kernel agency.
 *
 * <p>Unlike the generic use cases ({@code resource:read|write|reserve}, tenant-wide), every operation here names the
 * agency and refuses (as {@link com.yowyob.tiibntick.core.resource.domain.exception.VehicleNotFoundException}, so that
 * another agency's fleet is never revealed) any vehicle that is not in it. There is no role check: the adapter that
 * calls this port must itself have proven that the caller owns {@code agencyId}.</p>
 */
public interface AgencyFleetUseCase {

    Flux<Vehicle> listOfAgency(UUID tenantId, UUID agencyId, VehicleStatus statusFilter);

    /** The command carries the organisation and the agency the vehicle is registered in. */
    Mono<Vehicle> registerInAgency(CreateVehicleCommand command);

    Mono<Vehicle> assignInAgency(UUID agencyId, AssignVehicleCommand command);

    Mono<Vehicle> unassignInAgency(UUID tenantId, UUID agencyId, UUID vehicleId);

    Mono<Vehicle> sendToMaintenanceInAgency(UUID agencyId, SendVehicleToMaintenanceCommand command);

    Mono<Vehicle> completeMaintenanceInAgency(UUID tenantId, UUID agencyId, UUID vehicleId, LocalDate completionDate);

    Mono<Vehicle> retireInAgency(UUID tenantId, UUID agencyId, UUID vehicleId);

    /** D-406: replaces the pictures of a vehicle of the agency (six at most; {@link IllegalArgumentException} when refused). */
    Mono<Vehicle> replacePhotosInAgency(UUID tenantId, UUID agencyId, UUID vehicleId, java.util.List<String> photoUrls);
}
