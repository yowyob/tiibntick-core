package com.yowyob.tiibntick.core.actor.domain.model;

import java.time.Instant;
import java.util.UUID;

/** One line of the append-only history of a person: a change of standing, of identity verification or of terms. */
public record TntUserHistoryEntry(UUID id, UUID userId, String kind, String fromValue, String toValue, String reason,
                                  UUID decidedBy, UUID correlationId, Instant at) {
}
