package com.yowyob.tiibntick.core.linkback.domain.model;

import java.util.List;

/** What is on the map inside a box, layer by layer, as the viewer is allowed to see it. */
public record MapLayers(List<NetworkNode> nodes, List<NetworkAlert> alerts, List<NetworkNode> beacons) {
}
