package com.yowyob.tiibntick.core.geo.domain.exception;

import java.time.Instant;
import java.util.UUID;

/**
 * D-374: a deposit or a withdrawal at a relay that is closed (outside its weekly hours, on a closure or a holiday).
 * Mapped to HTTP 409 {@code RELAY_CLOSED} with the next opening, so the app can tell the person when to come back.
 * Counter staff can pass it with an override reason that is logged.
 */
public class RelayClosedException extends RuntimeException {

    public static final String CODE = "RELAY_CLOSED";

    private final UUID relayId;
    private final Instant nextOpening;
    private final String closedBecause;

    public RelayClosedException(UUID relayId, Instant nextOpening, String closedBecause) {
        super("The relay " + relayId + " is closed (" + closedBecause + ")"
                + (nextOpening != null ? ", next opening " + nextOpening : ""));
        this.relayId = relayId;
        this.nextOpening = nextOpening;
        this.closedBecause = closedBecause;
    }

    public UUID relayId() { return relayId; }

    /** Next opening instant; null when no opening is planned in the coming weeks. */
    public Instant nextOpening() { return nextOpening; }

    /** {@code OUTSIDE_HOURS}, {@code CLOSURE} or {@code HOLIDAY}. */
    public String closedBecause() { return closedBecause; }
}
