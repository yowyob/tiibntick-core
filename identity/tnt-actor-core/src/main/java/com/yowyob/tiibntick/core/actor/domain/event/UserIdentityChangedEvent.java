package com.yowyob.tiibntick.core.actor.domain.event;

import java.time.Instant;
import java.util.UUID;

/** A person's identity verification changed: {@code to} is VERIFIED, REJECTED, UNDER_REVIEW or PENDING. */
public record UserIdentityChangedEvent(
        UUID eventId,
        UUID userId,
        UUID tenantId,
        String from,
        String to,
        UUID reviewedBy,
        Instant occurredAt) {
}
