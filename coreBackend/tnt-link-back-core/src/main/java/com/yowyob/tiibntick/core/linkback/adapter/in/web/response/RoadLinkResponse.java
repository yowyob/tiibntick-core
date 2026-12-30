package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.linkback.domain.model.RoadLink;

import java.util.List;
import java.util.UUID;

/** A road between two nodes: the path is a list of {@code [latitude, longitude]} pairs. */
public record RoadLinkResponse(UUID fromNodeId, UUID toNodeId, String mode, double distanceMeters, long durationSeconds,
                               List<double[]> path) {

    public static RoadLinkResponse of(RoadLink road) {
        return new RoadLinkResponse(road.fromNodeId(), road.toNodeId(), road.mode(), road.distanceMeters(),
                road.durationSeconds(),
                road.path().stream().map(p -> new double[] {p.latitude(), p.longitude()}).toList());
    }
}
