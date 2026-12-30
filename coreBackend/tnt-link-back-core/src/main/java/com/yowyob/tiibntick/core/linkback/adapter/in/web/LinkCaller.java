package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;

import java.util.UUID;

/** Who is calling, as Link needs to know it: the actor a node or an alert belongs to. */
final class LinkCaller {

    private LinkCaller() {
    }

    /** The actor of the token; the user id when the token carries no actor (an account without profile yet). */
    static UUID actorId(TntUserIdentity user) {
        return user.userId();
    }

    static NodeViewer viewer(TntUserIdentity user) {
        return NodeViewer.of(actorId(user));
    }
}
