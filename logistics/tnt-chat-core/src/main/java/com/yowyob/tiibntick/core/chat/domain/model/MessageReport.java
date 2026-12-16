package com.yowyob.tiibntick.core.chat.domain.model;

import java.time.Instant;
import java.util.UUID;

/** A participant's report of a message to the administrators. One report per (message, reporter). */
public record MessageReport(UUID id, UUID messageId, UUID reporterId, String reason, String status,
                            Instant createdAt, Instant resolvedAt, UUID resolvedBy, String resolution) {

    public static final String OPEN = "OPEN";
    public static final String RESOLVED = "RESOLVED";
    public static final String DISMISSED = "DISMISSED";
}
