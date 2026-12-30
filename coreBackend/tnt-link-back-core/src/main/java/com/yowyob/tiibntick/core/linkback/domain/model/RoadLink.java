package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;

import java.util.List;
import java.util.UUID;

/** The real road between two nodes, as the routing service draws it: how far, how long, and the path to draw. */
public record RoadLink(UUID fromNodeId, UUID toNodeId, String mode, double distanceMeters, long durationSeconds,
                       List<GeoPoint> path) {
}
