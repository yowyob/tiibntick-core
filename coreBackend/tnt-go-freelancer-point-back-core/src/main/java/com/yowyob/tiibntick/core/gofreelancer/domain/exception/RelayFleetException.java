package com.yowyob.tiibntick.core.gofreelancer.domain.exception;

import org.springframework.http.HttpStatus;

/**
 * D-228 — the refusals of the relay point's own fleet routes ({@code /api/v1/gofp/relay-point-profiles/mine/fleet/**}),
 * each with its HTTP status and a stable {@code code} in the error body:
 * <ul>
 *   <li>{@value #NO_RELAY_POINT} — 404, the caller owns no relay point;</li>
 *   <li>{@value #RELAY_NOT_READY} — 409, the point is not approved or has no Kernel agency yet (no fleet to attach);</li>
 *   <li>{@value #VEHICLE_NOT_FOUND} — 404, unknown vehicle <b>or a vehicle of another agency</b> (never revealed);</li>
 *   <li>{@value #VEHICLE_STATE} — 409, the vehicle's state refuses the change (assigned, in maintenance, retired…);</li>
 *   <li>{@value #DRIVER_NOT_ELIGIBLE} — 422, the chosen driver is not an approved, active independent courier.</li>
 * </ul>
 */
public class RelayFleetException extends CodedStatusException {

    public static final String NO_RELAY_POINT = "NO_RELAY_POINT";
    public static final String RELAY_NOT_READY = "RELAY_NOT_READY";
    public static final String VEHICLE_NOT_FOUND = "VEHICLE_NOT_FOUND";
    public static final String VEHICLE_STATE = "VEHICLE_STATE";
    public static final String DRIVER_NOT_ELIGIBLE = "DRIVER_NOT_ELIGIBLE";

    private RelayFleetException(HttpStatus status, String code, String reason, Throwable cause) {
        super(status, code, reason, cause);
    }

    public static RelayFleetException noRelayPoint() {
        return new RelayFleetException(HttpStatus.NOT_FOUND, NO_RELAY_POINT, "No relay point for this account", null);
    }

    public static RelayFleetException notReady(String reason) {
        return new RelayFleetException(HttpStatus.CONFLICT, RELAY_NOT_READY, reason, null);
    }

    public static RelayFleetException vehicleNotFound(Throwable cause) {
        return new RelayFleetException(HttpStatus.NOT_FOUND, VEHICLE_NOT_FOUND, "Vehicle not found", cause);
    }

    public static RelayFleetException vehicleState(String reason, Throwable cause) {
        return new RelayFleetException(HttpStatus.CONFLICT, VEHICLE_STATE, reason, cause);
    }

    public static RelayFleetException driverNotEligible(String reason) {
        return new RelayFleetException(HttpStatus.UNPROCESSABLE_CONTENT, DRIVER_NOT_ELIGIBLE, reason, null);
    }
}
