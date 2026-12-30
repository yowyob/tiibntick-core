package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import java.util.UUID;

/** What a visitor sees of a node: no actor id, no trust internals, and an approximate position for a person. */
public record PublicNodeResponse(
        UUID id,
        String kind,
        String displayName,
        String status,
        Double latitude,
        Double longitude,
        String declaredCity,
        Integer capacity,
        boolean approximate
) {
}
