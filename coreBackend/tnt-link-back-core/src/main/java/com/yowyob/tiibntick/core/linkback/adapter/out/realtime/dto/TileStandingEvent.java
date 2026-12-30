package com.yowyob.tiibntick.core.linkback.adapter.out.realtime.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload broadcast on {@code /topic/link/tile/{geohash}} when a sanction takes a node or an alert off the map, or gives
 * it back (D-320). {@code kind} is {@code NODE_REMOVED}, {@code NODE_RESTORED}, {@code ALERT_REMOVED} or
 * {@code ALERT_RESTORED}; a node event carries {@code nodeId}, an alert event {@code alertId}. {@code entityType} is the
 * node kind or the alert type. {@code ownerId} is the person the node or alert belongs to: they are never told their own
 * things left the map. No reason, no standing: the stream never says why.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TileStandingEvent(
        String kind,
        UUID tenantId,
        UUID nodeId,
        UUID alertId,
        String entityType,
        UUID ownerId,
        double latitude,
        double longitude,
        Instant occurredAt) {

    public static final String NODE_REMOVED = "NODE_REMOVED";
    public static final String NODE_RESTORED = "NODE_RESTORED";
    public static final String ALERT_REMOVED = "ALERT_REMOVED";
    public static final String ALERT_RESTORED = "ALERT_RESTORED";
}
