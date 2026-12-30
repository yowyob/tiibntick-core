package com.yowyob.tiibntick.core.actor.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * A person's standing changed. {@code immediate} asks the products to stop the person's ongoing missions at once; false
 * lets them finish (D-257 Q16). The reason is the administrator's own text: consumers must not copy it to other people.
 */
public record UserStandingChangedEvent(
        UUID eventId,
        UUID userId,
        UUID tenantId,
        String from,
        String to,
        String reason,
        Instant until,
        boolean immediate,
        UUID decidedBy,
        Instant occurredAt) {
}
