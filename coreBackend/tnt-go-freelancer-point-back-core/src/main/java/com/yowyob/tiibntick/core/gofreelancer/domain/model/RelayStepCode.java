package com.yowyob.tiibntick.core.gofreelancer.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * A code held by the counter of a relay point for one step of one delivery (D-269): the courier who deposits types
 * the {@link Kind#DEPOSIT} code, the courier who takes the parcel on types the {@link Kind#EXIT} code. Kept as a hash
 * (verification) and encrypted (so that the counter can read it again); never logged.
 */
public record RelayStepCode(UUID id, UUID deliveryId, UUID relayPointId, Kind kind, String codeHash, String codeEnc,
                            Instant issuedAt, Instant consumedAt) {

    public enum Kind { DEPOSIT, EXIT }

    public boolean open() {
        return consumedAt == null;
    }
}
