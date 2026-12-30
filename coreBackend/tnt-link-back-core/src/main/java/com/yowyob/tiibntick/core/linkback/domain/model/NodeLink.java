package com.yowyob.tiibntick.core.linkback.domain.model;

import java.util.UUID;

/**
 * A neighbour of a node: always the straight-line distance, and the road when the routing service could
 * draw it (it is absent, never invented, when it could not).
 */
public record NodeLink(UUID nodeId, NodeRefType refType, String displayName, double straightLineMeters,
                       RoadLink road) {
}
