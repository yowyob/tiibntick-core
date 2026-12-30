package com.yowyob.tiibntick.core.geo.domain.exception;

import java.util.List;
import java.util.UUID;

/**
 * D-379: a deposit at a relay whose declared capacity is reached. Mapped to HTTP 409 {@code RELAY_FULL} with the nearby
 * relays that still have room. Counter staff can force the deposit with a reason that is logged.
 */
public class RelayFullException extends RuntimeException {

    public static final String CODE = "RELAY_FULL";

    /** A nearby relay with room. {@code distanceKm} may be null when the position of the full relay is unknown. */
    public record NearbyRelay(UUID relayId, String name, Double distanceKm, int availableSlots, Double latitude,
                              Double longitude) { }

    private final UUID relayId;
    private final int capacity;
    private final List<NearbyRelay> nearby;

    public RelayFullException(UUID relayId, int capacity, List<NearbyRelay> nearby) {
        super("The relay " + relayId + " is full (capacity " + capacity + ")");
        this.relayId = relayId;
        this.capacity = capacity;
        this.nearby = nearby == null ? List.of() : List.copyOf(nearby);
    }

    public UUID relayId() { return relayId; }

    public int capacity() { return capacity; }

    public List<NearbyRelay> nearby() { return nearby; }
}
