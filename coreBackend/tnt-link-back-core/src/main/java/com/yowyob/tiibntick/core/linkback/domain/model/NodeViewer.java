package com.yowyob.tiibntick.core.linkback.domain.model;

import java.util.UUID;

/** Who is looking at the map: a visitor (no account) or a connected person (their actor id). */
public record NodeViewer(UUID actorId) {

    private static final NodeViewer VISITOR = new NodeViewer(null);

    public static NodeViewer visitor() {
        return VISITOR;
    }

    public static NodeViewer of(UUID actorId) {
        return actorId == null ? VISITOR : new NodeViewer(actorId);
    }

    public boolean isConnected() {
        return actorId != null;
    }
}
