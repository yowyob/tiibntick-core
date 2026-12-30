package com.yowyob.tiibntick.core.actor.domain.model;

import java.time.Instant;
import java.util.UUID;

/** A message a person (possibly sanctioned) wrote to the support. */
public record SupportMessage(UUID id, UUID userId, String body, Instant createdAt, Instant handledAt, UUID handledBy) {
}
