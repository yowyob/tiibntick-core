package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.linkback.domain.model.NodeLink;

import java.util.UUID;

/** A neighbour of a node. {@code road} is null (not guessed) when the routing service could not draw it. */
public record NodeLinkResponse(UUID nodeId, String refType, String displayName, double straightLineMeters,
                               RoadLinkResponse road) {

    public static NodeLinkResponse of(NodeLink link) {
        return new NodeLinkResponse(link.nodeId(), link.refType().name(), link.displayName(), link.straightLineMeters(),
                link.road() == null ? null : RoadLinkResponse.of(link.road()));
    }
}
