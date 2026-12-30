package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import java.time.Instant;
import java.util.UUID;

/** What a visitor sees of an alert: where, what, how serious, until when. Never who reported it. */
public record PublicAlertResponse(
        UUID id,
        String type,
        String severity,
        double latitude,
        double longitude,
        int confirmCount,
        Instant createdAt,
        Instant expiresAt
) {
}
