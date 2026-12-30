package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.linkback.application.port.out.HubPresenceRepository.Presence;

import java.time.Instant;
import java.util.UUID;

public record HubPresenceResponse(UUID hubId, UUID actorId, Instant enteredAt) {

    public static HubPresenceResponse of(Presence p) {
        return new HubPresenceResponse(p.hubId(), p.actorId(), p.enteredAt());
    }
}
